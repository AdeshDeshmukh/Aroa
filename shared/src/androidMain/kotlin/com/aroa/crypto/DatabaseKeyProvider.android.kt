package com.aroa.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

actual class DatabaseKeyProvider(
    private val context: Context
) {
    actual fun getOrCreatePassphrase(): ByteArray {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val encryptedKeyBase64 = prefs.getString(KEY_PASSPHRASE, null)
        val ivBase64 = prefs.getString(KEY_IV, null)

        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val secretKey = getOrCreateMasterKey(keyStore)

        return if (encryptedKeyBase64 != null && ivBase64 != null) {
            decrypt(secretKey, encryptedKeyBase64, ivBase64)
        } else {
            generateAndPersistNewPassphrase(secretKey, prefs)
        }
    }

    private fun getOrCreateMasterKey(keyStore: KeyStore): SecretKey {
        if (!keyStore.containsAlias(MASTER_KEY_ALIAS)) {
            val keyGenerator = KeyGenerator.getInstance(
                KeyProperties.KEY_ALGORITHM_AES,
                KEYSTORE_PROVIDER
            )
            val spec = KeyGenParameterSpec.Builder(
                MASTER_KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }
        return (keyStore.getEntry(MASTER_KEY_ALIAS, null) as KeyStore.SecretKeyEntry).secretKey
    }

    private fun generateAndPersistNewPassphrase(
        secretKey: SecretKey,
        prefs: android.content.SharedPreferences
    ): ByteArray {
        val rawPassphrase = ByteArray(32).also { SecureRandom().nextBytes(it) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val encrypted = cipher.doFinal(rawPassphrase)
        val iv = cipher.iv

        prefs.edit()
            .putString(KEY_PASSPHRASE, android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP))
            .putString(KEY_IV, android.util.Base64.encodeToString(iv, android.util.Base64.NO_WRAP))
            .apply()

        return rawPassphrase
    }

    private fun decrypt(secretKey: SecretKey, encryptedBase64: String, ivBase64: String): ByteArray {
        val encrypted = android.util.Base64.decode(encryptedBase64, android.util.Base64.NO_WRAP)
        val iv = android.util.Base64.decode(ivBase64, android.util.Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(128, iv))
        return cipher.doFinal(encrypted)
    }

    companion object {
        private const val PREFS_NAME = "aroa_secure_keystore"
        private const val KEY_PASSPHRASE = "enc_db_passphrase"
        private const val KEY_IV = "enc_db_iv"
        private const val MASTER_KEY_ALIAS = "aroa_master_db_key"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
    }
}

