package com.aroa.app.sync

import com.aroa.sync.SyncBlob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class AroaSyncWorkerTest {

    @Test
    fun `SyncBlob constructs with expected device and version attributes`() {
        val blob = SyncBlob(
            id = "device_test_1",
            deviceId = "device_test",
            payload = "ENCRYPTED_AES256_CIPHERTEXT",
            version = 1L
        )

        assertEquals("device_test_1", blob.id)
        assertEquals("device_test", blob.deviceId)
        assertEquals("ENCRYPTED_AES256_CIPHERTEXT", blob.payload)
        assertEquals(1L, blob.version)
        assertNotNull(blob)
    }
}
