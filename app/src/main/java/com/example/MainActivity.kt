package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.domain.AppLanguage
import com.example.domain.GameMode
import com.example.domain.GraphicsQuality
import com.example.domain.SteeringMode
import com.example.ui.AcademyViewModel
import com.example.ui.AchievementsScreen
import com.example.ui.AppScreen
import com.example.ui.CertificateScreen
import com.example.ui.CurriculumScreen
import com.example.ui.FreeDriveSetupScreen
import com.example.ui.GarageScreen
import com.example.ui.HomeScreen
import com.example.ui.ResultReportScreen
import com.example.ui.SettingsScreen
import com.example.ui.SimulationScreen
import com.example.ui.theme.DrivingAcademyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DrivingAcademyTheme {
                val vm: AcademyViewModel = viewModel()
                val backStack by vm.backStack.collectAsStateWithLifecycle()
                val levelProgress by vm.levelProgress.collectAsStateWithLifecycle()
                val recentAttempts by vm.recentAttempts.collectAsStateWithLifecycle()
                val settings by vm.settings.collectAsStateWithLifecycle()
                val controlLayouts by vm.controlLayouts.collectAsStateWithLifecycle()
                val vehicleTunings by vm.vehicleTunings.collectAsStateWithLifecycle()

                val language = runCatching { AppLanguage.valueOf(settings.languageCode) }
                    .getOrDefault(AppLanguage.AR)
                val layoutDir = if (language == AppLanguage.AR) LayoutDirection.Rtl else LayoutDirection.Ltr
                val baseVehicle = com.example.domain.CurriculumCatalog.vehicles
                    .find { it.id == settings.selectedVehicleId }
                    ?: com.example.domain.CurriculumCatalog.vehicles.first()
                val selectedVehicle = com.example.domain.CurriculumCatalog.applyTuning(
                    baseVehicle,
                    vehicleTunings[baseVehicle.id]
                )
                val steeringMode = runCatching { SteeringMode.valueOf(settings.steeringMode) }
                    .getOrDefault(SteeringMode.WHEEL)
                val graphicsQuality = runCatching { GraphicsQuality.valueOf(settings.graphicsQuality) }
                    .getOrDefault(GraphicsQuality.MEDIUM)

                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    when (val screen = backStack.lastOrNull() ?: AppScreen.Home) {
                        is AppScreen.Home -> HomeScreen(
                            language = language,
                            selectedVehicle = selectedVehicle,
                            levelsProgress = levelProgress,
                            coins = settings.coins,
                            certificateEarned = settings.certificateEarned,
                            onStartTraining = { vm.startNextTrainingLevel() },
                            onOpenDrivingSchool = { vm.navigateTo(AppScreen.Curriculum(null)) },
                            onOpenFreeDrive = { vm.navigateTo(AppScreen.FreeDriveSetup) },
                            onOpenTests = { vm.navigateTo(AppScreen.Curriculum(GameMode.FINAL_TEST)) },
                            onOpenGarage = { vm.navigateTo(AppScreen.Garage) },
                            onOpenAchievements = { vm.navigateTo(AppScreen.Achievements) },
                            onOpenSettings = { vm.navigateTo(AppScreen.Settings) },
                            onOpenCertificate = { vm.navigateTo(AppScreen.Certificate) },
                            onToggleLanguage = { vm.toggleLanguage() }
                        )
                        is AppScreen.Curriculum -> CurriculumScreen(
                            language = language,
                            initialFilter = screen.filterMode,
                            levelsProgress = levelProgress,
                            onStartLevel = { lvl -> vm.startLevel(lvl) },
                            onBack = { vm.navigateBack() }
                        )
                        is AppScreen.FreeDriveSetup -> FreeDriveSetupScreen(
                            language = language,
                            onLaunchFreeDrive = { world, weather, time -> vm.startFreeDrive(world, weather, time) },
                            onBack = { vm.navigateBack() }
                        )
                        is AppScreen.Garage -> GarageScreen(
                            language = language,
                            selectedVehicleId = selectedVehicle.id,
                            coins = settings.coins,
                            tunings = vehicleTunings,
                            onSelectVehicle = { id -> vm.selectVehicle(id) },
                            onPurchaseVehicle = { id, price -> vm.purchaseVehicle(id, price) },
                            onSetPaint = { id, idx -> vm.setVehiclePaint(id, idx) },
                            onUpgradePart = { id, part, cost -> vm.upgradeVehiclePart(id, part, cost) },
                            onBack = { vm.navigateBack() }
                        )
                        is AppScreen.Simulation -> SimulationScreen(
                            config = screen.config,
                            language = language,
                            steeringMode = steeringMode,
                            graphicsQuality = graphicsQuality,
                            sfxEnabled = settings.sfxEnabled,
                            gyroSensitivity = settings.gyroscopeSensitivity,
                            controlLayouts = controlLayouts,
                            onSaveControlPlacement = { vm.saveControlPlacement(it) },
                            onResetControlPlacements = { vm.resetControlPlacements() },
                            onSimulationFinished = { result -> vm.finishSimulation(result) },
                            onExitToMenu = { vm.navigateBack() }
                        )
                        is AppScreen.ResultReport -> ResultReportScreen(
                            language = language,
                            result = screen.result,
                            onRetry = {
                                if (screen.result.levelNumber > 0) {
                                    vm.navigateToHome()
                                    vm.startLevel(screen.result.levelNumber)
                                } else {
                                    vm.navigateTo(AppScreen.FreeDriveSetup)
                                }
                            },
                            onNextLevel = { nextLvl ->
                                vm.navigateToHome()
                                vm.startLevel(nextLvl)
                            },
                            onViewCertificate = { vm.navigateTo(AppScreen.Certificate) },
                            onHome = { vm.navigateToHome() }
                        )
                        is AppScreen.Achievements -> AchievementsScreen(
                            language = language,
                            levelsProgress = levelProgress,
                            recentAttempts = recentAttempts,
                            certificateEarned = settings.certificateEarned,
                            onOpenCertificate = { vm.navigateTo(AppScreen.Certificate) },
                            onBack = { vm.navigateBack() }
                        )
                        is AppScreen.Settings -> SettingsScreen(
                            language = language,
                            settings = settings,
                            onToggleLanguage = { vm.toggleLanguage() },
                            onSetSteeringMode = { vm.setSteeringMode(it) },
                            onSetGraphicsQuality = { vm.setGraphicsQuality(it) },
                            onSetSfxEnabled = { vm.setSfxEnabled(it) },
                            onSetGyroSensitivity = { vm.setGyroSensitivity(it) },
                            onSetDriverName = { vm.setDriverName(it) },
                            onResetControlLayout = { vm.resetControlPlacements() },
                            onBack = { vm.navigateBack() }
                        )
                        is AppScreen.Certificate -> CertificateScreen(
                            language = language,
                            driverName = settings.driverName,
                            certificateDateMs = settings.certificateDateMs,
                            onBack = { vm.navigateBack() }
                        )
                    }
                }
            }
        }
    }
}
