package com.example.model

data class Rental(
    val id: String,
    val skateNumber: String? = null,
    val customerName: String? = null,
    val startedAt: Long,
    val durationMinutes: Int = 30,
    val priceBirr: Double = 150.0,
    val status: String = "ACTIVE", // ACTIVE or RETURNED
    val returnedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val syncStatus: String = "PENDING_SYNC", // "LOCAL", "PENDING_SYNC", "SYNCED"
    val photoPath: String? = null, // Local absolute file path on disk
    val photoBase64: String? = null, // Lightweight compressed thumbnail string for multi-device sync
    val photoPurged: Boolean = false, // Set to true after privacy retention cleanup
    val isPaused: Boolean = false,
    val pausedAt: Long? = null,
    val totalPausedDurationMs: Long = 0L
) {
    val endTime: Long
        get() = startedAt + (durationMinutes * 60_000L) + totalPausedDurationMs

    fun isOverdue(currentTime: Long): Boolean {
        if (status != "ACTIVE") return false
        val effectiveTime = if (isPaused && pausedAt != null) pausedAt else currentTime
        return effectiveTime > endTime
    }

    fun remainingMillis(currentTime: Long): Long {
        val effectiveTime = if (isPaused && pausedAt != null) pausedAt else currentTime
        return (endTime - effectiveTime).coerceAtLeast(0L)
    }

    fun overdueMillis(currentTime: Long): Long {
        val effectiveTime = if (isPaused && pausedAt != null) pausedAt else currentTime
        return if (isOverdue(currentTime)) (effectiveTime - endTime) else 0L
    }

    val syncStatusLabel: String
        get() = when (syncStatus) {
            "SYNCED" -> "Synced"
            "PENDING_SYNC" -> "Sync pending"
            else -> "Saved on this device"
        }

    val isPhotoAvailable: Boolean
        get() = !photoPurged && (!photoPath.isNullOrBlank() || !photoBase64.isNullOrBlank())

    val displayIdentifier: String
        get() {
            val hasSkate = !skateNumber.isNullOrBlank()
            val hasName = !customerName.isNullOrBlank()
            return when {
                hasSkate && hasName -> "$customerName (#$skateNumber)"
                hasSkate -> "Skate #$skateNumber"
                hasName -> customerName!!
                else -> "Unassigned Skate"
            }
        }
}
