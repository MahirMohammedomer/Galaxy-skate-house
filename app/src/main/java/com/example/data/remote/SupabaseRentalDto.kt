package com.example.data.remote

import com.example.model.Rental
import org.json.JSONArray
import org.json.JSONObject

data class SupabaseRentalDto(
    val id: String,
    val skateNumber: String?,
    val customerName: String?,
    val startedAt: Long,
    val durationMinutes: Int,
    val priceBirr: Double,
    val status: String,
    val returnedAt: Long?,
    val updatedAt: Long,
    val photoBase64: String? = null,
    val photoPurged: Boolean = false,
    val isPaused: Boolean = false,
    val pausedAt: Long? = null,
    val totalPausedDurationMs: Long = 0L
) {
    fun toDomain(localPhotoPath: String? = null, syncStatus: String = "SYNCED"): Rental = Rental(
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
        photoPath = if (photoPurged) null else localPhotoPath,
        photoBase64 = if (photoPurged) null else photoBase64,
        photoPurged = photoPurged,
        isPaused = isPaused,
        pausedAt = pausedAt,
        totalPausedDurationMs = totalPausedDurationMs
    )

    fun toJsonObject(): JSONObject {
        val json = JSONObject()
        json.put("id", id)
        if (skateNumber != null) json.put("skate_number", skateNumber) else json.put("skate_number", JSONObject.NULL)
        if (customerName != null) json.put("customer_name", customerName) else json.put("customer_name", JSONObject.NULL)
        json.put("started_at", startedAt)
        json.put("duration_minutes", durationMinutes)
        json.put("price_birr", priceBirr)
        json.put("status", status)
        if (returnedAt != null) json.put("returned_at", returnedAt) else json.put("returned_at", JSONObject.NULL)
        json.put("updated_at", updatedAt)
        if (!photoPurged && !photoBase64.isNullOrBlank()) {
            json.put("photo_base64", photoBase64)
        } else {
            json.put("photo_base64", JSONObject.NULL)
        }
        json.put("photo_purged", photoPurged)
        json.put("is_paused", isPaused)
        if (pausedAt != null) json.put("paused_at", pausedAt) else json.put("paused_at", JSONObject.NULL)
        json.put("total_paused_duration_ms", totalPausedDurationMs)
        return json
    }

    companion object {
        fun fromDomain(rental: Rental): SupabaseRentalDto = SupabaseRentalDto(
            id = rental.id,
            skateNumber = rental.skateNumber,
            customerName = rental.customerName,
            startedAt = rental.startedAt,
            durationMinutes = rental.durationMinutes,
            priceBirr = rental.priceBirr,
            status = rental.status,
            returnedAt = rental.returnedAt,
            updatedAt = rental.updatedAt,
            photoBase64 = if (rental.photoPurged) null else rental.photoBase64,
            photoPurged = rental.photoPurged,
            isPaused = rental.isPaused,
            pausedAt = rental.pausedAt,
            totalPausedDurationMs = rental.totalPausedDurationMs
        )

        fun fromJsonObject(json: JSONObject): SupabaseRentalDto {
            val isPurged = json.optBoolean("photo_purged", false)
            val b64 = if (isPurged || json.isNull("photo_base64")) null else json.optString("photo_base64").ifBlank { null }
            val isPaused = json.optBoolean("is_paused", false)
            val pausedAt = if (json.isNull("paused_at")) null else json.optLong("paused_at")
            val totalPaused = json.optLong("total_paused_duration_ms", 0L)

            return SupabaseRentalDto(
                id = json.optString("id", ""),
                skateNumber = if (json.isNull("skate_number")) null else json.optString("skate_number").ifBlank { null },
                customerName = if (json.isNull("customer_name")) null else json.optString("customer_name").ifBlank { null },
                startedAt = json.optLong("started_at", System.currentTimeMillis()),
                durationMinutes = json.optInt("duration_minutes", 30),
                priceBirr = json.optDouble("price_birr", 150.0),
                status = json.optString("status", "ACTIVE"),
                returnedAt = if (json.isNull("returned_at")) null else json.optLong("returned_at"),
                updatedAt = json.optLong("updated_at", System.currentTimeMillis()),
                photoBase64 = b64,
                photoPurged = isPurged,
                isPaused = isPaused,
                pausedAt = pausedAt,
                totalPausedDurationMs = totalPaused
            )
        }

        fun fromJsonArray(jsonArray: JSONArray): List<SupabaseRentalDto> {
            val list = mutableListOf<SupabaseRentalDto>()
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.optJSONObject(i)
                if (obj != null) {
                    list.add(fromJsonObject(obj))
                }
            }
            return list
        }
    }
}
