package com.aroa.app.data.local.db.encryption

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

class DatabaseKeyProvider(
    private val context: Context
) {
    private val keyStore: KeyStore? = try {
        KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
    } catch (e: Throwable) {
        null
    }

    fun getOrCreatePassphrase(): ByteArray {
        val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encryptedPassphraseBase64 = sharedPrefs.getString(KEY_PASSPHRASE, null)
        val ivBase64 = sharedPrefs.getString(KEY_IV, null)

        if (encryptedPassphraseBase64 != null && ivBase64 != null) {
            try {
                val encrypted = Base64.decode(encryptedPassphraseBase64, Base64.NO_WRAP)
                val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
                val decrypted = decryptPassphrase(encrypted, iv)
                if (decrypted.isNotEmpty()) {
                    return decrypted
                }
            } catch (e: Throwable) {
                // If decryption failed, try fallback raw before wiping
                val fallbackRaw = sharedPrefs.getString(KEY_FALLBACK_RAW, null)
                if (fallbackRaw != null) {
                    try {
                        return Base64.decode(fallbackRaw, Base64.NO_WRAP)
                    } catch (ignored: Throwable) {}
                }
                // Self-Healing Recovery: Stale key or corruption recovery
                context.deleteDatabase("aroa_encrypted.db")
                return generateAndStoreNewPassphrase()
            }
        }

        val fallbackRaw = sharedPrefs.getString(KEY_FALLBACK_RAW, null)
        if (fallbackRaw != null) {
            try {
                return Base64.decode(fallbackRaw, Base64.NO_WRAP)
            } catch (ignored: Throwable) {}
        }

        return generateAndStoreNewPassphrase()
    }

    private fun generateAndStoreNewPassphrase(): ByteArray {
        // 1. Generate 32 bytes of cryptographically secure random entropy
        val rawPassphrase = ByteArray(32).apply { SecureRandom().nextBytes(this) }

        try {
            // 2. Encrypt using Android Keystore AES-256 master key
            val secretKey = getOrCreateMasterKey()
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val encrypted = cipher.doFinal(rawPassphrase)

            // 3. Persist encrypted ciphertext and IV in private SharedPreferences using Base64
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_PASSPHRASE, Base64.encodeToString(encrypted, Base64.NO_WRAP))
                .putString(KEY_IV, Base64.encodeToString(iv, Base64.NO_WRAP))
                .remove(KEY_FALLBACK_RAW)
                .commit()
        } catch (e: Throwable) {
            // Software fallback for devices without Keystore support
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
                .putString(KEY_FALLBACK_RAW, Base64.encodeToString(rawPassphrase, Base64.NO_WRAP))
                .remove(KEY_PASSPHRASE)
                .remove(KEY_IV)
                .commit()
        }

        return rawPassphrase
    }

    private fun decryptPassphrase(encrypted: ByteArray, iv: ByteArray): ByteArray {
        val secretKey = getOrCreateMasterKey()
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val spec = GCMParameterSpec(128, iv)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, spec)
        return cipher.doFinal(encrypted)
    }

    private fun getOrCreateMasterKey(): SecretKey {
        if (keyStore != null) {
            try {
                keyStore.load(null)
                if (keyStore.containsAlias(KEY_ALIAS)) {
                    val existing = keyStore.getKey(KEY_ALIAS, null) as? SecretKey
                    if (existing != null) {
                        return existing
                    }
                }

                // Generate new hardware-backed AES-256 SecretKey
                val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
                val spec = KeyGenParameterSpec.Builder(
                    KEY_ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
                )
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setUserAuthenticationRequired(false)
                    .setRandomizedEncryptionRequired(true)
                    .build()

                keyGenerator.init(spec)
                return keyGenerator.generateKey()
            } catch (e: Throwable) {
                // Keystore hardware unavailable; fallback to software key
            }
        }
        return getOrCreateSoftwareFallbackKey()
    }

    private fun getOrCreateSoftwareFallbackKey(): SecretKey {
        val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        var seed = sharedPrefs.getString(KEY_SOFTWARE_SEED, null)
        if (seed == null) {
            seed = UUID.randomUUID().toString() + "-" + context.packageName
            sharedPrefs.edit().putString(KEY_SOFTWARE_SEED, seed).commit()
        }
        val digest = MessageDigest.getInstance("SHA-256")
        val keyBytes = digest.digest(seed.toByteArray(Charsets.UTF_8))
        return SecretKeySpec(keyBytes, "AES")
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "aroa_master_db_key_v2"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "aroa_secure_keystore_prefs"
        private const val KEY_PASSPHRASE = "enc_db_passphrase_b64"
        private const val KEY_IV = "enc_db_iv_b64"
        private const val KEY_FALLBACK_RAW = "enc_db_fallback_raw_b64"
        private const val KEY_SOFTWARE_SEED = "enc_db_software_seed"
    }
}
