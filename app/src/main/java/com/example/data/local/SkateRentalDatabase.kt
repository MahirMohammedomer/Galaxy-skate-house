package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RentalEntity::class,
        SettingsEntity::class,
        SnackItemEntity::class,
        SnackSaleEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class SkateRentalDatabase : RoomDatabase() {
    abstract fun rentalDao(): RentalDao
    abstract fun settingsDao(): SettingsDao
    abstract fun snackDao(): SnackDao

    companion object {
        @Volatile
        private var INSTANCE: SkateRentalDatabase? = null

        val MIGRATION_4_5 = object : androidx.room.migration.Migration(4, 5) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE business_settings ADD COLUMN ownerEmail TEXT NOT NULL DEFAULT 'imadmohammed7219@gmail.com'")
                db.execSQL("ALTER TABLE business_settings ADD COLUMN appAccessPasscode TEXT NOT NULL DEFAULT 'GALAXY-8821'")
                db.execSQL("ALTER TABLE business_settings ADD COLUMN sessionSecret TEXT NOT NULL DEFAULT 'default-session-secret-2026'")
                db.execSQL("ALTER TABLE business_settings ADD COLUMN authorizedStaff TEXT NOT NULL DEFAULT 'imadmohammed7219@gmail.com, Staff Member 1'")
                db.execSQL("ALTER TABLE business_settings ADD COLUMN isAccessLockEnabled INTEGER NOT NULL DEFAULT 1")
            }
        }

        fun getDatabase(context: Context): SkateRentalDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    SkateRentalDatabase::class.java,
                    "skate_rental_db"
                ).addMigrations(MIGRATION_4_5)
                 .fallbackToDestructiveMigration(dropAllTables = false)
                 .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
