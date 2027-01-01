package com.example.call

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.Camera1Enumerator
import org.webrtc.Camera2Enumerator
import org.webrtc.CameraVideoCapturer
import org.webrtc.DataChannel
import org.webrtc.DefaultVideoDecoderFactory
import org.webrtc.DefaultVideoEncoderFactory
import org.webrtc.EglBase
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import org.webrtc.SurfaceTextureHelper
import org.webrtc.VideoSource
import org.webrtc.VideoTrack
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

interface WebRtcCallCallbacks {
    fun onLocalIceCandidate(candidate: IceCandidate)
    fun onConnectionStateChanged(connected: Boolean, failed: Boolean, detail: String)
    fun onConnectionQualityUpdated(quality: ConnectionQuality, latencyMs: Int?, routeLabel: String) {}
    fun onRemoteVideoStateChanged(available: Boolean) {}
    fun onLocalSpeakingChanged(speaking: Boolean) {}
    fun onRemoteSpeakingChanged(speaking: Boolean) {}
    fun onRenegotiationOffer(sdp: String, isVideo: Boolean) {}
}

/**
 * High-speed peer-to-peer WebRTC audio & video conference engine:
 * - Pre-warmable PeerConnectionFactory + shared EglBase context for instant call start.
 * - Hardware-accelerated VP8/H264 video codecs via DefaultVideoEncoderFactory/DecoderFactory.
 * - MAXBUNDLE + RTCP-MUX REQUIRE + ECDSA key type for fastest ICE/DTLS handshake.
 * - Adaptive audio constraints (AEC/NS/AGC/HPF) + Camera2 front/rear switching.
 * - Lightweight RTT/route/audio-level stats polling for live quality indicators.
 */
class WebRtcAudioCallEngine(
    context: Context,
    private val callbacks: WebRtcCallCallbacks
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var focusRequest: AudioFocusRequest? = null

    private var eglBase: EglBase? = null
    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private var videoSource: VideoSource? = null
    private var videoCapturer: CameraVideoCapturer? = null
    private var surfaceTextureHelper: SurfaceTextureHelper? = null

    private val _localVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val localVideoTrack: StateFlow<VideoTrack?> = _localVideoTrack.asStateFlow()

    private val _remoteVideoTrack = MutableStateFlow<VideoTrack?>(null)
    val remoteVideoTrack: StateFlow<VideoTrack?> = _remoteVideoTrack.asStateFlow()

    private val initialized = AtomicBoolean(false)
    private val factoryLock = Any()
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()
    private var remoteDescriptionSet = false
    private var isFrontCameraActive = true
    private var videoCaptureStarted = false
    private var statsExecutor: ScheduledExecutorService? = null
    private var iceRestartAttempts = 0
    private var lastIceRestartMs = 0L
    private var isRestartingIce = false
    private val maxIceRestartAttempts = 2
    private var renegotiationInFlight = false
    private var videoEnabledForCall = false

    @Volatile private var turnConfig: TurnConfig = TurnConfig()

    val eglBaseContext: EglBase.Context?
        get() = runCatching {
            synchronized(factoryLock) {
                if (eglBase == null) eglBase = EglBase.create()
                eglBase?.eglBaseContext
            }
        }.getOrNull()

    fun updateTurnConfig(config: TurnConfig) {
        turnConfig = config
    }

    /** Pre-warms EGL & PeerConnectionFactory off the critical call path for near-instant calls. */
    fun warmUp() {
        runCatching { ensureFactory() }
    }

    private fun buildIceServers(): List<PeerConnection.IceServer> {
        return IceServerProvider.buildIceServerSpecs(turnConfig).map { spec ->
            val builder = PeerConnection.IceServer.builder(spec.url)
            if (!spec.username.isNullOrBlank()) builder.setUsername(spec.username)
            if (!spec.credential.isNullOrBlank()) builder.setPassword(spec.credential)
            builder.createIceServer()
        }
    }

    private fun ensureFactory() {
        synchronized(factoryLock) {
            if (factory != null) return
            if (initialized.compareAndSet(false, true)) {
                val initOpts = PeerConnectionFactory.InitializationOptions.builder(appContext)
                    .setEnableInternalTracer(false)
                    .setFieldTrials("WebRTC-H264HighProfile/Enabled/WebRTC-Audio-MinimizeResamplingOnMobile/Enabled/")
                    .createInitializationOptions()
                PeerConnectionFactory.initialize(initOpts)
            }
            if (eglBase == null) {
                eglBase = runCatching { EglBase.create() }.getOrNull()
            }
            val eglCtx = eglBase?.eglBaseContext
            val builder = PeerConnectionFactory.builder()
            if (eglCtx != null) {
                runCatching {
                    val encoderFactory = DefaultVideoEncoderFactory(eglCtx, true, true)
                    val decoderFactory = DefaultVideoDecoderFactory(eglCtx)
                    builder.setVideoEncoderFactory(encoderFactory)
                    builder.setVideoDecoderFactory(decoderFactory)
                }
            }
            factory = builder.createPeerConnectionFactory()
        }
    }

    private fun acquireCallAudioFocus(preferSpeaker: Boolean) {
        val am = audioManager ?: return
        runCatching {
            previousAudioMode = am.mode
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_VOICE_COMMUNICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setOnAudioFocusChangeListener { }
                    .build()
                focusRequest = req
                am.requestAudioFocus(req)
            }
            if (preferSpeaker) setSpeakerphone(true)
        }
    }

    private fun releaseCallAudioFocus() {
        val am = audioManager ?: return
        runCatching {
            setSpeakerphone(false)
            am.mode = previousAudioMode
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
                focusRequest = null
            }
        }
    }

    fun startPeerConnection(
        enableVideo: Boolean = false,
        useFrontCamera: Boolean = true,
        clearPendingCandidates: Boolean = false
    ): Boolean {
        return runCatching {
            closeSessionOnly(clearPendingCandidates = clearPendingCandidates)
            ensureFactory()
            acquireCallAudioFocus(preferSpeaker = enableVideo)
            videoEnabledForCall = enableVideo
            iceRestartAttempts = 0
            lastIceRestartMs = 0L
            isRestartingIce = false
            val f = factory ?: return false

            val activeTurnConfig = turnConfig
            val rtcConfig = PeerConnection.RTCConfiguration(buildIceServers()).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                bundlePolicy = PeerConnection.BundlePolicy.MAXBUNDLE
                rtcpMuxPolicy = PeerConnection.RtcpMuxPolicy.REQUIRE
                tcpCandidatePolicy = PeerConnection.TcpCandidatePolicy.ENABLED
                candidateNetworkPolicy = PeerConnection.CandidateNetworkPolicy.ALL
                keyType = PeerConnection.KeyType.ECDSA
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
                iceCandidatePoolSize = 4
                iceTransportsType = if (activeTurnConfig.relayOnlyMode) {
                    PeerConnection.IceTransportsType.RELAY
                } else {
                    PeerConnection.IceTransportsType.ALL
                }
            }

            val pc = f.createPeerConnection(rtcConfig, object : PeerConnection.Observer {
                override fun onSignalingChange(state: PeerConnection.SignalingState?) {}
                override fun onIceConnectionChange(state: PeerConnection.IceConnectionState?) {
                    when (state) {
                        PeerConnection.IceConnectionState.CONNECTED,
                        PeerConnection.IceConnectionState.COMPLETED -> {
                            iceRestartAttempts = 0
                            isRestartingIce = false
                            callbacks.onConnectionStateChanged(connected = true, failed = false, detail = "Connected")
                            startStatsPolling()
                        }
                        PeerConnection.IceConnectionState.FAILED -> {
                            if (attemptIceRestart()) {
                                callbacks.onConnectionQualityUpdated(ConnectionQuality.RECONNECTING, null, "")
                                callbacks.onConnectionStateChanged(
                                    connected = false,
                                    failed = false,
                                    detail = "Reconnecting via relay…"
                                )
                            } else {
                                stopStatsPolling()
                                callbacks.onConnectionQualityUpdated(ConnectionQuality.RECONNECTING, null, "")
                                callbacks.onConnectionStateChanged(
                                    connected = false,
                                    failed = true,
                                    detail = "Connection failed. Check network or TURN relay settings."
                                )
                            }
                        }
                        PeerConnection.IceConnectionState.DISCONNECTED -> {
                            callbacks.onConnectionQualityUpdated(ConnectionQuality.RECONNECTING, null, "")
                            callbacks.onConnectionStateChanged(connected = false, failed = false, detail = "Reconnecting…")
                        }
                        else -> Unit
                    }
                }

                override fun onConnectionChange(newState: PeerConnection.PeerConnectionState?) {
                    when (newState) {
                        PeerConnection.PeerConnectionState.CONNECTED -> {
                            iceRestartAttempts = 0
                            isRestartingIce = false
                            callbacks.onConnectionStateChanged(connected = true, failed = false, detail = "Connected")
                            startStatsPolling()
                        }
                        PeerConnection.PeerConnectionState.FAILED -> {
                            if (!attemptIceRestart()) {
                                stopStatsPolling()
                                callbacks.onConnectionQualityUpdated(ConnectionQuality.RECONNECTING, null, "")
                                callbacks.onConnectionStateChanged(
                                    connected = false,
                                    failed = true,
                                    detail = "Connection failed. Check network or TURN relay settings."
                                )
                            }
                        }
                        else -> Unit
                    }
                }

                override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
                override fun onIceCandidate(candidate: IceCandidate?) {
                    if (candidate != null) callbacks.onLocalIceCandidate(candidate)
                }

                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                override fun onAddStream(stream: MediaStream?) {
                    val vTrack = stream?.videoTracks?.firstOrNull()
                    if (vTrack != null) {
                        vTrack.setEnabled(true)
                        _remoteVideoTrack.value = vTrack
                        callbacks.onRemoteVideoStateChanged(true)
                    }
                }

                override fun onRemoveStream(stream: MediaStream?) {
                    if (!stream?.videoTracks.isNullOrEmpty()) {
                        _remoteVideoTrack.value = null
                        callbacks.onRemoteVideoStateChanged(false)
                    }
                }

                override fun onDataChannel(dc: DataChannel?) {}
                override fun onRenegotiationNeeded() {
                    val pcNow = peerConnection ?: return
                    if (!remoteDescriptionSet || renegotiationInFlight) return
                    if (pcNow.signalingState() != PeerConnection.SignalingState.STABLE) return
                    renegotiationInFlight = true
                    createRenegotiationOffer(iceRestart = false) {
                        renegotiationInFlight = false
                    }
                }
                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {
                    val track = receiver?.track()
                    if (track is VideoTrack) {
                        track.setEnabled(true)
                        _remoteVideoTrack.value = track
                        callbacks.onRemoteVideoStateChanged(true)
                    }
                }
            }) ?: return false

            val audioConstraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAudioMirroring", "false"))
            }
            val aSrc = f.createAudioSource(audioConstraints)
            val aTrack = f.createAudioTrack("mg_audio_0", aSrc)
            aTrack.setEnabled(true)
            pc.addTrack(aTrack, listOf("mg_stream"))

            audioSource = aSrc
            localAudioTrack = aTrack
            peerConnection = pc
            isFrontCameraActive = useFrontCamera
            remoteDescriptionSet = false
            if (clearPendingCandidates) {
                pendingRemoteCandidates.clear()
            }

            if (enableVideo) {
                startLocalVideoInternal(pc, f, useFrontCamera)
            }
            true
        }.getOrDefault(false)
    }

    private fun startLocalVideoInternal(
        pc: PeerConnection,
        f: PeerConnectionFactory,
        frontCamera: Boolean
    ): Boolean {
        return runCatching {
            val existing = _localVideoTrack.value
            if (existing != null) {
                existing.setEnabled(true)
                if (!videoCaptureStarted) {
                    videoCapturer?.startCapture(640, 480, 30)
                    videoCaptureStarted = true
                }
                return true
            }
            val eglCtx = eglBaseContext ?: return false
            val capturer = createCameraCapturer(frontCamera) ?: return false
            val texHelper = SurfaceTextureHelper.create("MariagramCamThread", eglCtx)
            val vSrc = f.createVideoSource(capturer.isScreencast)
            capturer.initialize(texHelper, appContext, vSrc.capturerObserver)
            capturer.startCapture(640, 480, 30)
            val vTrack = f.createVideoTrack("mg_video_0", vSrc)
            vTrack.setEnabled(true)
            pc.addTrack(vTrack, listOf("mg_stream"))

            videoCapturer = capturer
            surfaceTextureHelper = texHelper
            videoSource = vSrc
            videoCaptureStarted = true
            isFrontCameraActive = frontCamera
            _localVideoTrack.value = vTrack
            true
        }.getOrDefault(false)
    }

    private fun createCameraCapturer(frontPreferred: Boolean): CameraVideoCapturer? {
        val enumerator = if (Camera2Enumerator.isSupported(appContext)) {
            Camera2Enumerator(appContext)
        } else {
            Camera1Enumerator(true)
        }
        val names = enumerator.deviceNames
        val primary = names.firstOrNull { if (frontPreferred) enumerator.isFrontFacing(it) else enumerator.isBackFacing(it) }
        val fallback = names.firstOrNull()
        val chosen = primary ?: fallback ?: return null
        return enumerator.createCapturer(chosen, null)
    }

    fun setCameraEnabled(enabled: Boolean): Boolean {
        val pc = peerConnection ?: return false
        val f = factory ?: return false
        if (enabled) {
            if (_localVideoTrack.value != null) {
                runCatching {
                    _localVideoTrack.value?.setEnabled(true)
                    if (!videoCaptureStarted) {
                        videoCapturer?.startCapture(640, 480, 30)
                        videoCaptureStarted = true
                    }
                }
                return true
            }
            return startLocalVideoInternal(pc, f, isFrontCameraActive)
        } else {
            runCatching {
                _localVideoTrack.value?.setEnabled(false)
                if (videoCaptureStarted) {
                    videoCapturer?.stopCapture()
                    videoCaptureStarted = false
                }
            }
            return false
        }
    }

    fun switchCamera(onSwitched: (Boolean) -> Unit = {}) {
        val capturer = videoCapturer ?: return
        runCatching {
            capturer.switchCamera(object : CameraVideoCapturer.CameraSwitchHandler {
                override fun onCameraSwitchDone(isFrontCamera: Boolean) {
                    isFrontCameraActive = isFrontCamera
                    onSwitched(isFrontCamera)
                }

                override fun onCameraSwitchError(errorDescription: String?) {}
            })
        }
    }

    fun createOffer(
        receiveVideo: Boolean = true,
        onReady: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val pc = peerConnection ?: return onError("Call engine not ready")
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (receiveVideo) "true" else "false"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(p0: SessionDescription?) {
                val sdp = p0 ?: return onError("Empty SDP offer")
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() = onReady(sdp.description)
                    override fun onSetFailure(p0: String?) = onError(p0 ?: "Failed to set local offer")
                }, sdp)
            }

            override fun onCreateFailure(p0: String?) = onError(p0 ?: "Failed to create offer")
        }, constraints)
    }

    fun createOffer(onReady: (String) -> Unit, onError: (String) -> Unit) =
        createOffer(receiveVideo = true, onReady = onReady, onError = onError)

    fun handleRemoteOfferAndCreateAnswer(
        remoteSdp: String,
        receiveVideo: Boolean = true,
        onAnswerReady: (String) -> Unit,
        onError: (String) -> Unit
    ) {
        val pc = peerConnection ?: return onError("Call engine not ready")
        val offer = SessionDescription(SessionDescription.Type.OFFER, remoteSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescriptionSet = true
                flushPendingRemoteCandidates()
                val constraints = MediaConstraints().apply {
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", if (receiveVideo) "true" else "false"))
                }
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(p0: SessionDescription?) {
                        val answerSdp = p0 ?: return onError("Empty SDP answer")
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() = onAnswerReady(answerSdp.description)
                            override fun onSetFailure(p0: String?) = onError(p0 ?: "Failed to set local answer")
                        }, answerSdp)
                    }

                    override fun onCreateFailure(p0: String?) = onError(p0 ?: "Failed to create answer")
                }, constraints)
            }

            override fun onSetFailure(p0: String?) = onError(p0 ?: "Failed to apply remote offer")
        }, offer)
    }

    fun handleRemoteAnswer(remoteSdp: String, onError: (String) -> Unit) {
        val pc = peerConnection ?: return onError("Call engine not ready")
        val answer = SessionDescription(SessionDescription.Type.ANSWER, remoteSdp)
        pc.setRemoteDescription(object : SimpleSdpObserver() {
            override fun onSetSuccess() {
                remoteDescriptionSet = true
                flushPendingRemoteCandidates()
            }

            override fun onSetFailure(p0: String?) = onError(p0 ?: "Failed to apply remote answer")
        }, answer)
    }

    fun addRemoteIceCandidate(candidate: IceCandidate) {
        val pc = peerConnection
        if (pc != null && remoteDescriptionSet) {
            runCatching { pc.addIceCandidate(candidate) }
        } else {
            if (pendingRemoteCandidates.size < 128) {
                pendingRemoteCandidates.add(candidate)
            }
        }
    }

    private fun flushPendingRemoteCandidates() {
        val pc = peerConnection ?: return
        val copy = pendingRemoteCandidates.toList()
        pendingRemoteCandidates.clear()
        copy.forEach { runCatching { pc.addIceCandidate(it) } }
    }

    fun attemptIceRestart(): Boolean {
        val pc = peerConnection ?: return false
        if (!remoteDescriptionSet) return false
        val now = System.currentTimeMillis()
        if (isRestartingIce || iceRestartAttempts >= maxIceRestartAttempts) return false
        if (now - lastIceRestartMs < 3500L) return false
        isRestartingIce = true
        lastIceRestartMs = now
        iceRestartAttempts++
        runCatching { pc.restartIce() }
        createRenegotiationOffer(iceRestart = true) {
            isRestartingIce = false
        }
        return true
    }

    private fun createRenegotiationOffer(iceRestart: Boolean, onDone: () -> Unit) {
        val pc = peerConnection ?: run {
            onDone()
            return
        }
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "true"))
            if (iceRestart) {
                mandatory.add(MediaConstraints.KeyValuePair("IceRestart", "true"))
            }
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(p0: SessionDescription?) {
                val sdp = p0 ?: run { onDone(); return }
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() {
                        callbacks.onRenegotiationOffer(sdp.description, videoEnabledForCall || _localVideoTrack.value != null)
                        onDone()
                    }
                    override fun onSetFailure(p0: String?) { onDone() }
                }, sdp)
            }
            override fun onCreateFailure(p0: String?) { onDone() }
        }, constraints)
    }

    fun setMuted(muted: Boolean) {
        runCatching { localAudioTrack?.setEnabled(!muted) }
    }

    fun setSpeakerphone(enabled: Boolean) {
        val am = audioManager ?: return
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (enabled) {
                    val speaker = am.availableCommunicationDevices
                        .firstOrNull { it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER }
                    if (speaker != null) am.setCommunicationDevice(speaker)
                } else {
                    am.clearCommunicationDevice()
                }
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = enabled
            }
        }
    }

    private fun startStatsPolling() {
        stopStatsPolling()
        val exec = Executors.newSingleThreadScheduledExecutor()
        statsExecutor = exec
        exec.scheduleAtFixedRate({
            val pc = peerConnection ?: return@scheduleAtFixedRate
            runCatching {
                pc.getStats { report ->
                    var rttMs: Int? = null
                    var route = "direct"
                    var localLevel = 0.0
                    var remoteLevel = 0.0
                    for (stat in report.statsMap.values) {
                        val members = stat.members
                        when (stat.type) {
                            "candidate-pair" -> {
                                val state = members["state"]?.toString()
                                val nominated = members["nominated"] == true || state == "succeeded"
                                if (nominated) {
                                    val rttSec = (members["currentRoundTripTime"] as? Number)?.toDouble()
                                    if (rttSec != null && rttSec > 0.0) {
                                        rttMs = (rttSec * 1000.0).toInt().coerceIn(1, 9999)
                                    }
                                    val localId = members["localCandidateId"]?.toString()
                                    val localCand = localId?.let { report.statsMap[it] }
                                    val candType = localCand?.members?.get("candidateType")?.toString()
                                    if (candType == "relay") route = "turn"
                                }
                            }
                            "media-source" -> {
                                if (members["kind"]?.toString() == "audio") {
                                    localLevel = (members["audioLevel"] as? Number)?.toDouble() ?: 0.0
                                }
                            }
                            "inbound-rtp" -> {
                                if (members["kind"]?.toString() == "audio") {
                                    remoteLevel = (members["audioLevel"] as? Number)?.toDouble() ?: 0.0
                                }
                            }
                        }
                    }
                    val quality = when {
                        rttMs == null -> ConnectionQuality.GOOD
                        rttMs <= 120 -> ConnectionQuality.EXCELLENT
                        rttMs <= 280 -> ConnectionQuality.GOOD
                        else -> ConnectionQuality.WEAK
                    }
                    callbacks.onConnectionQualityUpdated(quality, rttMs, route)
                    callbacks.onLocalSpeakingChanged(localLevel > 0.035)
                    callbacks.onRemoteSpeakingChanged(remoteLevel > 0.035)
                }
            }
        }, 1200L, 2200L, TimeUnit.MILLISECONDS)
    }

    private fun stopStatsPolling() {
        runCatching { statsExecutor?.shutdownNow() }
        statsExecutor = null
    }

    private fun closeSessionOnly(clearPendingCandidates: Boolean = true) {
        stopStatsPolling()
        _localVideoTrack.value = null
        _remoteVideoTrack.value = null
        callbacks.onRemoteVideoStateChanged(false)
        runCatching {
            if (videoCaptureStarted) videoCapturer?.stopCapture()
        }
        videoCaptureStarted = false
        runCatching { videoCapturer?.dispose() }
        videoCapturer = null
        runCatching { surfaceTextureHelper?.dispose() }
        surfaceTextureHelper = null
        runCatching { videoSource?.dispose() }
        videoSource = null
        runCatching { peerConnection?.close() }
        runCatching { peerConnection?.dispose() }
        peerConnection = null
        runCatching { localAudioTrack?.dispose() }
        localAudioTrack = null
        runCatching { audioSource?.dispose() }
        audioSource = null
        if (clearPendingCandidates) {
            pendingRemoteCandidates.clear()
        }
        remoteDescriptionSet = false
        renegotiationInFlight = false
        isRestartingIce = false
    }

    fun endCall() {
        closeSessionOnly(clearPendingCandidates = true)
        releaseCallAudioFocus()
    }

    fun releaseAll() {
        endCall()
        synchronized(factoryLock) {
            runCatching { factory?.dispose() }
            factory = null
            runCatching { eglBase?.release() }
            eglBase = null
        }
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(p0: String?) {}
        override fun onSetFailure(p0: String?) {}
    }
}
