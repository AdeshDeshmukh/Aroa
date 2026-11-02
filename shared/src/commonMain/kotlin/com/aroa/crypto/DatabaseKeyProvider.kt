package com.aroa.crypto

/**
 * Platform-agnostic contract for securing and retrieving the local database passphrase.
 * Implemented per platform via hardware-backed security:
 * - Android: Android Keystore (MasterKeys AES-256-GCM)
 * - iOS: Apple Keychain Services (kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly)
 * - Desktop: OS Keyring / Secure Enclave (macOS Keychain, Windows DPAPI, Linux SecretService)
 */
expect class DatabaseKeyProvider {
    fun getOrCreatePassphrase(): ByteArray
}

