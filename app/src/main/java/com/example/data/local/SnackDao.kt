package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SnackDao {
    @Query("SELECT * FROM snack_items ORDER BY name ASC")
    fun getAllSnackItemsFlow(): Flow<List<SnackItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdateSnackItem(item: SnackItemEntity)

    @Query("DELETE FROM snack_items WHERE id = :id")
    suspend fun deleteSnackItem(id: String)

    @Query("SELECT * FROM snack_sales ORDER BY timestamp DESC")
    fun getAllSnackSalesFlow(): Flow<List<SnackSaleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSnackSale(sale: SnackSaleEntity)

    @Query("SELECT * FROM snack_sales WHERE syncStatus != 'SYNCED'")
    suspend fun getPendingSyncSales(): List<SnackSaleEntity>

    @Query("UPDATE snack_sales SET syncStatus = :syncStatus WHERE id = :id")
    suspend fun updateSaleSyncStatus(id: String, syncStatus: String)
}
