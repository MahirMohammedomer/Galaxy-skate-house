package com.example.model

enum class IdMode(val label: String, val description: String) {
    BOTH("Name + Skate Number", "Staff can enter either or both (neither is mandatory)"),
    NAME_ONLY("Customer Name Only", "Identify rentals by customer name"),
    SKATE_NUMBER_ONLY("Skate Number Only", "Identify rentals strictly by physical skate number")
}

enum class PhotoRetentionOption(val minutes: Int, val label: String, val description: String) {
    IMMEDIATE(0, "Immediate on Return", "Purge photo as soon as skate is returned"),
    FIFTEEN_MIN(15, "15 Minutes After Return", "Keep briefly for disputes, then auto-delete"),
    ONE_HOUR(60, "1 Hour After Return", "Retain for 1 hour after return, then purge"),
    END_OF_DAY(1440, "24 Hours (End of Day)", "Purge all photos after 24 hours")
}

enum class AppMode {
    STAFF,
    ADMIN
}

data class BusinessSettings(
    val totalSkates: Int = 50,
    val defaultPriceBirr: Double = 150.0,
    val defaultDurationMinutes: Int = 30,
    val idMode: IdMode = IdMode.BOTH,
    val adminPin: String = "1234",
    val customSupabaseUrl: String = "",
    val customSupabaseKey: String = "",
    val enableCustomerPhoto: Boolean = true,
    val photoRetentionMinutes: Int = 0, // 0 = Immediate upon return
    val ownerEmail: String = "imadmohammed7219@gmail.com",
    val appAccessPasscode: String = "GALAXY-8821",
    val sessionSecret: String = "default-session-secret-2026",
    val authorizedStaff: String = "imadmohammed7219@gmail.com, Staff Member 1",
    val isAccessLockEnabled: Boolean = true
)
