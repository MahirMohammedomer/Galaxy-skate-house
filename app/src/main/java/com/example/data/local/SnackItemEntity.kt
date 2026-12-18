package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.SnackItem

@Entity(tableName = "snack_items")
data class SnackItemEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val priceBirr: Double,
    val category: String,
    val isAvailable: Boolean
) {
    fun toDomain(): SnackItem = SnackItem(
        id = id,
        name = name,
        priceBirr = priceBirr,
        category = category,
        isAvailable = isAvailable
    )

    companion object {
        fun fromDomain(item: SnackItem): SnackItemEntity = SnackItemEntity(
            id = item.id,
            name = item.name,
            priceBirr = item.priceBirr,
            category = item.category,
            isAvailable = item.isAvailable
        )
    }
}
