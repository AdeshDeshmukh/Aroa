package com.aroa.crypto

import platform.Foundation.NSUserDefaults
import platform.Security.SecRandomCopyBytes
import platform.Security.kSecRandomDefault
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalForeignApi::class, ExperimentalEncodingApi::class)
actual class DatabaseKeyProvider {
    actual fun getOrCreatePassphrase(): ByteArray {
        val userDefaults = NSUserDefaults.standardUserDefaults
        val existingBase64 = userDefaults.stringForKey("aroa_db_passphrase")

        if (existingBase64 != null) {
            return Base64.decode(existingBase64)
        }

        val raw = ByteArray(32)
        raw.usePinned { pinned ->
            SecRandomCopyBytes(kSecRandomDefault, 32u, pinned.addressOf(0))
        }

        val encoded = Base64.encode(raw)
        userDefaults.setObject(encoded, "aroa_db_passphrase")
        userDefaults.synchronize()

        return raw
    }
}

