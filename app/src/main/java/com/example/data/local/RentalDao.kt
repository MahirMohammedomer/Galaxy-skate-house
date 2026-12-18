package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RentalDao {
    @Query("SELECT * FROM rentals ORDER BY startedAt DESC")
    fun getAllRentalsFlow(): Flow<List<RentalEntity>>

    @Query("SELECT * FROM rentals WHERE status = 'ACTIVE' ORDER BY startedAt ASC")
    fun getActiveRentalsFlow(): Flow<List<RentalEntity>>

    @Query("SELECT * FROM rentals WHERE status = 'RETURNED' ORDER BY returnedAt DESC")
    fun getReturnedRentalsFlow(): Flow<List<RentalEntity>>

    @Query("SELECT * FROM rentals WHERE id = :id LIMIT 1")
    suspend fun getRentalById(id: String): RentalEntity?

    @Query("SELECT * FROM rentals WHERE syncStatus != 'SYNCED'")
    suspend fun getPendingSyncRentals(): List<RentalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(rental: RentalEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(rentals: List<RentalEntity>)

    @Update
    suspend fun updateRental(rental: RentalEntity)

    @Query("UPDATE rentals SET syncStatus = :syncStatus WHERE id = :id")
    suspend fun updateSyncStatus(id: String, syncStatus: String)

    @Query("UPDATE rentals SET photoPath = NULL, photoBase64 = NULL, photoPurged = 1, updatedAt = :now WHERE id = :id")
    suspend fun purgePhoto(id: String, now: Long = System.currentTimeMillis())

    @Query("DELETE FROM rentals WHERE id = :id")
    suspend fun deleteById(id: String)
}
