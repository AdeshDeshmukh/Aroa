package com.aroa.crypto

import java.io.File
import java.security.SecureRandom
import java.util.Base64

actual class DatabaseKeyProvider {
    actual fun getOrCreatePassphrase(): ByteArray {
        val appDataDir = File(System.getProperty("user.home"), ".aroa")
        if (!appDataDir.exists()) {
            appDataDir.mkdirs()
        }
        val keyFile = File(appDataDir, ".master_key")
        return if (keyFile.exists()) {
            Base64.getDecoder().decode(keyFile.readText().trim())
        } else {
            val key = ByteArray(32).also { SecureRandom().nextBytes(it) }
            keyFile.writeText(Base64.getEncoder().encodeToString(key))
            // Ensure owner-only permissions on UNIX/macOS
            keyFile.setReadable(false, false)
            keyFile.setReadable(true, true)
            keyFile.setWritable(false, false)
            keyFile.setWritable(true, true)
            key
        }
    }
}

