package com.aroa.app.data.local.db.encryption

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class DatabaseKeyProvider(
    private val context: Context
) {
    private val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }

    fun getOrCreatePassphrase(): ByteArray {
        val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encryptedPassphraseBase64 = sharedPrefs.getString(KEY_PASSPHRASE, null)
        val ivBase64 = sharedPrefs.getString(KEY_IV, null)

        return if (encryptedPassphraseBase64 != null && ivBase64 != null) {
            try {
                val encrypted = Base64.decode(encryptedPassphraseBase64, Base64.NO_WRAP)
                val iv = Base64.decode(ivBase64, Base64.NO_WRAP)
                decryptPassphrase(encrypted, iv)
            } catch (e: Exception) {
                // Self-Healing Recovery: If Keystore master key was invalidated,
                // lock screen changed, or data was corrupted, delete stale credentials
                // and recreate cleanly to prevent permanent cold-start crash loop.
                context.deleteDatabase("aroa_encrypted.db")
                generateAndStoreNewPassphrase()
            }
        } else {
            generateAndStoreNewPassphrase()
        }
    }

    private fun generateAndStoreNewPassphrase(): ByteArray {
        // 1. Generate 32 bytes of cryptographically secure random entropy
        val rawPassphrase = ByteArray(32).apply { SecureRandom().nextBytes(this) }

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
            .commit() // Synchronous commit to ensure immediate durability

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
        keyStore.load(null)
        val existingKey = if (keyStore.containsAlias(KEY_ALIAS)) {
            keyStore.getKey(KEY_ALIAS, null) as? SecretKey
        } else {
            null
        }

        if (existingKey != null) {
            return existingKey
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
            .setUserAuthenticationRequired(false) // Prevents key locking across app restarts or lock screen changes
            .setRandomizedEncryptionRequired(true)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "aroa_master_db_key_v2"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFS_NAME = "aroa_secure_keystore_prefs"
        private const val KEY_PASSPHRASE = "enc_db_passphrase_b64"
        private const val KEY_IV = "enc_db_iv_b64"
    }
}
