package com.aroa.app.data.local.db.encryption

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.aroa.app.data.local.db.AroaDatabase
import java.io.File
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

internal data class DatabasePassphrase(val bytes: ByteArray, val usesLegacyStorage: Boolean = false)

class DatabaseKeyProvider internal constructor(
    private val context: Context,
    private val keyAlias: String = KEY_ALIAS
) {
    private data class WrappedPassphrase(val encrypted: String, val iv: String)

    private var pendingNewPassphrase: WrappedPassphrase? = null

    @Synchronized
    internal fun getOrCreatePassphrase(): DatabasePassphrase {
        val databaseFile = context.getDatabasePath(AroaDatabase.DATABASE_NAME)
        val hasSidecar = listOf("-wal", "-shm", "-journal").any { File(databaseFile.path + it).exists() }
        check(databaseFile.exists() || !hasSidecar) { "Existing database file is unavailable" }
        pendingNewPassphrase?.let { pending ->
            check(!databaseFile.exists()) { "Existing database key is unavailable" }
            commitWrappedPassphrase(pending)
            pendingNewPassphrase = null
        }
        val preferences = keyPreferences
        val encodedPassphrase = preferences.getString(KEY_PASSPHRASE, null)
        val encodedIv = preferences.getString(KEY_IV, null)
        val rawFallback = preferences.getString(KEY_FALLBACK_RAW, null)
        val legacySeed = preferences.getString(KEY_SOFTWARE_SEED, null)

        if (encodedPassphrase != null && encodedIv != null) {
            val protected = readWrappedPassphrase(encodedPassphrase, encodedIv) { existingKeystoreKey() }
            if (protected != null) return DatabasePassphrase(protected)

            if (legacySeed != null) {
                val legacy = readWrappedPassphrase(encodedPassphrase, encodedIv) {
                    val bytes = MessageDigest.getInstance("SHA-256").digest(legacySeed.toByteArray(Charsets.UTF_8))
                    SecretKeySpec(bytes, "AES")
                }
                if (legacy != null) return DatabasePassphrase(legacy, usesLegacyStorage = true)
            }
        }

        if (rawFallback != null) {
            val legacy = try {
                Base64.decode(rawFallback, Base64.NO_WRAP).takeIf { it.size == PASSPHRASE_BYTES }
            } catch (_: IllegalArgumentException) {
                null
            }
            if (legacy != null) return DatabasePassphrase(legacy, usesLegacyStorage = true)
        }

        check(
            encodedPassphrase == null && encodedIv == null && rawFallback == null && legacySeed == null &&
                !databaseFile.exists()
        ) { "Existing database key is unavailable" }

        val passphrase = ByteArray(PASSPHRASE_BYTES).apply { SecureRandom().nextBytes(this) }
        try {
            val wrapped = wrapPassphrase(passphrase)
            // A failed commit can still update SharedPreferences in memory.
            pendingNewPassphrase = wrapped
            commitWrappedPassphrase(wrapped)
            pendingNewPassphrase = null
        } catch (e: Exception) {
            passphrase.fill(0)
            throw e
        }
        return DatabasePassphrase(passphrase)
    }

    @Synchronized
    internal fun protectLegacyPassphrase(openedPassphrase: ByteArray) {
        commitWrappedPassphrase(wrapPassphrase(openedPassphrase))
    }

    private fun readWrappedPassphrase(
        encodedPassphrase: String,
        encodedIv: String,
        wrappingKey: () -> SecretKey?
    ): ByteArray? = try {
        val key = wrappingKey()
        if (key == null) {
            null
        } else {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val iv = Base64.decode(encodedIv, Base64.NO_WRAP)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            cipher.doFinal(Base64.decode(encodedPassphrase, Base64.NO_WRAP))
                .takeIf { it.size == PASSPHRASE_BYTES }
        }
    } catch (_: Exception) {
        null
    }

    private fun wrapPassphrase(passphrase: ByteArray): WrappedPassphrase {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, existingKeystoreKey() ?: newKeystoreKey())
        val encrypted = cipher.doFinal(passphrase)
        return WrappedPassphrase(
            Base64.encodeToString(encrypted, Base64.NO_WRAP),
            Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
        )
    }

    private fun commitWrappedPassphrase(passphrase: WrappedPassphrase) {
        val saved = keyPreferences.edit().apply {
            putString(KEY_PASSPHRASE, passphrase.encrypted)
            putString(KEY_IV, passphrase.iv)
            remove(KEY_FALLBACK_RAW)
            remove(KEY_SOFTWARE_SEED)
        }.commit()
        check(saved) { "Database key could not be saved" }
    }

    private fun existingKeystoreKey(): SecretKey? =
        KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }.getKey(keyAlias, null) as? SecretKey

    private fun newKeystoreKey(): SecretKey {
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setUserAuthenticationRequired(false)
            .setRandomizedEncryptionRequired(true)
            .build()

        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER).run {
            init(spec)
            generateKey()
        }
    }

    private val keyPreferences: SharedPreferences
        get() = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    companion object {
        private const val PASSPHRASE_BYTES = 32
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
