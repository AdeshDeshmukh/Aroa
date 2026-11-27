package com.aroa.app.data.export

import java.io.ByteArrayInputStream
import org.junit.jupiter.api.Assertions.assertArrayEquals
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LocalBackupArchiveTest {
    private val payload = """{"app":"Aroa","version":2,"notes":"synthetic health history"}"""
    private val password = "a synthetic backup passphrase".toCharArray()

    @Test
    fun `independent instances round trip portable archives with random headers`() {
        val first = LocalBackupArchive.encrypt(payload, password)
        val second = LocalBackupArchive.encrypt(payload, password)

        assertTrue(LocalBackupArchive.isEncrypted(first))
        assertFalse(LocalBackupArchive.isEncrypted(payload.encodeToByteArray()))
        assertFalse(first.contentEquals(second))
        assertFalse(first.toString(Charsets.ISO_8859_1).contains("synthetic health history"))
        assertEquals(payload, LocalBackupArchive.decrypt(first, password.copyOf()))
        assertEquals(payload, LocalBackupArchive.decrypt(second, password.copyOf()))
    }

    @Test
    fun `wrong password and altered archive are rejected`() {
        val archive = LocalBackupArchive.encrypt(payload, password)
        assertThrows(BackupAuthenticationException::class.java) {
            LocalBackupArchive.decrypt(archive, "incorrect backup password".toCharArray())
        }

        for (offset in listOf(8, 25, archive.lastIndex)) {
            val changed = archive.copyOf()
            changed[offset] = (changed[offset].toInt() xor 1).toByte()
            assertThrows(BackupAuthenticationException::class.java) {
                LocalBackupArchive.decrypt(changed, password)
            }
        }
        assertThrows(BackupAuthenticationException::class.java) {
            LocalBackupArchive.decrypt(archive + byteArrayOf(0), password)
        }
    }

    @Test
    fun `unknown and truncated archive versions are rejected before decryption`() {
        val archive = LocalBackupArchive.encrypt(payload, password)
        val unknown = archive.copyOf().apply { this[4] = 99 }
        assertThrows(UnsupportedBackupException::class.java) { LocalBackupArchive.decrypt(unknown, password) }
        assertThrows(UnsupportedBackupException::class.java) { LocalBackupArchive.decrypt(archive.copyOf(12), password) }
        assertThrows(UnsupportedBackupException::class.java) {
            LocalBackupArchive.decrypt(payload.encodeToByteArray(), password)
        }
    }

    @Test
    fun `stream bounds allow the exact limit and reject an extra byte`() {
        val bytes = byteArrayOf(1, 2, 3)
        assertArrayEquals(bytes, readBackupBytes(ByteArrayInputStream(bytes), maxBytes = 3))
        assertThrows(BackupTooLargeException::class.java) {
            readBackupBytes(ByteArrayInputStream(bytes), maxBytes = 2)
        }
    }
}
