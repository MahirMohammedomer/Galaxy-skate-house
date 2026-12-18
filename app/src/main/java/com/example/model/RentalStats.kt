package com.example.model

data class DayRevenue(
    val dayLabel: String,
    val dateEpochDay: Long,
    val revenue: Double,
    val count: Int,
    val skateRevenue: Double = 0.0,
    val snackRevenue: Double = 0.0
)

data class RentalStats(
    val totalSkates: Int = 50,
    val availableCount: Int = 50,
    val rentingCount: Int = 0,
    val overdueCount: Int = 0,
    val todayRevenue: Double = 0.0,
    val todayRentalsCount: Int = 0,
    val todaySkateRevenue: Double = 0.0,
    val todaySnackRevenue: Double = 0.0,
    val todaySnackCount: Int = 0,
    val weekRevenue: Double = 0.0,
    val weekRentalsCount: Int = 0,
    val monthRevenue: Double = 0.0,
    val monthRentalsCount: Int = 0,
    val avgDurationMinutes: Int = 30,
    val dailyBreakdown: List<DayRevenue> = emptyList()
)
