package com.aroa.sync

import com.aroa.util.currentTimeMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

sealed interface SyncState {
    data object Idle : SyncState
    data object InProgress : SyncState
    data class Success(val lastSyncTimestamp: Long, val version: Long) : SyncState
    data class Failure(val errorMessage: String) : SyncState
}

class SyncManager(
    private val syncClient: SyncClient = SyncClient()
) {
    private val _syncState = MutableStateFlow<SyncState>(SyncState.Idle)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    suspend fun performSync(
        deviceId: String,
        encryptedPayload: String,
        currentVersion: Long
    ): Boolean {
        _syncState.value = SyncState.InProgress

        val isHealthy = syncClient.checkHealth()
        if (!isHealthy) {
            _syncState.value = SyncState.Failure("Sync server unreachable")
            return false
        }

        val blob = SyncBlob(
            id = "${deviceId}_${currentVersion}",
            deviceId = deviceId,
            payload = encryptedPayload,
            version = currentVersion
        )

        val pushSuccess = syncClient.pushEncryptedBlob(blob)
        return if (pushSuccess) {
            _syncState.value = SyncState.Success(
                lastSyncTimestamp = currentTimeMillis(),
                version = currentVersion
            )
            true
        } else {
            _syncState.value = SyncState.Failure("Failed to upload encrypted blob to relay")
            false
        }
    }

    suspend fun pullLatestBlob(deviceId: String): String? {
        _syncState.value = SyncState.InProgress
        val blobJson = syncClient.pullEncryptedBlob(deviceId)
        return if (blobJson != null) {
            _syncState.value = SyncState.Success(
                lastSyncTimestamp = currentTimeMillis(),
                version = 1L
            )
            blobJson
        } else {
            _syncState.value = SyncState.Failure("Failed to retrieve blob from relay")
            null
        }
    }

    fun generatePairingCode(): String {
        return (100000..999999).random().toString()
    }
}
