package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AcademyDatabase
import com.example.data.AcademyRepository
import com.example.data.AttemptRecordEntity
import com.example.data.LevelProgressEntity
import com.example.data.SettingsEntity
import com.example.domain.AppLanguage
import com.example.domain.ControlElementId
import com.example.domain.ControlPlacement
import com.example.domain.CurriculumCatalog
import com.example.domain.GameMode
import com.example.domain.GraphicsQuality
import com.example.domain.LevelSpec
import com.example.domain.SimulationResult
import com.example.domain.SteeringMode
import com.example.domain.TimeOfDay
import com.example.domain.UpgradePart
import com.example.domain.VehicleSpec
import com.example.domain.VehicleTuning
import com.example.domain.WeatherType
import com.example.domain.WorldType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Home : AppScreen
    data class Curriculum(val filterMode: GameMode? = null) : AppScreen
    data object FreeDriveSetup : AppScreen
    data object Garage : AppScreen
    data class Simulation(val config: ActiveSimConfig) : AppScreen
    data class ResultReport(val result: SimulationResult) : AppScreen
    data object Achievements : AppScreen
    data object Settings : AppScreen
    data object Certificate : AppScreen
}

data class ActiveSimConfig(
    val mode: GameMode,
    val levelSpec: LevelSpec?,
    val vehicleSpec: VehicleSpec,
    val weather: WeatherType,
    val timeOfDay: TimeOfDay,
    val freeDriveWorld: WorldType = WorldType.OPEN_CITY
)

class AcademyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: AcademyRepository

    val levelProgress: StateFlow<List<LevelProgressEntity>>
    val recentAttempts: StateFlow<List<AttemptRecordEntity>>
    val settings: StateFlow<SettingsEntity>
    val controlLayouts: StateFlow<Map<ControlElementId, ControlPlacement>>
    val vehicleTunings: StateFlow<Map<String, VehicleTuning>>

    private val _backStack = MutableStateFlow<List<AppScreen>>(listOf(AppScreen.Home))
    val backStack: StateFlow<List<AppScreen>> = _backStack.asStateFlow()

    init {
        val db = AcademyDatabase.getInstance(application)
        repository = AcademyRepository(db.academyDao())
        levelProgress = repository.levelProgressFlow.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
        recentAttempts = repository.recentAttemptsFlow.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
        )
        settings = repository.settingsFlow.stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5000), SettingsEntity()
        )
        vehicleTunings = repository.vehicleTuningsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AcademyRepository.defaultTunings().associateBy { it.vehicleId }
        )
        controlLayouts = repository.controlLayoutsFlow.stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AcademyRepository.defaultControlPlacements().associateBy { it.id }
        )
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun navigateTo(screen: AppScreen) {
        _backStack.value = _backStack.value + screen
    }

    fun navigateBack(): Boolean {
        val current = _backStack.value
        return if (current.size > 1) {
            _backStack.value = current.dropLast(1)
            true
        } else {
            false
        }
    }

    fun navigateToHome() {
        _backStack.value = listOf(AppScreen.Home)
    }

    fun activeLanguage(): AppLanguage =
        runCatching { AppLanguage.valueOf(settings.value.languageCode) }.getOrDefault(AppLanguage.AR)

    fun selectedVehicleTuned(): VehicleSpec {
        val id = settings.value.selectedVehicleId
        val base = CurriculumCatalog.vehicles.find { it.id == id } ?: CurriculumCatalog.vehicles.first()
        return CurriculumCatalog.applyTuning(base, vehicleTunings.value[base.id])
    }

    fun startNextTrainingLevel() {
        val progress = levelProgress.value
        val targetLevelNum = progress.firstOrNull { it.unlocked && !it.completed }?.levelNumber
            ?: progress.lastOrNull { it.unlocked }?.levelNumber
            ?: 1
        startLevel(targetLevelNum)
    }

    fun startLevel(levelNumber: Int) {
        val level = CurriculumCatalog.levels.find { it.levelNumber == levelNumber }
            ?: CurriculumCatalog.levels.first()
        val vehicle = selectedVehicleTuned()
        val config = ActiveSimConfig(
            mode = level.mode,
            levelSpec = level,
            vehicleSpec = vehicle,
            weather = level.defaultWeather,
            timeOfDay = level.defaultTimeOfDay,
            freeDriveWorld = level.worldType
        )
        navigateTo(AppScreen.Simulation(config))
    }

    fun startFreeDrive(worldType: WorldType, weather: WeatherType, timeOfDay: TimeOfDay) {
        val syntheticLevel = LevelSpec(
            levelNumber = 0,
            mode = when (worldType) {
                WorldType.SCHOOL_YARD -> GameMode.TRAINING_YARD
                WorldType.OPEN_CITY -> GameMode.OPEN_CITY
                WorldType.MOTORWAY -> GameMode.HIGHWAY
                WorldType.MOUNTAIN_HARSH -> GameMode.HARSH_CONDITIONS
            },
            titleAr = "القيادة الحرة",
            titleEn = "Free Drive",
            subtitleAr = "",
            subtitleEn = "",
            worldType = worldType,
            defaultWeather = weather,
            defaultTimeOfDay = timeOfDay,
            speedLimitKmh = if (worldType == WorldType.MOTORWAY) 112f else 50f,
            steps = emptyList()
        )
        navigateTo(
            AppScreen.Simulation(
                ActiveSimConfig(
                    mode = syntheticLevel.mode,
                    levelSpec = syntheticLevel,
                    vehicleSpec = selectedVehicleTuned(),
                    weather = weather,
                    timeOfDay = timeOfDay,
                    freeDriveWorld = worldType
                )
            )
        )
    }

    fun finishSimulation(result: SimulationResult) {
        viewModelScope.launch {
            repository.recordSimulationResult(result)
        }
        val trimmedStack = _backStack.value.dropLastWhile { it is AppScreen.Simulation }
        _backStack.value = trimmedStack + AppScreen.ResultReport(result)
    }

    fun toggleLanguage() {
        val next = if (activeLanguage() == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR
        viewModelScope.launch { repository.updateLanguage(next) }
    }

    fun selectVehicle(vehicleId: String) {
        viewModelScope.launch { repository.updateSelectedVehicle(vehicleId) }
    }

    fun purchaseVehicle(vehicleId: String, priceCoins: Int) {
        viewModelScope.launch { repository.purchaseVehicle(vehicleId, priceCoins) }
    }

    fun setVehiclePaint(vehicleId: String, paintIndex: Int) {
        viewModelScope.launch { repository.setVehiclePaint(vehicleId, paintIndex) }
    }

    fun upgradeVehiclePart(vehicleId: String, part: UpgradePart, costCoins: Int) {
        viewModelScope.launch { repository.upgradeVehiclePart(vehicleId, part, costCoins) }
    }

    fun setSteeringMode(mode: SteeringMode) {
        viewModelScope.launch { repository.updateSteeringMode(mode) }
    }

    fun setGraphicsQuality(quality: GraphicsQuality) {
        viewModelScope.launch { repository.updateGraphicsQuality(quality) }
    }

    fun setSfxEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.updateSfxEnabled(enabled) }
    }

    fun setGyroSensitivity(value: Float) {
        viewModelScope.launch { repository.updateGyroSensitivity(value) }
    }

    fun setDriverName(name: String) {
        viewModelScope.launch { repository.updateDriverName(name) }
    }

    fun saveControlPlacement(placement: ControlPlacement) {
        viewModelScope.launch { repository.saveControlPlacement(placement) }
    }

    fun resetControlPlacements() {
        viewModelScope.launch { repository.resetControlPlacements() }
    }
}
