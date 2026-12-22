package com.example.nostr

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class SavedAccount(
    val pubkey: String,
    val secretHex: String,
    val displayName: String,
    val username: String = "",
    val avatarJson: String? = null,
    val addedAtMs: Long = System.currentTimeMillis()
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("pubkey", pubkey)
        put("secretHex", secretHex)
        put("displayName", displayName)
        put("username", username)
        if (avatarJson != null) put("avatarJson", avatarJson)
        put("addedAtMs", addedAtMs)
    }

    companion object {
        fun fromJson(obj: JSONObject?): SavedAccount? {
            if (obj == null) return null
            val pub = obj.optString("pubkey").trim().lowercase()
            val sec = obj.optString("secretHex").trim().lowercase()
            if (pub.length != 64 || sec.length != 64) return null
            return SavedAccount(
                pubkey = pub,
                secretHex = sec,
                displayName = obj.optString("displayName").trim(),
                username = obj.optString("username").trim(),
                avatarJson = obj.optString("avatarJson").takeIf { it.isNotBlank() },
                addedAtMs = obj.optLong("addedAtMs", 0L)
            )
        }
    }
}

/** Pure in-memory codec and list mutators for saved accounts (unit-testable without AndroidKeyStore). */
object AccountVaultCodec {
    fun encode(accounts: List<SavedAccount>): String = JSONArray().apply {
        accounts.forEach { put(it.toJson()) }
    }.toString()

    fun decode(raw: String?): List<SavedAccount> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { SavedAccount.fromJson(arr.optJSONObject(it)) }
                .distinctBy { it.pubkey }
        }.getOrDefault(emptyList())
    }

    fun upsert(accounts: List<SavedAccount>, entry: SavedAccount): List<SavedAccount> {
        val normPub = entry.pubkey.trim().lowercase()
        val existingIdx = accounts.indexOfFirst { it.pubkey.equals(normPub, ignoreCase = true) }
        return if (existingIdx >= 0) {
            val old = accounts[existingIdx]
            val merged = entry.copy(
                pubkey = normPub,
                secretHex = entry.secretHex.trim().lowercase(),
                displayName = entry.displayName.ifBlank { old.displayName },
                username = entry.username.ifBlank { old.username },
                avatarJson = entry.avatarJson ?: old.avatarJson,
                addedAtMs = old.addedAtMs.takeIf { it > 0L } ?: entry.addedAtMs
            )
            accounts.toMutableList().apply { this[existingIdx] = merged }
        } else {
            accounts + entry.copy(
                pubkey = normPub,
                secretHex = entry.secretHex.trim().lowercase()
            )
        }
    }

    fun remove(accounts: List<SavedAccount>, pubkey: String): List<SavedAccount> {
        val norm = pubkey.trim().lowercase()
        return accounts.filterNot { it.pubkey.equals(norm, ignoreCase = true) }
    }
}

/**
 * Stores unlimited saved Mariagram accounts encrypted with a non-exportable
 * AES-256-GCM wrapping key in AndroidKeyStore.
 */
class AccountVaultStore(private val context: Context) {

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val PREFS = "mariagram_accounts_vault"
        const val ALIAS = "mariagram_accounts_vault_0"
        const val KEY_IV = "vault_iv"
        const val KEY_DATA = "vault_data"
        const val GCM_TAG_BITS = 128
    }

    private fun prefs() = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun wrappingKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE)
        ks.load(null)
        val entry = ks.getEntry(ALIAS, null)
        if (entry is KeyStore.SecretKeyEntry) return entry.secretKey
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

    fun loadAll(): List<SavedAccount> {
        val iv = prefs().getString(KEY_IV, null) ?: return emptyList()
        val sealed = prefs().getString(KEY_DATA, null) ?: return emptyList()
        val raw = runCatching {
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(
                Cipher.DECRYPT_MODE,
                wrappingKey(),
                GCMParameterSpec(GCM_TAG_BITS, Base64.decode(iv, Base64.NO_WRAP))
            )
            String(cipher.doFinal(Base64.decode(sealed, Base64.NO_WRAP)), StandardCharsets.UTF_8)
        }.getOrNull() ?: return emptyList()
        return AccountVaultCodec.decode(raw)
    }

    fun saveAll(accounts: List<SavedAccount>): Boolean {
        return runCatching {
            val encoded = AccountVaultCodec.encode(accounts)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, wrappingKey())
            val iv = cipher.iv
            val sealed = cipher.doFinal(encoded.toByteArray(StandardCharsets.UTF_8))
            prefs().edit()
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .putString(KEY_DATA, Base64.encodeToString(sealed, Base64.NO_WRAP))
                .commit()
        }.getOrDefault(false)
    }

    fun upsert(account: SavedAccount): List<SavedAccount> {
        val updated = AccountVaultCodec.upsert(loadAll(), account)
        saveAll(updated)
        return updated
    }

    fun remove(pubkey: String): List<SavedAccount> {
        val updated = AccountVaultCodec.remove(loadAll(), pubkey)
        saveAll(updated)
        return updated
    }

    fun clearAll() {
        prefs().edit().clear().commit()
    }
}
