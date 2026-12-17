package org.telegram.nostr;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Stores each account's Nostr secret key encrypted with a non-exportable AES key held in the Android Keystore.
 * The plaintext key only lives in memory long enough to hand it to the native engine.
 */
final class NostrKeyStore {

    private static final String KEYSTORE = "AndroidKeyStore";
    private static final String PREFS = "nostr_identity";
    private static final int GCM_TAG_BITS = 128;

    private NostrKeyStore() {
    }

    private static String alias(int account) {
        return "nostr_identity_" + account;
    }

    private static SharedPreferences prefs() {
        return ApplicationLoader.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static SecretKey wrappingKey(int account) throws Exception {
        KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
        keyStore.load(null);
        KeyStore.Entry entry = keyStore.getEntry(alias(account), null);
        if (entry instanceof KeyStore.SecretKeyEntry) {
            return ((KeyStore.SecretKeyEntry) entry).getSecretKey();
        }
        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(alias(account), KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        return generator.generateKey();
    }

    static boolean save(int account, String secretHex) {
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, wrappingKey(account));
            byte[] iv = cipher.getIV();
            byte[] sealed = cipher.doFinal(secretHex.getBytes(StandardCharsets.US_ASCII));
            prefs().edit()
                    .putString("iv_" + account, Base64.encodeToString(iv, Base64.NO_WRAP))
                    .putString("key_" + account, Base64.encodeToString(sealed, Base64.NO_WRAP))
                    .commit();
            return true;
        } catch (Exception e) {
            FileLog.e(e);
            return false;
        }
    }

    static String load(int account) {
        String iv = prefs().getString("iv_" + account, null);
        String sealed = prefs().getString("key_" + account, null);
        if (iv == null || sealed == null) {
            return null;
        }
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, wrappingKey(account), new GCMParameterSpec(GCM_TAG_BITS, Base64.decode(iv, Base64.NO_WRAP)));
            return new String(cipher.doFinal(Base64.decode(sealed, Base64.NO_WRAP)), StandardCharsets.US_ASCII);
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        }
    }

    static void clear(int account) {
        prefs().edit().remove("iv_" + account).remove("key_" + account).commit();
        try {
            KeyStore keyStore = KeyStore.getInstance(KEYSTORE);
            keyStore.load(null);
            keyStore.deleteEntry(alias(account));
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
}
