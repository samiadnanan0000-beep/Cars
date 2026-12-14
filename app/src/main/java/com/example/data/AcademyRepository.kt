package com.example.data

import com.example.domain.AppLanguage
import com.example.domain.ControlElementId
import com.example.domain.ControlPlacement
import com.example.domain.CurriculumCatalog
import com.example.domain.GraphicsQuality
import com.example.domain.SimulationResult
import com.example.domain.SteeringMode
import com.example.domain.UpgradePart
import com.example.domain.VehicleTuning
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class AcademyRepository(private val dao: AcademyDao) {

    val levelProgressFlow: Flow<List<LevelProgressEntity>> = dao.observeAllLevelProgress()
    val recentAttemptsFlow: Flow<List<AttemptRecordEntity>> = dao.observeRecentAttempts()
    val settingsFlow: Flow<SettingsEntity> = dao.observeSettings().map { it ?: SettingsEntity() }
    val vehicleTuningsFlow: Flow<Map<String, VehicleTuning>> =
        dao.observeVehicleTunings().map { entities ->
            val map = defaultTunings().associateBy { it.vehicleId }.toMutableMap()
            entities.forEach { e ->
                map[e.vehicleId] = VehicleTuning(
                    vehicleId = e.vehicleId,
                    owned = e.owned,
                    paintColorIndex = e.paintColorIndex,
                    engineLevel = e.engineLevel,
                    brakeLevel = e.brakeLevel,
                    suspensionLevel = e.suspensionLevel
                )
            }
            map
        }

    val controlLayoutsFlow: Flow<Map<ControlElementId, ControlPlacement>> =
        dao.observeControlLayouts().map { list ->
            val defaults = defaultControlPlacements().associateBy { it.id }.toMutableMap()
            list.forEach { entity ->
                runCatching { ControlElementId.valueOf(entity.elementId) }.getOrNull()?.let { id ->
                    defaults[id] = ControlPlacement(
                        id = id,
                        offsetXFraction = entity.offsetXFraction,
                        offsetYFraction = entity.offsetYFraction,
                        scale = entity.scale,
                        alpha = entity.alpha
                    )
                }
            }
            defaults
        }

    suspend fun ensureSeeded() {
        val existingSettings = dao.getSettingsSync()
        if (existingSettings == null) {
            dao.upsertSettings(SettingsEntity())
        }
        val firstLevel = dao.getLevelProgress(1)
        if (firstLevel == null) {
            val initialLevels = CurriculumCatalog.levels.map { level ->
                LevelProgressEntity(
                    levelNumber = level.levelNumber,
                    unlocked = level.levelNumber == 1,
                    completed = false,
                    bestScore = 0,
                    bestMasteryPercent = 0,
                    stars = 0
                )
            }
            dao.upsertAllLevelProgress(initialLevels)
        }
        val schoolTuning = dao.getVehicleTuningSync("school_hatch")
        if (schoolTuning == null) {
            dao.upsertAllVehicleTunings(
                defaultTunings().map {
                    VehicleTuningEntity(
                        vehicleId = it.vehicleId,
                        owned = it.owned,
                        paintColorIndex = it.paintColorIndex,
                        engineLevel = it.engineLevel,
                        brakeLevel = it.brakeLevel,
                        suspensionLevel = it.suspensionLevel
                    )
                }
            )
        }
    }

    suspend fun recordSimulationResult(result: SimulationResult) {
        val summaryNote = if (result.violations.isEmpty()) {
            "Clean run"
        } else {
            "${result.violations.size} violations"
        }
        dao.insertAttempt(
            AttemptRecordEntity(
                timestampMs = System.currentTimeMillis(),
                levelNumber = result.levelNumber,
                modeName = result.mode.name,
                vehicleId = result.vehicleId,
                score = result.score,
                masteryPercent = result.masteryPercent,
                passed = result.passed,
                durationSec = result.durationSec,
                violationCount = result.violations.size,
                summaryNote = summaryNote
            )
        )

        val currentSettings = dao.getSettingsSync() ?: SettingsEntity()
        val updatedCoins = currentSettings.coins + result.coinsEarned

        var updatedCert = currentSettings.certificateEarned
        var updatedCertDate = currentSettings.certificateDateMs

        if (result.levelNumber in 1..10) {
            val current = dao.getLevelProgress(result.levelNumber) ?: LevelProgressEntity(
                levelNumber = result.levelNumber,
                unlocked = true,
                completed = false,
                bestScore = 0,
                bestMasteryPercent = 0,
                stars = 0
            )
            val newStars = when {
                !result.passed -> current.stars
                result.score >= 92 -> 3
                result.score >= 80 -> 2
                else -> 1
            }
            val updated = current.copy(
                unlocked = true,
                completed = current.completed || result.passed,
                bestScore = maxOf(current.bestScore, result.score),
                bestMasteryPercent = maxOf(current.bestMasteryPercent, result.masteryPercent),
                stars = maxOf(current.stars, newStars)
            )
            dao.upsertLevelProgress(updated)

            if (result.passed && result.levelNumber < 10) {
                val next = dao.getLevelProgress(result.levelNumber + 1)
                if (next != null && !next.unlocked) {
                    dao.upsertLevelProgress(next.copy(unlocked = true))
                }
            }

            if (result.passed && result.levelNumber == 10 && !updatedCert) {
                updatedCert = true
                updatedCertDate = System.currentTimeMillis()
            }
        }

        dao.upsertSettings(
            currentSettings.copy(
                coins = updatedCoins,
                certificateEarned = updatedCert,
                certificateDateMs = updatedCertDate
            )
        )
    }

    suspend fun purchaseVehicle(vehicleId: String, priceCoins: Int): Boolean {
        val settings = dao.getSettingsSync() ?: SettingsEntity()
        val current = dao.getVehicleTuningSync(vehicleId) ?: VehicleTuningEntity(vehicleId, false, -1, 1, 1, 1)
        if (current.owned) {
            dao.upsertSettings(settings.copy(selectedVehicleId = vehicleId))
            return true
        }
        if (settings.coins < priceCoins) return false
        dao.upsertSettings(settings.copy(coins = settings.coins - priceCoins, selectedVehicleId = vehicleId))
        dao.upsertVehicleTuning(current.copy(owned = true))
        return true
    }

    suspend fun setVehiclePaint(vehicleId: String, paintIndex: Int) {
        val current = dao.getVehicleTuningSync(vehicleId) ?: VehicleTuningEntity(vehicleId, true, -1, 1, 1, 1)
        dao.upsertVehicleTuning(current.copy(paintColorIndex = paintIndex))
    }

    suspend fun upgradeVehiclePart(vehicleId: String, part: UpgradePart, costCoins: Int): Boolean {
        val settings = dao.getSettingsSync() ?: SettingsEntity()
        val current = dao.getVehicleTuningSync(vehicleId) ?: return false
        if (!current.owned || settings.coins < costCoins) return false

        val updated = when (part) {
            UpgradePart.ENGINE -> if (current.engineLevel >= 3) return false else current.copy(engineLevel = current.engineLevel + 1)
            UpgradePart.BRAKES -> if (current.brakeLevel >= 3) return false else current.copy(brakeLevel = current.brakeLevel + 1)
            UpgradePart.SUSPENSION -> if (current.suspensionLevel >= 3) return false else current.copy(suspensionLevel = current.suspensionLevel + 1)
        }
        dao.upsertSettings(settings.copy(coins = settings.coins - costCoins))
        dao.upsertVehicleTuning(updated)
        return true
    }

    suspend fun updateLanguage(language: AppLanguage) {
        val current = dao.getSettingsSync() ?: SettingsEntity()
        dao.upsertSettings(current.copy(languageCode = language.name))
    }

    suspend fun updateSelectedVehicle(vehicleId: String) {
        val current = dao.getSettingsSync() ?: SettingsEntity()
        dao.upsertSettings(current.copy(selectedVehicleId = vehicleId))
    }

    suspend fun updateSteeringMode(mode: SteeringMode) {
        val current = dao.getSettingsSync() ?: SettingsEntity()
        dao.upsertSettings(current.copy(steeringMode = mode.name))
    }

    suspend fun updateGraphicsQuality(quality: GraphicsQuality) {
        val current = dao.getSettingsSync() ?: SettingsEntity()
        dao.upsertSettings(current.copy(graphicsQuality = quality.name))
    }

    suspend fun updateSfxEnabled(enabled: Boolean) {
        val current = dao.getSettingsSync() ?: SettingsEntity()
        dao.upsertSettings(current.copy(sfxEnabled = enabled))
    }

    suspend fun updateGyroSensitivity(sensitivity: Float) {
        val current = dao.getSettingsSync() ?: SettingsEntity()
        dao.upsertSettings(current.copy(gyroscopeSensitivity = sensitivity.coerceIn(0.5f, 2.0f)))
    }

    suspend fun updateDriverName(name: String) {
        val current = dao.getSettingsSync() ?: SettingsEntity()
        val trimmed = name.trim().take(36)
        if (trimmed.isNotEmpty()) {
            dao.upsertSettings(current.copy(driverName = trimmed))
        }
    }

    suspend fun saveControlPlacement(placement: ControlPlacement) {
        dao.upsertControlLayout(
            ControlLayoutEntity(
                elementId = placement.id.name,
                offsetXFraction = placement.offsetXFraction,
                offsetYFraction = placement.offsetYFraction,
                scale = placement.scale,
                alpha = placement.alpha
            )
        )
    }

    suspend fun resetControlPlacements() {
        dao.upsertAllControlLayouts(
            defaultControlPlacements().map {
                ControlLayoutEntity(
                    elementId = it.id.name,
                    offsetXFraction = it.offsetXFraction,
                    offsetYFraction = it.offsetYFraction,
                    scale = it.scale,
                    alpha = it.alpha
                )
            }
        )
    }

    companion object {
        fun defaultTunings(): List<VehicleTuning> =
            CurriculumCatalog.vehicles.map {
                VehicleTuning(
                    vehicleId = it.id,
                    owned = it.priceCoins == 0,
                    paintColorIndex = -1,
                    engineLevel = 1,
                    brakeLevel = 1,
                    suspensionLevel = 1
                )
            }

        fun defaultControlPlacements(): List<ControlPlacement> =
            ControlElementId.entries.map {
                ControlPlacement(
                    id = it,
                    offsetXFraction = 0f,
                    offsetYFraction = 0f,
                    scale = 1.0f,
                    alpha = 0.90f
                )
            }
    }
}
