package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Rental

@Entity(tableName = "rentals")
data class RentalEntity(
    @PrimaryKey
    val id: String,
    val skateNumber: String?,
    val customerName: String?,
    val startedAt: Long,
    val durationMinutes: Int,
    val priceBirr: Double,
    val status: String, // "ACTIVE" or "RETURNED"
    val returnedAt: Long?,
    val updatedAt: Long,
    val syncStatus: String, // "LOCAL", "PENDING_SYNC", "SYNCED"
    val photoPath: String? = null,
    val photoBase64: String? = null,
    val photoPurged: Boolean = false,
    val isPaused: Boolean = false,
    val pausedAt: Long? = null,
    val totalPausedDurationMs: Long = 0L
) {
    fun toDomain(): Rental = Rental(
        id = id,
        skateNumber = skateNumber,
        customerName = customerName,
        startedAt = startedAt,
        durationMinutes = durationMinutes,
        priceBirr = priceBirr,
        status = status,
        returnedAt = returnedAt,
        updatedAt = updatedAt,
        syncStatus = syncStatus,
        photoPath = photoPath,
        photoBase64 = photoBase64,
        photoPurged = photoPurged,
        isPaused = isPaused,
        pausedAt = pausedAt,
        totalPausedDurationMs = totalPausedDurationMs
    )

    companion object {
        fun fromDomain(rental: Rental): RentalEntity = RentalEntity(
            id = rental.id,
            skateNumber = rental.skateNumber,
            customerName = rental.customerName,
            startedAt = rental.startedAt,
            durationMinutes = rental.durationMinutes,
            priceBirr = rental.priceBirr,
            status = rental.status,
            returnedAt = rental.returnedAt,
            updatedAt = rental.updatedAt,
            syncStatus = rental.syncStatus,
            photoPath = rental.photoPath,
            photoBase64 = rental.photoBase64,
            photoPurged = rental.photoPurged,
            isPaused = rental.isPaused,
            pausedAt = rental.pausedAt,
            totalPausedDurationMs = rental.totalPausedDurationMs
        )
    }
}
