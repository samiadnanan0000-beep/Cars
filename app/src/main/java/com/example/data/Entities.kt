package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "level_progress")
data class LevelProgressEntity(
    @PrimaryKey val levelNumber: Int,
    val unlocked: Boolean,
    val completed: Boolean,
    val bestScore: Int,
    val bestMasteryPercent: Int,
    val stars: Int
)

@Entity(tableName = "attempt_records")
data class AttemptRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val timestampMs: Long,
    val levelNumber: Int,
    val modeName: String,
    val vehicleId: String,
    val score: Int,
    val masteryPercent: Int,
    val passed: Boolean,
    val durationSec: Int,
    val violationCount: Int,
    val summaryNote: String
)

@Entity(tableName = "user_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val languageCode: String = "AR",
    val selectedVehicleId: String = "school_hatch",
    val steeringMode: String = "WHEEL",
    val graphicsQuality: String = "MEDIUM",
    val sfxEnabled: Boolean = true,
    val gyroscopeSensitivity: Float = 1.0f,
    val certificateEarned: Boolean = false,
    val certificateDateMs: Long = 0L,
    val driverName: String = "متدرب الأكاديمية",
    val coins: Int = 500
)

@Entity(tableName = "control_layout")
data class ControlLayoutEntity(
    @PrimaryKey val elementId: String,
    val offsetXFraction: Float,
    val offsetYFraction: Float,
    val scale: Float,
    val alpha: Float
)

@Entity(tableName = "vehicle_tuning")
data class VehicleTuningEntity(
    @PrimaryKey val vehicleId: String,
    val owned: Boolean,
    val paintColorIndex: Int,
    val engineLevel: Int,
    val brakeLevel: Int,
    val suspensionLevel: Int
)
