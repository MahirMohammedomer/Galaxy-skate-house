package com.example.model

enum class SyncStatus {
    SYNCED,
    SYNCING,
    OFFLINE,
    NOT_CONFIGURED,
    ERROR
}

data class SyncState(
    val status: SyncStatus = SyncStatus.NOT_CONFIGURED,
    val lastSyncedAt: Long = 0L,
    val pendingCount: Int = 0,
    val message: String? = null
)
