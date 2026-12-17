package com.example.nostr

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Stores the Nostr secret key encrypted with a non-exportable AES-256-GCM key held in the Android Keystore.
 */
class NostrKeyStore(private val context: Context) {

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val PREFS = "nostr_identity"
        const val ALIAS = "nostr_identity_0"
        const val KEY_IV = "iv_0"
        const val KEY_DATA = "key_0"
        const val GCM_TAG_BITS = 128
    }

    private fun prefs() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun wrappingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE)
        keyStore.load(null)
        val entry = keyStore.getEntry(ALIAS, null)
        if (entry is KeyStore.SecretKeyEntry) {
            return entry.secretKey
        }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    fun save(secretHex: String): Boolean {
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, wrappingKey())
            val iv = cipher.iv
            val sealed = cipher.doFinal(secretHex.toByteArray(StandardCharsets.US_ASCII))
            prefs().edit()
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_DATA, Base64.encodeToString(sealed, Base64.NO_WRAP))
                .commit()
        } catch (_: Exception) {
            false
        }
    }

    fun load(): String? {
        val iv = prefs().getString(KEY_IV, null) ?: return null
        val sealed = prefs().getString(KEY_DATA, null) ?: return null
        return try {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                wrappingKey(),
                GCMParameterSpec(GCM_TAG_BITS, Base64.decode(iv, Base64.NO_WRAP))
            )
            String(cipher.doFinal(Base64.decode(sealed, Base64.NO_WRAP)), StandardCharsets.US_ASCII)
        } catch (_: Exception) {
            null
        }
    }

    fun clear() {
        prefs().edit().remove(KEY_IV).remove(KEY_DATA).commit()
        try {
            val keyStore = KeyStore.getInstance(KEYSTORE)
            keyStore.load(null)
            keyStore.deleteEntry(ALIAS)
        } catch (_: Exception) {
        }
    }
}
