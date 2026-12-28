package com.anibu.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Encrypts user-entered drama API keys at rest with an AES-GCM key held by Android Keystore.
 * The encryption key is non-exportable from the Android Keystore.
 */
final class DramaApiKeyStore {
    private static final String STORE = "encrypted_drama_api_keys";
    private static final String ALIAS = "anibu_drama_api_key_aes_gcm";
    private static final String PREFIX = "v1:";
    private DramaApiKeyStore() { }

    static boolean save(Context context, String legacyPrefs, String legacyName, String value) {
        if (context == null || value == null || value.trim().isEmpty()) return false;
        try {
            byte[] iv;
            byte[] encrypted;
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, getKey());
            iv = cipher.getIV();
            encrypted = cipher.doFinal(value.trim().getBytes(StandardCharsets.UTF_8));
            String packed = PREFIX + Base64.encodeToString(iv, Base64.NO_WRAP) + ":"
                    + Base64.encodeToString(encrypted, Base64.NO_WRAP);
            context.getSharedPreferences(STORE, Context.MODE_PRIVATE).edit()
                    .putString(legacyPrefs + ":" + legacyName, packed).commit();
            context.getSharedPreferences(legacyPrefs, Context.MODE_PRIVATE).edit()
                    .remove(legacyName).apply();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    static String get(Context context, String legacyPrefs, String legacyName) {
        if (context == null) return "";
        String id = legacyPrefs + ":" + legacyName;
        String packed = context.getSharedPreferences(STORE, Context.MODE_PRIVATE).getString(id, "");
        if (packed == null || packed.isEmpty()) {
            // One-time migration: encrypt an older plaintext value and remove the old entry.
            String old = context.getSharedPreferences(legacyPrefs, Context.MODE_PRIVATE)
                    .getString(legacyName, "");
            if (old == null || old.isEmpty()) return "";
            if (!save(context, legacyPrefs, legacyName, old)) return "";
            packed = context.getSharedPreferences(STORE, Context.MODE_PRIVATE).getString(id, "");
        }
        try {
            if (!packed.startsWith(PREFIX)) return "";
            String[] parts = packed.substring(PREFIX.length()).split(":", 2);
            if (parts.length != 2) return "";
            byte[] iv = Base64.decode(parts[0], Base64.NO_WRAP);
            byte[] encrypted = Base64.decode(parts[1], Base64.NO_WRAP);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, getKey(), new GCMParameterSpec(128, iv));
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (Exception e) {
            return "";
        }
    }

    private static SecretKey getKey() throws Exception {
        KeyStore store = KeyStore.getInstance("AndroidKeyStore");
        store.load(null);
        java.security.Key existing = store.getKey(ALIAS, null);
        if (existing instanceof SecretKey) return (SecretKey) existing;

        KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        generator.init(new KeyGenParameterSpec.Builder(ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build());
        return generator.generateKey();
    }
}
