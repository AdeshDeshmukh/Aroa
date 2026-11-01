package com.aroa.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class SyncClientTest {

    @Test
    fun `sync blob model correctly retains metadata and base64 payload`() {
        val blob = SyncBlob(
            id = "blob_1",
            deviceId = "device_xyz",
            payload = "ZW5jcnlwdGVkX2Jsb2JfZGF0YQ==",
            version = 1L
        )

        assertEquals("blob_1", blob.id)
        assertEquals("device_xyz", blob.deviceId)
        assertEquals("ZW5jcnlwdGVkX2Jsb2JfZGF0YQ==", blob.payload)
        assertEquals(1L, blob.version)
        assertNotNull(blob)
    }
}

