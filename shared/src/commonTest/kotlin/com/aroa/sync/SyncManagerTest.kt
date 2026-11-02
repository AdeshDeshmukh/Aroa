package com.aroa.sync

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SyncManagerTest {

    @Test
    fun `initial sync state is Idle`() {
        val manager = SyncManager()
        assertEquals(SyncState.Idle, manager.syncState.value)
    }

    @Test
    fun `SyncState models retain correct metadata`() {
        val successState = SyncState.Success(lastSyncTimestamp = 1700000000000L, version = 2L)
        assertEquals(1700000000000L, successState.lastSyncTimestamp)
        assertEquals(2L, successState.version)

        val failState = SyncState.Failure("Network timeout")
        assertEquals("Network timeout", failState.errorMessage)
        assertTrue(failState is SyncState)
    }
}
