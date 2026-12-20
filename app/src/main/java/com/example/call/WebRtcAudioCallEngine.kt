package com.example.call

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import org.webrtc.AudioSource
import org.webrtc.AudioTrack
import org.webrtc.DataChannel
import org.webrtc.IceCandidate
import org.webrtc.MediaConstraints
import org.webrtc.MediaStream
import org.webrtc.PeerConnection
import org.webrtc.PeerConnectionFactory
import org.webrtc.RtpReceiver
import org.webrtc.SdpObserver
import org.webrtc.SessionDescription
import java.util.concurrent.atomic.AtomicBoolean

interface WebRtcCallCallbacks {
    fun onLocalIceCandidate(candidate: IceCandidate)
    fun onConnectionStateChanged(connected: Boolean, failed: Boolean, detail: String)
}

/**
 * Real peer-to-peer WebRTC audio engine using Android's AudioManager, global STUN servers,
 * and built-in/custom TURN relay fallback (UDP, TCP, TLS on ports 80/443).
 * Signaling (SDP offer/answer & trickle ICE) is carried strictly over Mariagram's encrypted
 * NIP-59/NIP-17 direct message envelope.
 */
class WebRtcAudioCallEngine(
    context: Context,
    private val callbacks: WebRtcCallCallbacks
) {
    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    private var previousAudioMode: Int = AudioManager.MODE_NORMAL
    private var focusRequest: AudioFocusRequest? = null

    private var factory: PeerConnectionFactory? = null
    private var peerConnection: PeerConnection? = null
    private var audioSource: AudioSource? = null
    private var localAudioTrack: AudioTrack? = null
    private val initialized = AtomicBoolean(false)
    private val pendingRemoteCandidates = mutableListOf<IceCandidate>()
    private var remoteDescriptionSet = false

    @Volatile private var turnConfig: TurnConfig = TurnConfig()

    fun updateTurnConfig(config: TurnConfig) {
        turnConfig = config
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
        if (!initialized.compareAndSet(false, true)) return
        val initOpts = PeerConnectionFactory.InitializationOptions.builder(appContext)
            .setEnableInternalTracer(false)
            .createInitializationOptions()
        PeerConnectionFactory.initialize(initOpts)
        factory = PeerConnectionFactory.builder()
            .createPeerConnectionFactory()
    }

    private fun acquireCallAudioFocus() {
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

    fun startPeerConnection(): Boolean {
        return runCatching {
            closeSessionOnly()
            ensureFactory()
            acquireCallAudioFocus()
            val f = factory ?: return false

            val activeTurnConfig = turnConfig
            val rtcConfig = PeerConnection.RTCConfiguration(buildIceServers()).apply {
                sdpSemantics = PeerConnection.SdpSemantics.UNIFIED_PLAN
                continualGatheringPolicy = PeerConnection.ContinualGatheringPolicy.GATHER_CONTINUALLY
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
                        PeerConnection.IceConnectionState.COMPLETED ->
                            callbacks.onConnectionStateChanged(connected = true, failed = false, detail = "Connected")
                        PeerConnection.IceConnectionState.FAILED ->
                            callbacks.onConnectionStateChanged(
                                connected = false,
                                failed = true,
                                detail = "Audio connection failed. Try testing TURN or adding a custom TURN server in Settings → Relays."
                            )
                        PeerConnection.IceConnectionState.DISCONNECTED ->
                            callbacks.onConnectionStateChanged(connected = false, failed = false, detail = "Reconnecting…")
                        else -> Unit
                    }
                }

                override fun onIceConnectionReceivingChange(receiving: Boolean) {}
                override fun onIceGatheringChange(state: PeerConnection.IceGatheringState?) {}
                override fun onIceCandidate(candidate: IceCandidate?) {
                    if (candidate != null) callbacks.onLocalIceCandidate(candidate)
                }

                override fun onIceCandidatesRemoved(candidates: Array<out IceCandidate>?) {}
                override fun onAddStream(stream: MediaStream?) {}
                override fun onRemoveStream(stream: MediaStream?) {}
                override fun onDataChannel(dc: DataChannel?) {}
                override fun onRenegotiationNeeded() {}
                override fun onAddTrack(receiver: RtpReceiver?, streams: Array<out MediaStream>?) {}
            }) ?: return false

            val constraints = MediaConstraints().apply {
                mandatory.add(MediaConstraints.KeyValuePair("googEchoCancellation", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googAutoGainControl", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googNoiseSuppression", "true"))
                mandatory.add(MediaConstraints.KeyValuePair("googHighpassFilter", "true"))
            }
            val src = f.createAudioSource(constraints)
            val track = f.createAudioTrack("mg_audio_0", src)
            track.setEnabled(true)
            pc.addTrack(track, listOf("mg_stream"))

            audioSource = src
            localAudioTrack = track
            peerConnection = pc
            remoteDescriptionSet = false
            pendingRemoteCandidates.clear()
            true
        }.getOrDefault(false)
    }

    fun createOffer(onReady: (String) -> Unit, onError: (String) -> Unit) {
        val pc = peerConnection ?: return onError("Call engine not ready")
        val constraints = MediaConstraints().apply {
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveAudio", "true"))
            mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
        }
        pc.createOffer(object : SimpleSdpObserver() {
            override fun onCreateSuccess(sdp: SessionDescription?) {
                if (sdp == null) return onError("Empty SDP offer")
                pc.setLocalDescription(object : SimpleSdpObserver() {
                    override fun onSetSuccess() = onReady(sdp.description)
                    override fun onSetFailure(err: String?) = onError(err ?: "Failed to set local offer")
                }, sdp)
            }

            override fun onCreateFailure(err: String?) = onError(err ?: "Failed to create offer")
        }, constraints)
    }

    fun handleRemoteOfferAndCreateAnswer(
        remoteSdp: String,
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
                    mandatory.add(MediaConstraints.KeyValuePair("OfferToReceiveVideo", "false"))
                }
                pc.createAnswer(object : SimpleSdpObserver() {
                    override fun onCreateSuccess(answerSdp: SessionDescription?) {
                        if (answerSdp == null) return onError("Empty SDP answer")
                        pc.setLocalDescription(object : SimpleSdpObserver() {
                            override fun onSetSuccess() = onAnswerReady(answerSdp.description)
                            override fun onSetFailure(err: String?) = onError(err ?: "Failed to set local answer")
                        }, answerSdp)
                    }

                    override fun onCreateFailure(err: String?) = onError(err ?: "Failed to create answer")
                }, constraints)
            }

            override fun onSetFailure(err: String?) = onError(err ?: "Failed to apply remote offer")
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

            override fun onSetFailure(err: String?) = onError(err ?: "Failed to apply remote answer")
        }, answer)
    }

    fun addRemoteIceCandidate(candidate: IceCandidate) {
        val pc = peerConnection
        if (pc != null && remoteDescriptionSet) {
            pc.addIceCandidate(candidate)
        } else {
            pendingRemoteCandidates.add(candidate)
        }
    }

    private fun flushPendingRemoteCandidates() {
        val pc = peerConnection ?: return
        pendingRemoteCandidates.forEach { pc.addIceCandidate(it) }
        pendingRemoteCandidates.clear()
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

    private fun closeSessionOnly() {
        runCatching { peerConnection?.close() }
        runCatching { peerConnection?.dispose() }
        peerConnection = null
        runCatching { localAudioTrack?.dispose() }
        localAudioTrack = null
        runCatching { audioSource?.dispose() }
        audioSource = null
        pendingRemoteCandidates.clear()
        remoteDescriptionSet = false
    }

    fun endCall() {
        closeSessionOnly()
        releaseCallAudioFocus()
    }

    fun releaseAll() {
        endCall()
        runCatching { factory?.dispose() }
        factory = null
    }

    private open class SimpleSdpObserver : SdpObserver {
        override fun onCreateSuccess(p0: SessionDescription?) {}
        override fun onSetSuccess() {}
        override fun onCreateFailure(p0: String?) {}
        override fun onSetFailure(p0: String?) {}
    }
}
