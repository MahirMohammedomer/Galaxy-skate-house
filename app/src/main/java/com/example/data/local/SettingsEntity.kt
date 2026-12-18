package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.BusinessSettings
import com.example.model.IdMode

@Entity(tableName = "business_settings")
data class SettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val totalSkates: Int = 50,
    val defaultPriceBirr: Double = 150.0,
    val defaultDurationMinutes: Int = 30,
    val idMode: String = IdMode.BOTH.name,
    val adminPin: String = "1234",
    val customSupabaseUrl: String = "",
    val customSupabaseKey: String = "",
    val enableCustomerPhoto: Boolean = true,
    val photoRetentionMinutes: Int = 0,
    val ownerEmail: String = "imadmohammed7219@gmail.com",
    val appAccessPasscode: String = "GALAXY-8821",
    val sessionSecret: String = "default-session-secret-2026",
    val authorizedStaff: String = "imadmohammed7219@gmail.com, Staff Member 1",
    val isAccessLockEnabled: Boolean = true
) {
    fun toDomain(): BusinessSettings = BusinessSettings(
        totalSkates = totalSkates,
        defaultPriceBirr = defaultPriceBirr,
        defaultDurationMinutes = defaultDurationMinutes,
        idMode = try { IdMode.valueOf(idMode) } catch (e: Exception) { IdMode.BOTH },
        adminPin = adminPin,
        customSupabaseUrl = customSupabaseUrl,
        customSupabaseKey = customSupabaseKey,
        enableCustomerPhoto = enableCustomerPhoto,
        photoRetentionMinutes = photoRetentionMinutes,
        ownerEmail = ownerEmail,
        appAccessPasscode = appAccessPasscode,
        sessionSecret = sessionSecret,
        authorizedStaff = authorizedStaff,
        isAccessLockEnabled = isAccessLockEnabled
    )

    companion object {
        fun fromDomain(settings: BusinessSettings): SettingsEntity = SettingsEntity(
            id = 1,
            totalSkates = settings.totalSkates,
            defaultPriceBirr = settings.defaultPriceBirr,
            defaultDurationMinutes = settings.defaultDurationMinutes,
            idMode = settings.idMode.name,
            adminPin = settings.adminPin,
            customSupabaseUrl = settings.customSupabaseUrl,
            customSupabaseKey = settings.customSupabaseKey,
            enableCustomerPhoto = settings.enableCustomerPhoto,
            photoRetentionMinutes = settings.photoRetentionMinutes,
            ownerEmail = settings.ownerEmail,
            appAccessPasscode = settings.appAccessPasscode,
            sessionSecret = settings.sessionSecret,
            authorizedStaff = settings.authorizedStaff,
            isAccessLockEnabled = settings.isAccessLockEnabled
        )
    }
}
