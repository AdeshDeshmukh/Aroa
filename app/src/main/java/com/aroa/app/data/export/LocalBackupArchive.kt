package com.aroa.app.data.export

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

internal class BackupAuthenticationException : GeneralSecurityException()
internal class UnsupportedBackupException : IllegalArgumentException()
internal class BackupTooLargeException : IOException()

internal const val MAX_BACKUP_BYTES = 32 * 1024 * 1024

internal fun readBackupBytes(source: InputStream?, maxBytes: Int = MAX_BACKUP_BYTES): ByteArray {
    val input = source ?: throw IOException("Backup source is unavailable")
    return input.use {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var bytesRead = input.read(buffer)
        while (bytesRead != -1) {
            if (bytesRead > maxBytes - output.size()) throw BackupTooLargeException()
            output.write(buffer, 0, bytesRead)
            bytesRead = input.read(buffer)
        }
        output.toByteArray()
    }
}

internal object LocalBackupArchive {
    private val magic = "AROA".encodeToByteArray()
    private const val VERSION: Byte = 1
    private const val SALT_BYTES = 16
    private const val NONCE_BYTES = 12
    private const val TAG_BYTES = 16
    private const val ITERATIONS = 600_000
    private const val KEY_BITS = 256
    private val headerBytes = magic.size + 1 + SALT_BYTES + NONCE_BYTES

    fun isEncrypted(bytes: ByteArray): Boolean =
        bytes.size >= magic.size && magic.indices.all { bytes[it] == magic[it] }

    fun encrypt(json: String, password: CharArray): ByteArray {
        val payload = json.encodeToByteArray()
        try {
            if (payload.size > MAX_BACKUP_BYTES - headerBytes - TAG_BYTES) throw BackupTooLargeException()
            val random = SecureRandom()
            val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
            val nonce = ByteArray(NONCE_BYTES).also(random::nextBytes)
            val header = magic + byteArrayOf(VERSION) + salt + nonce
            val cipher = cipher(Cipher.ENCRYPT_MODE, password, salt, nonce)
            cipher.updateAAD(header)
            return header + cipher.doFinal(payload)
        } finally {
            payload.fill(0)
        }
    }

    fun decrypt(bytes: ByteArray, password: CharArray): String {
        if (bytes.size > MAX_BACKUP_BYTES) throw BackupTooLargeException()
        if (bytes.size < headerBytes + TAG_BYTES || !isEncrypted(bytes) || bytes[magic.size] != VERSION) {
            throw UnsupportedBackupException()
        }

        val saltStart = magic.size + 1
        val nonceStart = saltStart + SALT_BYTES
        val salt = bytes.copyOfRange(saltStart, nonceStart)
        val nonce = bytes.copyOfRange(nonceStart, headerBytes)
        val cipher = cipher(Cipher.DECRYPT_MODE, password, salt, nonce)
        cipher.updateAAD(bytes, 0, headerBytes)
        val payload = try {
            cipher.doFinal(bytes, headerBytes, bytes.size - headerBytes)
        } catch (_: BadPaddingException) {
            // Wrong passwords and authentication failures share a single result.
            throw BackupAuthenticationException()
        }
        return try {
            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(payload)).toString()
        } finally {
            payload.fill(0)
        }
    }

    private fun cipher(mode: Int, password: CharArray, salt: ByteArray, nonce: ByteArray): Cipher {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_BITS)
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BYTES * 8, nonce))
            }
        } finally {
            key.fill(0)
        }
    }
}
