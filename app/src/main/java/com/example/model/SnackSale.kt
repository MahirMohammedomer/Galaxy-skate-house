package com.example.model

data class SnackSale(
    val id: String,
    val timestamp: Long,
    val itemsSummary: String,
    val totalBirr: Double,
    val itemsCount: Int = 1,
    val syncStatus: String = "LOCAL" // "LOCAL", "PENDING_SYNC", "SYNCED"
)
