package com.example.nostr

import org.bouncycastle.asn1.sec.SECNamedCurves
import org.bouncycastle.crypto.engines.ChaCha7539Engine
import org.bouncycastle.crypto.params.KeyParameter
import org.bouncycastle.crypto.params.ParametersWithIV
import org.bouncycastle.math.ec.ECPoint
import java.math.BigInteger
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Cryptographic primitives for Nostr:
 * secp256k1 keypair derivation, BIP-340 Schnorr signing/verification,
 * secp256k1 ECDH shared secret, SHA-256, HMAC-SHA256, HKDF, ChaCha20, and AES-256-GCM.
 */
object NostrCrypto {

    private val params = SECNamedCurves.getByName("secp256k1")
    private val curve = params.curve
    private val G: ECPoint = params.g
    private val n: BigInteger = params.n
    private val p: BigInteger = curve.field.characteristic
    private val secureRandom = SecureRandom()

    private val tagAux = sha256("BIP0340/aux".toByteArray())
    private val tagNonce = sha256("BIP0340/nonce".toByteArray())
    private val tagChallenge = sha256("BIP0340/challenge".toByteArray())

    fun randomBytes(length: Int): ByteArray {
        val out = ByteArray(length)
        secureRandom.nextBytes(out)
        return out
    }

    fun sha256(data: ByteArray): ByteArray =
        MessageDigest.getInstance("SHA-256").digest(data)

    fun sha256(text: String): ByteArray =
        sha256(text.toByteArray(Charsets.UTF_8))

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(key, "HmacSHA256"))
        return mac.doFinal(data)
    }

    fun hkdfExtract(salt: ByteArray, ikm: ByteArray): ByteArray =
        hmacSha256(salt, ikm)

    fun hkdfExpand(prk: ByteArray, info: ByteArray, length: Int): ByteArray {
        val out = ByteArray(length)
        var block = ByteArray(0)
        var offset = 0
        var counter = 1
        while (offset < length) {
            val input = ByteArray(block.size + info.size + 1)
            System.arraycopy(block, 0, input, 0, block.size)
            System.arraycopy(info, 0, input, block.size, info.size)
            input[input.lastIndex] = counter.toByte()
            block = hmacSha256(prk, input)
            val take = minOf(length - offset, block.size)
            System.arraycopy(block, 0, out, offset, take)
            offset += take
            counter++
        }
        return out
    }

    fun chacha20(key32: ByteArray, nonce12: ByteArray, data: ByteArray): ByteArray {
        val engine = ChaCha7539Engine()
        engine.init(true, ParametersWithIV(KeyParameter(key32), nonce12))
        val out = ByteArray(data.size)
        engine.processBytes(data, 0, data.size, out, 0)
        return out
    }

    fun aes256GcmEncrypt(key32: ByteArray, nonce12: ByteArray, plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key32, "AES"), GCMParameterSpec(128, nonce12))
        return cipher.doFinal(plain)
    }

    fun aes256GcmDecrypt(key32: ByteArray, nonce12: ByteArray, cipherWithTag: ByteArray): ByteArray? =
        try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(key32, "AES"), GCMParameterSpec(128, nonce12))
            cipher.doFinal(cipherWithTag)
        } catch (_: Exception) {
            null
        }

    fun constantTimeEquals(a: ByteArray, b: ByteArray): Boolean =
        MessageDigest.isEqual(a, b)

    fun isValidSecretKey(secret: ByteArray): Boolean {
        if (secret.size != 32) return false
        val d = BigInteger(1, secret)
        return d > BigInteger.ZERO && d < n
    }

    fun generateSecretKeyHex(): String {
        while (true) {
            val candidate = randomBytes(32)
            if (isValidSecretKey(candidate)) {
                return Bech32.toHex(candidate)
            }
        }
    }

    fun derivePublicKey(secret: ByteArray): ByteArray? {
        if (!isValidSecretKey(secret)) return null
        val d = BigInteger(1, secret)
        val point = G.multiply(d).normalize()
        return bigIntTo32Bytes(point.affineXCoord.toBigInteger())
    }

    fun derivePublicKeyHex(secretHex: String): String? {
        val secret = Bech32.fromHex(secretHex) ?: return null
        val pub = derivePublicKey(secret) ?: return null
        return Bech32.toHex(pub)
    }

    fun isValidPublicKey(xOnlyPublic: ByteArray): Boolean =
        liftX(xOnlyPublic) != null

    fun isValidPublicKeyHex(publicHex: String): Boolean {
        val bytes = Bech32.fromHex(publicHex) ?: return false
        return bytes.size == 32 && isValidPublicKey(bytes)
    }

    fun schnorrSign(secret: ByteArray, message32: ByteArray): ByteArray? {
        if (!isValidSecretKey(secret) || message32.size != 32) return null
        val d0 = BigInteger(1, secret)
        val pPoint = G.multiply(d0).normalize()
        val d = if (pPoint.affineYCoord.toBigInteger().testBit(0)) n.subtract(d0) else d0
        val pBytes = bigIntTo32Bytes(pPoint.affineXCoord.toBigInteger())
        val aux = randomBytes(32)
        val tHash = taggedHashPrecomputed(tagAux, aux)
        val dBytes = bigIntTo32Bytes(d)
        val t = ByteArray(32) { i -> (dBytes[i].toInt() xor tHash[i].toInt()).toByte() }
        val rand = taggedHashPrecomputed(tagNonce, t + pBytes + message32)
        val k0 = BigInteger(1, rand).mod(n)
        if (k0 == BigInteger.ZERO) return null
        val rPoint = G.multiply(k0).normalize()
        val k = if (rPoint.affineYCoord.toBigInteger().testBit(0)) n.subtract(k0) else k0
        val rBytes = bigIntTo32Bytes(rPoint.affineXCoord.toBigInteger())
        val eHash = taggedHashPrecomputed(tagChallenge, rBytes + pBytes + message32)
        val e = BigInteger(1, eHash).mod(n)
        val s = k.add(e.multiply(d)).mod(n)
        return rBytes + bigIntTo32Bytes(s)
    }

    fun schnorrVerify(xOnlyPublic: ByteArray, message32: ByteArray, signature64: ByteArray): Boolean {
        if (xOnlyPublic.size != 32 || message32.size != 32 || signature64.size != 64) return false
        val pPoint = liftX(xOnlyPublic) ?: return false
        val rBytes = signature64.copyOfRange(0, 32)
        val sBytes = signature64.copyOfRange(32, 64)
        val r = BigInteger(1, rBytes)
        val s = BigInteger(1, sBytes)
        if (r >= p || s >= n) return false
        val e = BigInteger(1, taggedHashPrecomputed(tagChallenge, rBytes + xOnlyPublic + message32)).mod(n)
        val sG = G.multiply(s)
        val eP = pPoint.multiply(e).negate()
        val rPoint = sG.add(eP).normalize()
        if (rPoint.isInfinity) return false
        if (rPoint.affineYCoord.toBigInteger().testBit(0)) return false
        return rPoint.affineXCoord.toBigInteger() == r
    }

    /** secp256k1 ECDH returning the 32-byte x-coordinate (matches libsecp256k1 copyXCoordinate). */
    fun sharedSecretX(secret: ByteArray, xOnlyPublic: ByteArray): ByteArray? {
        if (!isValidSecretKey(secret) || xOnlyPublic.size != 32) return null
        val point = liftX(xOnlyPublic) ?: return null
        val d = BigInteger(1, secret)
        val shared = point.multiply(d).normalize()
        if (shared.isInfinity) return null
        return bigIntTo32Bytes(shared.affineXCoord.toBigInteger())
    }

    private fun liftX(xBytes: ByteArray): ECPoint? {
        if (xBytes.size != 32) return null
        val x = BigInteger(1, xBytes)
        if (x >= p) return null
        val compressed = ByteArray(33)
        compressed[0] = 0x02
        System.arraycopy(xBytes, 0, compressed, 1, 32)
        return try {
            val point = curve.decodePoint(compressed).normalize()
            if (point.isInfinity || !point.isValid) null else point
        } catch (_: Exception) {
            null
        }
    }

    private fun taggedHashPrecomputed(tagDigest: ByteArray, msg: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        md.update(tagDigest)
        md.update(tagDigest)
        md.update(msg)
        return md.digest()
    }

    private fun bigIntTo32Bytes(value: BigInteger): ByteArray {
        val raw = value.toByteArray()
        return when {
            raw.size == 32 -> raw
            raw.size > 32 -> raw.copyOfRange(raw.size - 32, raw.size)
            else -> ByteArray(32).also { dst ->
                System.arraycopy(raw, 0, dst, 32 - raw.size, raw.size)
            }
        }
    }
}
