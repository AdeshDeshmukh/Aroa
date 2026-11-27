package com.aroa.app.data.local.datastore

import android.util.Base64
import androidx.datastore.core.DataMigration
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.aroa.app.data.local.db.encryption.AndroidKeystoreAesKey
import java.io.IOException
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONObject

internal class ProtectedPreferencesUnavailable(cause: Exception? = null) :
    IOException("Protected preferences could not be opened", cause)

internal class ProtectedPreferenceField<T : Any>(
    private val key: Preferences.Key<T>,
    private val decode: (JSONObject, String) -> T
) {
    fun hasLegacyValue(preferences: Preferences): Boolean = key in preferences

    fun copyToJson(preferences: Preferences, json: JSONObject) {
        preferences[key]?.let { json.put(key.name, it) }
    }

    fun readFromJson(json: JSONObject, target: MutablePreferences) {
        if (json.has(key.name)) target[key] = decode(json, key.name)
    }

    fun removeFrom(preferences: MutablePreferences) {
        preferences.remove(key)
    }
}

internal class ProtectedPreferences(
    private val fields: List<ProtectedPreferenceField<*>>,
    keyAlias: String = "aroa_user_preferences_v1"
) : DataMigration<Preferences> {
    private val keystoreKey = AndroidKeystoreAesKey(keyAlias)

    override suspend fun shouldMigrate(currentData: Preferences): Boolean =
        fields.any { it.hasLegacyValue(currentData) }

    override suspend fun migrate(currentData: Preferences): Preferences {
        val result = currentData.toMutablePreferences()
        update(result) {}
        return result.toPreferences()
    }

    override suspend fun cleanUp() = Unit

    fun read(preferences: Preferences): Preferences {
        val encrypted = preferences[KEY_PROTECTED_PREFERENCES] ?: return preferences
        return protectOperation {
            val envelope = Base64.decode(encrypted, Base64.NO_WRAP)
            check(envelope.size >= 1 + NONCE_BYTES + TAG_BITS / 8 && envelope[0] == VERSION)
            val key = keystoreKey.existing() ?: throw ProtectedPreferencesUnavailable()
            val nonce = envelope.copyOfRange(1, 1 + NONCE_BYTES)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(TAG_BITS, nonce))
            cipher.updateAAD(DOMAIN)
            val bytes = cipher.doFinal(envelope, 1 + NONCE_BYTES, envelope.size - 1 - NONCE_BYTES)
            try {
                val values = JSONObject(bytes.toString(Charsets.UTF_8))
                val result = preferences.toMutablePreferences()
                fields.forEach { it.readFromJson(values, result) }
                result.toPreferences()
            } finally {
                bytes.fill(0)
            }
        }
    }

    fun update(preferences: MutablePreferences, change: (MutablePreferences) -> Unit) {
        val updated = read(preferences).toMutablePreferences()
        change(updated)
        val json = JSONObject()
        fields.forEach { it.copyToJson(updated, json) }
        val encrypted = protectOperation {
            val key = keystoreKey.existing() ?: keystoreKey.create()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            cipher.updateAAD(DOMAIN)
            val bytes = json.toString().encodeToByteArray()
            try {
                check(cipher.iv.size == NONCE_BYTES)
                Base64.encodeToString(byteArrayOf(VERSION) + cipher.iv + cipher.doFinal(bytes), Base64.NO_WRAP)
            } finally {
                bytes.fill(0)
            }
        }

        // DataStore commits the replacement and removal together.
        preferences[KEY_PROTECTED_PREFERENCES] = encrypted
        fields.forEach { it.removeFrom(preferences) }
    }

    private inline fun <T> protectOperation(block: () -> T): T = try {
        block()
    } catch (error: ProtectedPreferencesUnavailable) {
        throw error
    } catch (error: Exception) {
        throw ProtectedPreferencesUnavailable(error)
    }

    companion object {
        private val KEY_PROTECTED_PREFERENCES = stringPreferencesKey("protected_preferences_v1")
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val VERSION: Byte = 1
        private const val NONCE_BYTES = 12
        private const val TAG_BITS = 128
        private val DOMAIN = "com.aroa.app/secure-preferences/v1".encodeToByteArray()
    }
}
