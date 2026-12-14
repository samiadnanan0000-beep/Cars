package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AcademyDao {
    @Query("SELECT * FROM level_progress ORDER BY levelNumber ASC")
    fun observeAllLevelProgress(): Flow<List<LevelProgressEntity>>

    @Query("SELECT * FROM level_progress WHERE levelNumber = :levelNumber LIMIT 1")
    suspend fun getLevelProgress(levelNumber: Int): LevelProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLevelProgress(progress: LevelProgressEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllLevelProgress(progressList: List<LevelProgressEntity>)

    @Query("SELECT * FROM attempt_records ORDER BY timestampMs DESC LIMIT 40")
    fun observeRecentAttempts(): Flow<List<AttemptRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: AttemptRecordEntity)

    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    fun observeSettings(): Flow<SettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettingsSync(): SettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: SettingsEntity)

    @Query("SELECT * FROM control_layout")
    fun observeControlLayouts(): Flow<List<ControlLayoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertControlLayout(layout: ControlLayoutEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllControlLayouts(layouts: List<ControlLayoutEntity>)

    @Query("SELECT * FROM vehicle_tuning")
    fun observeVehicleTunings(): Flow<List<VehicleTuningEntity>>

    @Query("SELECT * FROM vehicle_tuning WHERE vehicleId = :vehicleId LIMIT 1")
    suspend fun getVehicleTuningSync(vehicleId: String): VehicleTuningEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVehicleTuning(tuning: VehicleTuningEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAllVehicleTunings(tunings: List<VehicleTuningEntity>)
}
