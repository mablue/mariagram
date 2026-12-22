package com.example.security

import org.json.JSONObject
import java.nio.ByteBuffer
import java.security.KeyFactory
import java.security.KeyPair
import java.security.KeyPairGenerator
import java.security.MessageDigest
import java.security.PrivateKey
import java.security.PublicKey
import java.security.SecureRandom
import java.security.Signature
import java.security.spec.ECGenParameterSpec
import java.security.spec.X509EncodedKeySpec
import java.util.Arrays
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyAgreement
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Aegis Protocol — Next-generation privacy & resilience layer for Mariagram.
 *
 * Uses strictly standard, audited NIST / IETF cryptographic primitives:
 *  - ECDH (secp256r1 / P-256) ephemeral Diffie-Hellman ratchet (Forward Secrecy + Post-Compromise Security)
 *  - HKDF-SHA256 / HMAC-SHA256 symmetric chain ratchet with immediate old-key memory wiping
 *  - AES-256-GCM authenticated encryption (96-bit CSPRNG IV, 128-bit auth tag)
 *  - Uniform bucket padding + CSPRNG jitter window to blunt relay traffic-analysis metadata leaks
 *  - Dual-signed Key Rotation & Revocation Proof (no central domain or phone number required)
 *  - Symmetric human-verifiable Safety Number + 6-emoji anti-MITM fingerprint
 */
object AegisProtocolEngine {
    private const val AES_KEY_BYTES = 32
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val HEADER_MAGIC: Int = 0x41454731 // "AEG1"
    private val BUCKET_SIZES = intArrayOf(256, 512, 1024, 2048, 4096)
    private val SAFETY_EMOJIS = arrayOf(
        "🦩", "🔐", "🛡️", "🌟", "🔥", "🌊", "🦋", "🍀",
        "⚡", "🎯", "🌙", "💎", "🧭", "🔑", "🪐", "🕊️"
    )
    private val rng = SecureRandom()

    fun generateEphemeralKeyPair(): KeyPair =
        KeyPairGenerator.getInstance("EC").apply {
            initialize(ECGenParameterSpec("secp256r1"), rng)
        }.generateKeyPair()

    fun encodePublicKey(pub: PublicKey): String =
        Base64.getEncoder().encodeToString(pub.encoded)

    fun decodePublicKey(encoded: String): PublicKey {
        val bytes = Base64.getDecoder().decode(encoded)
        return KeyFactory.getInstance("EC").generatePublic(X509EncodedKeySpec(bytes))
    }

    /** Real ECDH shared secret mixed through HKDF-SHA256. */
    fun computeEcdhSharedSecret(localPrivate: PrivateKey, remotePublic: PublicKey): ByteArray {
        val ka = KeyAgreement.getInstance("ECDH")
        ka.init(localPrivate)
        ka.doPhase(remotePublic, true)
        val rawSecret = ka.generateSecret()
        return try {
            hkdfSha256(
                ikm = rawSecret,
                salt = "mariagram-aegis-dh-v1".toByteArray(Charsets.UTF_8),
                info = "root-key".toByteArray(Charsets.UTF_8),
                outLen = AES_KEY_BYTES
            )
        } finally {
            Arrays.fill(rawSecret, 0.toByte())
        }
    }

    fun hkdfSha256(ikm: ByteArray, salt: ByteArray, info: ByteArray, outLen: Int): ByteArray {
        val prk = hmacSha256(if (salt.isEmpty()) ByteArray(32) else salt, ikm)
        val out = ByteArray(outLen)
        var t = ByteArray(0)
        var offset = 0
        var counter = 1
        try {
            while (offset < outLen) {
                val input = ByteArray(t.size + info.size + 1)
                System.arraycopy(t, 0, input, 0, t.size)
                System.arraycopy(info, 0, input, t.size, info.size)
                input[input.size - 1] = counter.toByte()
                val next = hmacSha256(prk, input)
                Arrays.fill(t, 0.toByte())
                Arrays.fill(input, 0.toByte())
                t = next
                val take = minOf(t.size, outLen - offset)
                System.arraycopy(t, 0, out, offset, take)
                offset += take
                counter++
            }
            return out
        } finally {
            Arrays.fill(prk, 0.toByte())
            Arrays.fill(t, 0.toByte())
        }
    }

    private fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    /**
     * Pads plaintext into fixed uniform buckets with CSPRNG filler so relays
     * cannot distinguish short messages ("ok") from longer messages.
     */
    fun padToUniformBucket(plaintext: ByteArray): ByteArray {
        val needed = 8 + plaintext.size
        val targetSize = BUCKET_SIZES.firstOrNull { it >= needed }
            ?: (((needed + 1023) / 1024) * 1024)
        val padded = ByteArray(targetSize)
        rng.nextBytes(padded)
        val buf = ByteBuffer.wrap(padded)
        buf.putInt(HEADER_MAGIC)
        buf.putInt(plaintext.size)
        buf.put(plaintext)
        return padded
    }

    fun unpadUniformBucket(padded: ByteArray): ByteArray {
        require(padded.size >= 8) { "Padded frame too short" }
        val buf = ByteBuffer.wrap(padded)
        val magic = buf.int
        require(magic == HEADER_MAGIC) { "Invalid Aegis frame header" }
        val plainLen = buf.int
        require(plainLen in 0..(padded.size - 8)) { "Corrupt Aegis frame length" }
        val out = ByteArray(plainLen)
        buf.get(out)
        return out
    }

    /** Randomized cover-timing delay window (ms) to blunt traffic correlation. */
    fun computeCoverJitterMs(stealthEnabled: Boolean): Long {
        if (!stealthEnabled) return 0L
        return (120 + rng.nextInt(1480)).toLong()
    }

    /** Encrypts padded payload with AES-256-GCM and binds associated metadata (AAD). */
    fun encryptWithMessageKey(
        messageKey: ByteArray,
        paddedPlaintext: ByteArray,
        aad: ByteArray
    ): Pair<ByteArray, ByteArray> {
        val iv = ByteArray(GCM_IV_BYTES)
        rng.nextBytes(iv)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(messageKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        val ct = cipher.doFinal(paddedPlaintext)
        return iv to ct
    }

    fun decryptWithMessageKey(
        messageKey: ByteArray,
        iv: ByteArray,
        ciphertext: ByteArray,
        aad: ByteArray
    ): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(messageKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(aad)
        return cipher.doFinal(ciphertext)
    }

    /** Symmetric anti-MITM Safety Number (60 digits) + 6 visual emojis from sorted peer pubkeys. */
    data class SafetyFingerprint(
        val numericCode: String,
        val emojiSequence: String,
        val shortHex: String
    )

    fun computeSafetyFingerprint(pubA: String, pubB: String): SafetyFingerprint {
        val sorted = listOf(pubA.trim().lowercase(), pubB.trim().lowercase()).sorted()
        val md = MessageDigest.getInstance("SHA-256")
        md.update("mariagram-aegis-safety-v1".toByteArray(Charsets.UTF_8))
        md.update(sorted[0].toByteArray(Charsets.UTF_8))
        md.update(byteArrayOf(0))
        md.update(sorted[1].toByteArray(Charsets.UTF_8))
        val digest = md.digest()

        val numeric = buildString {
            for (group in 0 until 6) {
                val base = group * 4
                val v = ((digest[base].toInt() and 0xFF) shl 24) or
                    ((digest[base + 1].toInt() and 0xFF) shl 16) or
                    ((digest[base + 2].toInt() and 0xFF) shl 8) or
                    (digest[base + 3].toInt() and 0xFF)
                val fiveDigits = ((v.toLong() and 0xFFFFFFFFL) % 100000L)
                if (group > 0) append(' ')
                append(fiveDigits.toString().padStart(5, '0'))
            }
        }
        val emojis = buildString {
            for (i in 0 until 6) {
                append(SAFETY_EMOJIS[(digest[24 + i].toInt() and 0xFF) % SAFETY_EMOJIS.size])
            }
        }
        val hex = digest.take(8).joinToString("") { "%02x".format(it) }
        return SafetyFingerprint(numericCode = numeric, emojiSequence = emojis, shortHex = hex)
    }

    /**
     * Dual-signed decentralized key rotation & revocation certificate.
     * Proves ownership transition oldKey -> newKey with no central server or phone number.
     */
    data class KeyRotationProof(
        val oldPubKeyB64: String,
        val newPubKeyB64: String,
        val reason: String,
        val epoch: Int,
        val issuedAtSec: Long,
        val oldSignatureB64: String,
        val newSignatureB64: String
    ) {
        fun canonicalPayload(): ByteArray =
            "AEGIS_ROTATE|v1|$epoch|$issuedAtSec|$oldPubKeyB64|$newPubKeyB64|$reason"
                .toByteArray(Charsets.UTF_8)

        fun toJsonString(): String = JSONObject().apply {
            put("type", "aegis_key_rotation")
            put("v", 1)
            put("oldPub", oldPubKeyB64)
            put("newPub", newPubKeyB64)
            put("reason", reason)
            put("epoch", epoch)
            put("ts", issuedAtSec)
            put("sigOld", oldSignatureB64)
            put("sigNew", newSignatureB64)
        }.toString()

        fun verify(): Boolean = runCatching {
            val payload = canonicalPayload()
            val oldOk = verifyEcdsa(decodePublicKey(oldPubKeyB64), payload, oldSignatureB64)
            val newOk = verifyEcdsa(decodePublicKey(newPubKeyB64), payload, newSignatureB64)
            oldOk && newOk && oldPubKeyB64 != newPubKeyB64 && epoch >= 1
        }.getOrDefault(false)

        companion object {
            fun fromJsonString(raw: String?): KeyRotationProof? {
                if (raw.isNullOrBlank()) return null
                return runCatching {
                    val obj = JSONObject(raw)
                    if (obj.optString("type") != "aegis_key_rotation") return@runCatching null
                    KeyRotationProof(
                        oldPubKeyB64 = obj.getString("oldPub"),
                        newPubKeyB64 = obj.getString("newPub"),
                        reason = obj.optString("reason", "scheduled"),
                        epoch = obj.optInt("epoch", 1),
                        issuedAtSec = obj.optLong("ts", 0L),
                        oldSignatureB64 = obj.getString("sigOld"),
                        newSignatureB64 = obj.getString("sigNew")
                    )
                }.getOrNull()
            }
        }
    }

    fun createKeyRotationProof(
        oldKeyPair: KeyPair,
        newKeyPair: KeyPair,
        reason: String = "scheduled_rotation",
        epoch: Int = 1,
        issuedAtSec: Long = System.currentTimeMillis() / 1000L
    ): KeyRotationProof {
        val oldB64 = encodePublicKey(oldKeyPair.public)
        val newB64 = encodePublicKey(newKeyPair.public)
        val payload = "AEGIS_ROTATE|v1|$epoch|$issuedAtSec|$oldB64|$newB64|$reason".toByteArray(Charsets.UTF_8)
        return KeyRotationProof(
            oldPubKeyB64 = oldB64,
            newPubKeyB64 = newB64,
            reason = reason,
            epoch = epoch,
            issuedAtSec = issuedAtSec,
            oldSignatureB64 = signEcdsa(oldKeyPair.private, payload),
            newSignatureB64 = signEcdsa(newKeyPair.private, payload)
        )
    }

    private fun signEcdsa(privateKey: PrivateKey, payload: ByteArray): String {
        val sig = Signature.getInstance("SHA256withECDSA")
        sig.initSign(privateKey, rng)
        sig.update(payload)
        return Base64.getEncoder().encodeToString(sig.sign())
    }

    private fun verifyEcdsa(publicKey: PublicKey, payload: ByteArray, sigB64: String): Boolean {
        val sig = Signature.getInstance("SHA256withECDSA")
        sig.initVerify(publicKey)
        sig.update(payload)
        return sig.verify(Base64.getDecoder().decode(sigB64))
    }

    /** Serialized forward-secret envelope emitted by [AegisRatchetSession.encrypt]. */
    data class RatchetEnvelope(
        val epoch: Int,
        val counter: Int,
        val dhPubB64: String,
        val ivB64: String,
        val ciphertextB64: String,
        val paddedBucketBytes: Int,
        val jitterMs: Long
    ) {
        fun toAad(): ByteArray = "AEG1|$epoch|$counter|$dhPubB64".toByteArray(Charsets.UTF_8)
    }

    /**
     * Stateful Forward-Secret & Post-Compromise-Secure ratchet session.
     * Old chain/message keys are wiped immediately after each step.
     */
    class AegisRatchetSession private constructor(
        private var rootKey: ByteArray,
        private var sendChainKey: ByteArray,
        private var recvChainKey: ByteArray,
        private var localDhPair: KeyPair,
        private val isInitiator: Boolean,
        private var epoch: Int = 1,
        private var sendCounter: Int = 0,
        private var recvCounter: Int = 0
    ) {
        val currentEpoch: Int get() = epoch
        val currentSendCounter: Int get() = sendCounter
        val localDhPublicKeyB64: String get() = encodePublicKey(localDhPair.public)

        /** Advances the send chain key, encrypts into a uniform padded bucket, and wipes the old key. */
        fun encrypt(plaintext: ByteArray, stealthPadding: Boolean = true): RatchetEnvelope {
            val counter = sendCounter++
            val messageKey = hmacSha256(sendChainKey, byteArrayOf(0x01))
            val nextChain = hmacSha256(sendChainKey, byteArrayOf(0x02))
            Arrays.fill(sendChainKey, 0.toByte())
            sendChainKey = nextChain

            val dhPub = encodePublicKey(localDhPair.public)
            val aad = "AEG1|$epoch|$counter|$dhPub".toByteArray(Charsets.UTF_8)
            val payload = if (stealthPadding) padToUniformBucket(plaintext) else plaintext
            return try {
                val (iv, ct) = encryptWithMessageKey(messageKey, payload, aad)
                RatchetEnvelope(
                    epoch = epoch,
                    counter = counter,
                    dhPubB64 = dhPub,
                    ivB64 = Base64.getEncoder().encodeToString(iv),
                    ciphertextB64 = Base64.getEncoder().encodeToString(ct),
                    paddedBucketBytes = payload.size,
                    jitterMs = computeCoverJitterMs(stealthPadding)
                )
            } finally {
                Arrays.fill(messageKey, 0.toByte())
            }
        }

        /**
         * Authenticates & decrypts first, and only advances/wipes the receive chain key
         * after AES-GCM tag verification succeeds so a forged packet cannot brick the session.
         */
        fun decrypt(envelope: RatchetEnvelope, stealthPadding: Boolean = true): ByteArray {
            require(envelope.epoch == epoch) { "Stale or mismatched ratchet epoch" }
            require(envelope.counter == recvCounter) { "Out-of-order or replayed ratchet counter" }
            val messageKey = hmacSha256(recvChainKey, byteArrayOf(0x01))
            val nextChain = hmacSha256(recvChainKey, byteArrayOf(0x02))
            var committed = false
            return try {
                val plainOrPadded = decryptWithMessageKey(
                    messageKey = messageKey,
                    iv = Base64.getDecoder().decode(envelope.ivB64),
                    ciphertext = Base64.getDecoder().decode(envelope.ciphertextB64),
                    aad = envelope.toAad()
                )
                val result = if (stealthPadding) unpadUniformBucket(plainOrPadded) else plainOrPadded
                Arrays.fill(recvChainKey, 0.toByte())
                recvChainKey = nextChain
                recvCounter++
                committed = true
                result
            } finally {
                Arrays.fill(messageKey, 0.toByte())
                if (!committed) Arrays.fill(nextChain, 0.toByte())
            }
        }

        /** Performs a fresh ECDH epoch rekey to heal after any temporary key compromise (PCS). */
        fun rekeyEpoch(remoteNewDhPubB64: String, newLocalPair: KeyPair = generateEphemeralKeyPair()) {
            val remotePub = decodePublicKey(remoteNewDhPubB64)
            val dhSecret = computeEcdhSharedSecret(newLocalPair.private, remotePub)
            val mixed = hkdfSha256(
                ikm = dhSecret,
                salt = rootKey,
                info = "aegis-epoch-${epoch + 1}".toByteArray(Charsets.UTF_8),
                outLen = 96
            )
            Arrays.fill(rootKey, 0.toByte())
            Arrays.fill(sendChainKey, 0.toByte())
            Arrays.fill(recvChainKey, 0.toByte())
            Arrays.fill(dhSecret, 0.toByte())
            rootKey = mixed.copyOfRange(0, 32)
            val chainA = mixed.copyOfRange(32, 64)
            val chainB = mixed.copyOfRange(64, 96)
            sendChainKey = if (isInitiator) chainA else chainB
            recvChainKey = if (isInitiator) chainB else chainA
            Arrays.fill(mixed, 0.toByte())
            localDhPair = newLocalPair
            epoch++
            sendCounter = 0
            recvCounter = 0
        }

        fun wipe() {
            Arrays.fill(rootKey, 0.toByte())
            Arrays.fill(sendChainKey, 0.toByte())
            Arrays.fill(recvChainKey, 0.toByte())
        }

        companion object {
            /** Creates paired initiator/responder sessions sharing a freshly negotiated ECDH root secret. */
            fun fromSharedRoot(
                sharedRootSecret: ByteArray,
                localDhPair: KeyPair,
                isInitiator: Boolean
            ): AegisRatchetSession {
                val derived = hkdfSha256(
                    ikm = sharedRootSecret,
                    salt = "mariagram-aegis-init-v1".toByteArray(Charsets.UTF_8),
                    info = "chains".toByteArray(Charsets.UTF_8),
                    outLen = 96
                )
                val root = derived.copyOfRange(0, 32)
                val chainA = derived.copyOfRange(32, 64)
                val chainB = derived.copyOfRange(64, 96)
                Arrays.fill(derived, 0.toByte())
                return AegisRatchetSession(
                    rootKey = root,
                    sendChainKey = if (isInitiator) chainA else chainB,
                    recvChainKey = if (isInitiator) chainB else chainA,
                    localDhPair = localDhPair,
                    isInitiator = isInitiator
                )
            }
        }
    }
}
