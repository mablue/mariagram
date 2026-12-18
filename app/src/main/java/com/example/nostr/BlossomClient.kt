package com.example.nostr

import android.util.Base64
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.File

/**
 * Blossom media client with kind 24242 Nostr authorization,
 * optional AES-256-GCM end-to-end encryption for private chats, and SHA-256 verification.
 */
class BlossomClient(
    @Volatile
    private var httpClient: OkHttpClient
) {
    fun updateHttpClient(client: OkHttpClient) {
        httpClient = client
    }

    data class UploadResult(
        val url: String,
        val sha256: String,
        val originalSha256: String?,
        val keyHex: String?,
        val nonceHex: String?,
        val mimeType: String,
        val size: Long
    )

    fun uploadBytes(
        secret: ByteArray,
        server: String,
        plain: ByteArray,
        mimeType: String,
        encrypt: Boolean
    ): UploadResult? {
        val (payload, originalHash, keyHex, nonceHex, wireMime) = if (encrypt) {
            val key = NostrCrypto.randomBytes(32)
            val nonce = NostrCrypto.randomBytes(12)
            val cipher = NostrCrypto.aes256GcmEncrypt(key, nonce, plain)
            val origHash = Bech32.toHex(NostrCrypto.sha256(plain))
            UploadPayload(
                bytes = cipher,
                originalHash = origHash,
                keyHex = Bech32.toHex(key),
                nonceHex = Bech32.toHex(nonce),
                wireMime = "application/octet-stream"
            ).also { key.fill(0) }
        } else {
            UploadPayload(
                bytes = plain,
                originalHash = null,
                keyHex = null,
                nonceHex = null,
                wireMime = mimeType.ifEmpty { "application/octet-stream" }
            )
        }

        val hash = Bech32.toHex(NostrCrypto.sha256(payload))
        val now = NostrEvent.unixNow()
        val auth = NostrEvent(
            kind = 24242,
            createdAt = now,
            content = "Upload blob",
            tags = listOf(
                listOf("t", "upload"),
                listOf("x", hash),
                listOf("expiration", (now + 600).toString())
            )
        ).sign(secret) ?: return null

        val authHeader = "Nostr " + Base64.encodeToString(
            auth.toJsonString(true).toByteArray(Charsets.UTF_8),
            Base64.NO_WRAP
        )
        val endpoint = server.trimEnd('/') + "/upload"
        val request = Request.Builder()
            .url(endpoint)
            .put(payload.toRequestBody(wireMime.toMediaType()))
            .header("Authorization", authHeader)
            .header("X-SHA-256", hash)
            .build()

        return try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                val body = response.body?.string() ?: return null
                val json = JSONObject(body)
                val url = json.optString("url", "")
                if (!url.startsWith("https://")) return null
                val reportedSha = json.optString("sha256", "")
                if (reportedSha.isNotEmpty() && reportedSha != hash) return null
                UploadResult(
                    url = url,
                    sha256 = hash,
                    originalSha256 = originalHash,
                    keyHex = keyHex,
                    nonceHex = nonceHex,
                    mimeType = mimeType,
                    size = plain.size.toLong()
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    fun downloadToFile(
        url: String,
        expectedSha256: String?,
        keyHex: String?,
        nonceHex: String?,
        outputFile: File
    ): Boolean {
        if (!url.startsWith("https://")) return false
        val request = Request.Builder().url(url).get().build()
        return try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return false
                val bytes = response.body?.bytes() ?: return false
                if (!expectedSha256.isNullOrEmpty()) {
                    val actual = Bech32.toHex(NostrCrypto.sha256(bytes))
                    if (actual != expectedSha256) return false
                }
                val finalBytes = if (!keyHex.isNullOrEmpty() && !nonceHex.isNullOrEmpty()) {
                    val key = Bech32.fromHex(keyHex) ?: return false
                    val nonce = Bech32.fromHex(nonceHex) ?: return false
                    NostrCrypto.aes256GcmDecrypt(key, nonce, bytes) ?: return false
                } else {
                    bytes
                }
                val tmp = File(outputFile.parentFile, outputFile.name + ".part")
                tmp.writeBytes(finalBytes)
                tmp.renameTo(outputFile)
            }
        } catch (_: Exception) {
            false
        }
    }

    private data class UploadPayload(
        val bytes: ByteArray,
        val originalHash: String?,
        val keyHex: String?,
        val nonceHex: String?,
        val wireMime: String
    )
}
