package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.SnackSale

@Entity(tableName = "snack_sales")
data class SnackSaleEntity(
    @PrimaryKey
    val id: String,
    val timestamp: Long,
    val itemsSummary: String,
    val totalBirr: Double,
    val itemsCount: Int,
    val syncStatus: String
) {
    fun toDomain(): SnackSale = SnackSale(
        id = id,
        timestamp = timestamp,
        itemsSummary = itemsSummary,
        totalBirr = totalBirr,
        itemsCount = itemsCount,
        syncStatus = syncStatus
    )

    companion object {
        fun fromDomain(sale: SnackSale): SnackSaleEntity = SnackSaleEntity(
            id = sale.id,
            timestamp = sale.timestamp,
            itemsSummary = sale.itemsSummary,
            totalBirr = sale.totalBirr,
            itemsCount = sale.itemsCount,
            syncStatus = sale.syncStatus
        )
    }
}
