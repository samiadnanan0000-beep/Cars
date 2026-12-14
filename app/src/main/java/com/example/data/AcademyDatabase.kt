package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        LevelProgressEntity::class,
        AttemptRecordEntity::class,
        SettingsEntity::class,
        ControlLayoutEntity::class,
        VehicleTuningEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AcademyDatabase : RoomDatabase() {
    abstract fun academyDao(): AcademyDao

    companion object {
        @Volatile
        private var INSTANCE: AcademyDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE user_settings ADD COLUMN coins INTEGER NOT NULL DEFAULT 500")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vehicle_tuning (
                        vehicleId TEXT NOT NULL PRIMARY KEY,
                        owned INTEGER NOT NULL,
                        paintColorIndex INTEGER NOT NULL,
                        engineLevel INTEGER NOT NULL,
                        brakeLevel INTEGER NOT NULL,
                        suspensionLevel INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AcademyDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AcademyDatabase::class.java,
                    "driving_academy_3d.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
