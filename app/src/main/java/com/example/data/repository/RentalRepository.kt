package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.data.local.RentalDao
import com.example.data.local.RentalEntity
import com.example.data.local.SettingsDao
import com.example.data.local.SettingsEntity
import com.example.data.local.SnackDao
import com.example.data.local.SnackItemEntity
import com.example.data.local.SnackSaleEntity
import com.example.data.remote.SupabaseClient
import com.example.data.remote.SupabaseRentalDto
import com.example.model.BusinessSettings
import com.example.model.CartItem
import com.example.model.Rental
import com.example.model.SnackItem
import com.example.model.SnackSale
import com.example.util.PhotoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.util.UUID

class RentalRepository(
    private val context: Context,
    private val rentalDao: RentalDao,
    private val settingsDao: SettingsDao,
    private val snackDao: SnackDao,
    private val supabaseClient: SupabaseClient = SupabaseClient()
) {
    val allRentals: Flow<List<Rental>> = rentalDao.getAllRentalsFlow().map { list ->
        list.map { it.toDomain() }
    }

    val activeRentals: Flow<List<Rental>> = rentalDao.getActiveRentalsFlow().map { list ->
        list.map { it.toDomain() }
    }

    val returnedRentals: Flow<List<Rental>> = rentalDao.getReturnedRentalsFlow().map { list ->
        list.map { it.toDomain() }
    }

    val settingsFlow: Flow<BusinessSettings> = settingsDao.getSettingsFlow().map { entity ->
        entity?.toDomain() ?: BusinessSettings()
    }

    val allSnackItems: Flow<List<SnackItem>> = snackDao.getAllSnackItemsFlow().map { list ->
        list.map { it.toDomain() }
    }

    val allSnackSales: Flow<List<SnackSale>> = snackDao.getAllSnackSalesFlow().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getSettings(): BusinessSettings = withContext(Dispatchers.IO) {
        settingsDao.getSettings()?.toDomain() ?: BusinessSettings()
    }

    suspend fun saveSettings(settings: BusinessSettings) = withContext(Dispatchers.IO) {
        settingsDao.saveSettings(SettingsEntity.fromDomain(settings))
    }

    suspend fun saveSnackItem(item: SnackItem) = withContext(Dispatchers.IO) {
        snackDao.insertOrUpdateSnackItem(SnackItemEntity.fromDomain(item))
    }

    suspend fun deleteSnackItem(id: String) = withContext(Dispatchers.IO) {
        snackDao.deleteSnackItem(id)
    }

    suspend fun recordSnackSale(cartItems: List<CartItem>): SnackSale = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val isConfigured = isSupabaseConfigured(getSettings())
        val totalBirr = cartItems.sumOf { it.subtotalBirr }
        val totalCount = cartItems.sumOf { it.quantity }
        val summary = cartItems.joinToString(", ") { "${it.quantity}x ${it.snackItem.name}" }
        val sale = SnackSale(
            id = UUID.randomUUID().toString(),
            timestamp = now,
            itemsSummary = summary,
            totalBirr = totalBirr,
            itemsCount = totalCount,
            syncStatus = if (isConfigured) "PENDING_SYNC" else "LOCAL"
        )
        snackDao.insertSnackSale(SnackSaleEntity.fromDomain(sale))
        sale
    }

    suspend fun startRental(
        skateNumber: String?,
        customerName: String?,
        durationMinutes: Int,
        priceBirr: Double,
        photoPath: String? = null,
        photoBase64: String? = null
    ): Rental = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val isConfigured = isSupabaseConfigured(getSettings())
        val rental = Rental(
            id = UUID.randomUUID().toString(),
            skateNumber = skateNumber?.trim()?.ifBlank { null },
            customerName = customerName?.trim()?.ifBlank { null },
            startedAt = now,
            durationMinutes = durationMinutes,
            priceBirr = priceBirr,
            status = "ACTIVE",
            returnedAt = null,
            updatedAt = now,
            syncStatus = if (isConfigured) "PENDING_SYNC" else "LOCAL",
            photoPath = photoPath,
            photoBase64 = photoBase64,
            photoPurged = false
        )
        rentalDao.insertOrUpdate(RentalEntity.fromDomain(rental))
        rental
    }

    suspend fun returnRental(id: String): Result<Rental> = withContext(Dispatchers.IO) {
        val existing = rentalDao.getRentalById(id)
            ?: return@withContext Result.failure(IllegalArgumentException("Rental not found"))

        if (existing.status == "RETURNED") {
            // Already returned, prevent duplicate returns safely
            return@withContext Result.success(existing.toDomain())
        }

        val settings = getSettings()
        val now = System.currentTimeMillis()
        val isImmediatePurge = settings.photoRetentionMinutes == 0

        var currentPhotoPath = existing.photoPath
        var currentPhotoBase64 = existing.photoBase64
        var photoPurged = existing.photoPurged

        if (isImmediatePurge && !photoPurged) {
            PhotoManager.deletePhoto(existing.photoPath)
            currentPhotoPath = null
            currentPhotoBase64 = null
            photoPurged = true
        }

        val isConfigured = isSupabaseConfigured(settings)
        val updated = existing.copy(
            status = "RETURNED",
            returnedAt = now,
            updatedAt = now,
            syncStatus = if (isConfigured) "PENDING_SYNC" else "LOCAL",
            photoPath = currentPhotoPath,
            photoBase64 = currentPhotoBase64,
            photoPurged = photoPurged
        )
        rentalDao.insertOrUpdate(updated)
        Result.success(updated.toDomain())
    }

    suspend fun pauseRental(id: String): Result<Rental> = withContext(Dispatchers.IO) {
        val existing = rentalDao.getRentalById(id)
            ?: return@withContext Result.failure(IllegalArgumentException("Rental not found"))

        if (existing.status != "ACTIVE" || existing.isPaused) {
            return@withContext Result.success(existing.toDomain())
        }

        val settings = getSettings()
        val now = System.currentTimeMillis()
        val isConfigured = isSupabaseConfigured(settings)
        val updated = existing.copy(
            isPaused = true,
            pausedAt = now,
            updatedAt = now,
            syncStatus = if (isConfigured) "PENDING_SYNC" else "LOCAL"
        )
        rentalDao.insertOrUpdate(updated)
        Result.success(updated.toDomain())
    }

    suspend fun resumeRental(id: String): Result<Rental> = withContext(Dispatchers.IO) {
        val existing = rentalDao.getRentalById(id)
            ?: return@withContext Result.failure(IllegalArgumentException("Rental not found"))

        if (existing.status != "ACTIVE" || !existing.isPaused) {
            return@withContext Result.success(existing.toDomain())
        }

        val settings = getSettings()
        val now = System.currentTimeMillis()
        val pauseDuration = (now - (existing.pausedAt ?: now)).coerceAtLeast(0L)
        val newTotalPaused = existing.totalPausedDurationMs + pauseDuration
        val isConfigured = isSupabaseConfigured(settings)

        val updated = existing.copy(
            isPaused = false,
            pausedAt = null,
            totalPausedDurationMs = newTotalPaused,
            updatedAt = now,
            syncStatus = if (isConfigured) "PENDING_SYNC" else "LOCAL"
        )
        rentalDao.insertOrUpdate(updated)
        Result.success(updated.toDomain())
    }

    suspend fun purgeExpiredPhotos(): Int = withContext(Dispatchers.IO) {
        val settings = getSettings()
        val retentionMinutes = settings.photoRetentionMinutes
        val now = System.currentTimeMillis()
        val returned = rentalDao.getReturnedRentalsFlow().firstOrNull() ?: emptyList()

        var purgedCount = 0
        for (entity in returned) {
            val domain = entity.toDomain()
            if (!domain.photoPurged && (domain.photoPath != null || domain.photoBase64 != null)) {
                if (PhotoManager.isRetentionExpired(domain, retentionMinutes, now)) {
                    PhotoManager.deletePhoto(entity.photoPath)
                    val isConfigured = isSupabaseConfigured(settings)
                    rentalDao.insertOrUpdate(
                        entity.copy(
                            photoPath = null,
                            photoBase64 = null,
                            photoPurged = true,
                            updatedAt = now,
                            syncStatus = if (isConfigured) "PENDING_SYNC" else "LOCAL"
                        )
                    )
                    purgedCount++
                }
            }
        }
        purgedCount
    }

    fun getEffectiveSupabaseCredentials(settings: BusinessSettings): Pair<String, String> {
        val url = when {
            settings.customSupabaseUrl.isNotBlank() -> settings.customSupabaseUrl
            else -> try { BuildConfig.SUPABASE_URL } catch (e: Exception) { "" }
        }
        val key = when {
            settings.customSupabaseKey.isNotBlank() -> settings.customSupabaseKey
            else -> try { BuildConfig.SUPABASE_KEY } catch (e: Exception) { "" }
        }
        return Pair(url.trim(), key.trim())
    }

    fun isSupabaseConfigured(settings: BusinessSettings): Boolean {
        val (url, key) = getEffectiveSupabaseCredentials(settings)
        return supabaseClient.isValidConfig(url, key)
    }

    suspend fun testSupabaseConnection(settings: BusinessSettings): Result<Boolean> {
        val (url, key) = getEffectiveSupabaseCredentials(settings)
        return supabaseClient.testConnection(url, key)
    }

    suspend fun syncWithRemote(): Result<Int> = withContext(Dispatchers.IO) {
        val settings = getSettings()
        val (url, key) = getEffectiveSupabaseCredentials(settings)

        if (!supabaseClient.isValidConfig(url, key)) {
            return@withContext Result.failure(IllegalStateException("Supabase not configured"))
        }

        try {
            // Step 1: Push local pending rentals
            val pendingEntities = rentalDao.getPendingSyncRentals()
            if (pendingEntities.isNotEmpty()) {
                val dtosToPush = pendingEntities.map { SupabaseRentalDto.fromDomain(it.toDomain()) }
                val pushResult = supabaseClient.upsertRentals(url, key, dtosToPush)
                if (pushResult.isSuccess) {
                    for (entity in pendingEntities) {
                        rentalDao.updateSyncStatus(entity.id, "SYNCED")
                    }
                } else {
                    val err = pushResult.exceptionOrNull()?.message ?: "Unknown push error"
                    Log.w("RentalRepository", "Push to Supabase failed: $err")
                    return@withContext Result.failure(Exception("Supabase upload error: $err"))
                }
            }

            // Step 2: Fetch remote changes
            val fetchResult = supabaseClient.fetchRentals(url, key, sinceTimestamp = 0L)
            if (fetchResult.isFailure) {
                return@withContext Result.failure(fetchResult.exceptionOrNull() ?: Exception("Fetch error"))
            }

            val remoteDtos = fetchResult.getOrDefault(emptyList())
            var mergedCount = 0

            for (dto in remoteDtos) {
                val localEntity = rentalDao.getRentalById(dto.id)
                if (localEntity == null) {
                    // New record from another device
                    var localPhotoPath: String? = null
                    if (!dto.photoPurged && !dto.photoBase64.isNullOrBlank()) {
                        localPhotoPath = PhotoManager.saveBase64ToFile(context, dto.photoBase64)
                    }
                    rentalDao.insertOrUpdate(
                        RentalEntity.fromDomain(dto.toDomain(localPhotoPath = localPhotoPath, syncStatus = "SYNCED"))
                    )
                    mergedCount++
                } else {
                    // Concurrency safe: If remote is RETURNED, always adopt return state to prevent double returns
                    val isRemoteReturned = dto.status == "RETURNED"
                    val isLocalReturned = localEntity.status == "RETURNED"

                    // Check remote photo purge
                    var resolvedPhotoPath = localEntity.photoPath
                    var resolvedPhotoBase64 = localEntity.photoBase64
                    var resolvedPhotoPurged = localEntity.photoPurged

                    if (dto.photoPurged && !resolvedPhotoPurged) {
                        PhotoManager.deletePhoto(localEntity.photoPath)
                        resolvedPhotoPath = null
                        resolvedPhotoBase64 = null
                        resolvedPhotoPurged = true
                    } else if (resolvedPhotoPath == null && !dto.photoPurged && !dto.photoBase64.isNullOrBlank()) {
                        resolvedPhotoPath = PhotoManager.saveBase64ToFile(context, dto.photoBase64)
                        resolvedPhotoBase64 = dto.photoBase64
                    }

                    if (isRemoteReturned && !isLocalReturned) {
                        // Remote returned first! Adopt it immediately
                        rentalDao.insertOrUpdate(
                            localEntity.copy(
                                status = "RETURNED",
                                returnedAt = dto.returnedAt ?: localEntity.returnedAt ?: dto.updatedAt,
                                updatedAt = dto.updatedAt,
                                syncStatus = "SYNCED",
                                photoPath = resolvedPhotoPath,
                                photoBase64 = resolvedPhotoBase64,
                                photoPurged = resolvedPhotoPurged,
                                isPaused = dto.isPaused,
                                pausedAt = dto.pausedAt,
                                totalPausedDurationMs = dto.totalPausedDurationMs
                            )
                        )
                        mergedCount++
                    } else if (dto.updatedAt > localEntity.updatedAt) {
                        // Remote has newer update
                        rentalDao.insertOrUpdate(
                            localEntity.copy(
                                skateNumber = dto.skateNumber,
                                customerName = dto.customerName,
                                startedAt = dto.startedAt,
                                durationMinutes = dto.durationMinutes,
                                priceBirr = dto.priceBirr,
                                status = dto.status,
                                returnedAt = dto.returnedAt,
                                updatedAt = dto.updatedAt,
                                syncStatus = "SYNCED",
                                photoPath = resolvedPhotoPath,
                                photoBase64 = resolvedPhotoBase64,
                                photoPurged = resolvedPhotoPurged,
                                isPaused = dto.isPaused,
                                pausedAt = dto.pausedAt,
                                totalPausedDurationMs = dto.totalPausedDurationMs
                            )
                        )
                        mergedCount++
                    }
                }
            }

            // Step 3: Push local pending snack sales
            val pendingSales = snackDao.getPendingSyncSales()
            if (pendingSales.isNotEmpty()) {
                val salesToPush = pendingSales.map { it.toDomain() }
                val pushSalesResult = supabaseClient.upsertSnackSales(url, key, salesToPush)
                if (pushSalesResult.isSuccess) {
                    for (entity in pendingSales) {
                        snackDao.updateSaleSyncStatus(entity.id, "SYNCED")
                    }
                } else {
                    val err = pushSalesResult.exceptionOrNull()?.message ?: "Unknown snack push error"
                    Log.w("RentalRepository", "Push snack sales failed: $err")
                    return@withContext Result.failure(Exception("Supabase snack upload error: $err"))
                }
            }

            // Step 4: Fetch remote snack sales
            val fetchSalesResult = supabaseClient.fetchSnackSales(url, key, sinceTimestamp = 0L)
            if (fetchSalesResult.isSuccess) {
                val remoteSales = fetchSalesResult.getOrDefault(emptyList())
                for (sale in remoteSales) {
                    snackDao.insertSnackSale(SnackSaleEntity.fromDomain(sale.copy(syncStatus = "SYNCED")))
                }
            }

            Result.success(mergedCount)
        } catch (e: Exception) {
            Log.e("RentalRepository", "Sync failed", e)
            Result.failure(e)
        }
    }

    suspend fun disconnectAllSharedSessions(): String = withContext(Dispatchers.IO) {
        val current = getSettings()
        val newSecret = "SEC-" + UUID.randomUUID().toString().take(8).uppercase()
        val updated = current.copy(sessionSecret = newSecret)
        saveSettings(updated)
        newSecret
    }

    suspend fun exportBusinessBackup(): String = withContext(Dispatchers.IO) {
        val rentals = rentalDao.getAllRentalsFlow().firstOrNull() ?: emptyList()
        val sales = snackDao.getAllSnackSalesFlow().firstOrNull() ?: emptyList()
        val settings = getSettings()

        val root = org.json.JSONObject()
        root.put("app", "Galaxy Skate")
        root.put("exportTimestamp", System.currentTimeMillis())
        root.put("ownerEmail", settings.ownerEmail)

        val rentalsArray = org.json.JSONArray()
        for (r in rentals) {
            val d = r.toDomain()
            val obj = org.json.JSONObject().apply {
                put("id", d.id)
                put("skateNumber", d.skateNumber ?: "")
                put("customerName", d.customerName ?: "")
                put("startedAt", d.startedAt)
                put("durationMinutes", d.durationMinutes)
                put("priceBirr", d.priceBirr)
                put("status", d.status)
                put("returnedAt", d.returnedAt ?: 0L)
                put("updatedAt", d.updatedAt)
                put("isPaused", d.isPaused)
                put("totalPausedDurationMs", d.totalPausedDurationMs)
            }
            rentalsArray.put(obj)
        }
        root.put("rentals", rentalsArray)

        val salesArray = org.json.JSONArray()
        for (s in sales) {
            val d = s.toDomain()
            val obj = org.json.JSONObject().apply {
                put("id", d.id)
                put("timestamp", d.timestamp)
                put("itemsSummary", d.itemsSummary)
                put("totalBirr", d.totalBirr)
                put("itemsCount", d.itemsCount)
            }
            salesArray.put(obj)
        }
        root.put("snackSales", salesArray)

        root.toString(2)
    }

    suspend fun importBusinessBackup(jsonString: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val root = org.json.JSONObject(jsonString)
            var count = 0

            if (root.has("rentals")) {
                val array = root.getJSONArray("rentals")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val rental = Rental(
                        id = obj.getString("id"),
                        skateNumber = obj.optString("skateNumber").ifBlank { null },
                        customerName = obj.optString("customerName").ifBlank { null },
                        startedAt = obj.getLong("startedAt"),
                        durationMinutes = obj.optInt("durationMinutes", 30),
                        priceBirr = obj.optDouble("priceBirr", 150.0),
                        status = obj.optString("status", "ACTIVE"),
                        returnedAt = if (obj.has("returnedAt") && obj.getLong("returnedAt") > 0) obj.getLong("returnedAt") else null,
                        updatedAt = obj.optLong("updatedAt", System.currentTimeMillis()),
                        syncStatus = "PENDING_SYNC",
                        isPaused = obj.optBoolean("isPaused", false),
                        totalPausedDurationMs = obj.optLong("totalPausedDurationMs", 0L)
                    )
                    rentalDao.insertOrUpdate(RentalEntity.fromDomain(rental))
                    count++
                }
            }

            if (root.has("snackSales")) {
                val array = root.getJSONArray("snackSales")
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val sale = SnackSale(
                        id = obj.getString("id"),
                        timestamp = obj.getLong("timestamp"),
                        itemsSummary = obj.optString("itemsSummary", "Snack Sale"),
                        totalBirr = obj.optDouble("totalBirr", 0.0),
                        itemsCount = obj.optInt("itemsCount", 1),
                        syncStatus = "PENDING_SYNC"
                    )
                    snackDao.insertSnackSale(SnackSaleEntity.fromDomain(sale))
                    count++
                }
            }

            Result.success(count)
        } catch (e: Exception) {
            Log.e("RentalRepository", "Import backup failed", e)
            Result.failure(e)
        }
    }
}
