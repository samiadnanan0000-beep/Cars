package com.example.ui

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.opengl.GLSurfaceView
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Highlight
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.CameraAngle
import com.example.domain.ControlElementId
import com.example.domain.ControlPlacement
import com.example.domain.ExaminerCheckItem
import com.example.domain.GameMode
import com.example.domain.GraphicsQuality
import com.example.domain.SimulationResult
import com.example.domain.SteeringMode
import com.example.domain.TransmissionType
import com.example.gl.DrivingGLRenderer
import com.example.gl.SimulationHudSnapshot
import com.example.simulation.SoundEffectsEngine
import com.example.ui.theme.AmberSignal
import com.example.ui.theme.CockpitBorder
import com.example.ui.theme.CockpitObsidian
import com.example.ui.theme.CockpitSlate
import com.example.ui.theme.CockpitSurfaceVariant
import com.example.ui.theme.CrimsonViolation
import com.example.ui.theme.CyanTelemetry
import com.example.ui.theme.EmeraldPass
import kotlin.math.roundToInt

@Composable
fun SimulationScreen(
    config: ActiveSimConfig,
    language: AppLanguage,
    steeringMode: SteeringMode,
    graphicsQuality: GraphicsQuality,
    sfxEnabled: Boolean,
    gyroSensitivity: Float,
    controlLayouts: Map<ControlElementId, ControlPlacement>,
    onSaveControlPlacement: (ControlPlacement) -> Unit,
    onResetControlPlacements: () -> Unit,
    onSimulationFinished: (SimulationResult) -> Unit,
    onExitToMenu: () -> Unit
) {
    val context = LocalContext.current
    val isAr = language == AppLanguage.AR

    var hud by remember { mutableStateOf(SimulationHudSnapshot()) }
    var activeCamera by remember { mutableStateOf(CameraAngle.COCKPIT) }
    var pauseDialogVisible by remember { mutableStateOf(false) }
    var customizerVisible by remember { mutableStateOf(false) }
    var partsGuideVisible by remember { mutableStateOf(false) }

    // Driver input states (updated concurrently by multi-touch + sensors)
    var throttleVal by remember { mutableFloatStateOf(0f) }
    var brakeVal by remember { mutableFloatStateOf(0f) }
    var clutchVal by remember { mutableFloatStateOf(0f) }
    var steerTouchVal by remember { mutableFloatStateOf(0f) }
    var steerGyroVal by remember { mutableFloatStateOf(0f) }

    val soundEngine = remember { SoundEffectsEngine().apply { enabled = sfxEnabled } }
    LaunchedEffect(sfxEnabled) { soundEngine.enabled = sfxEnabled }

    val renderer = remember(config) {
        DrivingGLRenderer(
            mode = config.mode,
            levelSpec = config.levelSpec,
            vehicleSpec = config.vehicleSpec,
            weather = config.weather,
            timeOfDay = config.timeOfDay,
            quality = graphicsQuality,
            soundEngine = soundEngine,
            onHudUpdate = { snapshot -> hud = snapshot },
            onSimulationCompleted = { result -> onSimulationFinished(result) }
        )
    }

    LaunchedEffect(graphicsQuality) { renderer.setQuality(graphicsQuality) }
    LaunchedEffect(pauseDialogVisible, customizerVisible, partsGuideVisible) {
        renderer.paused = pauseDialogVisible || customizerVisible || partsGuideVisible
    }

    // Gyroscope listener when SteeringMode.GYROSCOPE
    DisposableEffect(steeringMode, gyroSensitivity) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accel = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (steeringMode == SteeringMode.GYROSCOPE) {
                    // In landscape, Y-axis tilt controls left/right steering
                    val tiltY = (event.values[1] / 6.5f) * gyroSensitivity
                    steerGyroVal = tiltY.coerceIn(-1f, 1f)
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        if (steeringMode == SteeringMode.GYROSCOPE && accel != null) {
            sensorManager.registerListener(listener, accel, SensorManager.SENSOR_DELAY_GAME)
        } else {
            steerGyroVal = 0f
        }
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    DisposableEffect(Unit) {
        soundEngine.start()
        onDispose {
            soundEngine.stop()
        }
    }

    // Forward latest driver inputs to 60Hz physics loop
    val combinedSteer = if (steeringMode == SteeringMode.GYROSCOPE) steerGyroVal else steerTouchVal
    LaunchedEffect(throttleVal, brakeVal, clutchVal, combinedSteer) {
        renderer.updateDriverInput(throttleVal, brakeVal, clutchVal, combinedSteer)
    }

    BackHandler {
        pauseDialogVisible = !pauseDialogVisible
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = constraints.maxWidth.toFloat()
        val screenH = constraints.maxHeight.toFloat()

        // Full-Screen 3D OpenGL ES 3.0 Viewport
        AndroidView(
            factory = { ctx ->
                GLSurfaceView(ctx).apply {
                    setEGLContextClientVersion(3)
                    setRenderer(renderer)
                    renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Overlay HUD inside safe window insets
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            // TOP BAR: Pause/Customize + Instructor Coaching Banner + Score/SpeedLimit/Radar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                // Top-Start: Pause + Camera + Customizer + Mini Radar
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Top) {
                    IconButton(
                        onClick = { pauseDialogVisible = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CockpitObsidian.copy(alpha = 0.78f))
                            .testTag("sim_pause_btn")
                    ) {
                        Icon(Icons.Filled.Pause, contentDescription = "Pause", tint = Color.White)
                    }

                    val camPlace = controlLayouts[ControlElementId.CAMERA_BTN]
                    IconButton(
                        onClick = { activeCamera = renderer.cycleCamera() },
                        modifier = Modifier
                            .applyControlPlacement(camPlace, screenW, screenH)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CockpitObsidian.copy(alpha = 0.78f))
                            .testTag("sim_camera_btn")
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = "Camera", tint = CyanTelemetry)
                    }

                    IconButton(
                        onClick = { customizerVisible = true },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(CockpitObsidian.copy(alpha = 0.78f))
                            .testTag("sim_customize_btn")
                    ) {
                        Icon(Icons.Filled.Tune, contentDescription = "Customize HUD", tint = AmberSignal)
                    }

                    if (config.mode == GameMode.DRIVING_SCHOOL) {
                        IconButton(
                            onClick = { partsGuideVisible = true },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(CockpitObsidian.copy(alpha = 0.78f))
                                .testTag("sim_parts_guide_btn")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "Car Parts Guide", tint = EmeraldPass)
                        }
                    }

                    MiniNavigationRadar(
                        playerX = hud.playerX,
                        playerZ = hud.playerZ,
                        playerHeadingRad = hud.playerHeadingRad,
                        targetX = hud.targetX,
                        targetZ = hud.targetZ
                    )
                }

                // Top-Center: Virtual Instructor Text Coaching + Camera Label + Violation Toast
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        color = CockpitObsidian.copy(alpha = 0.84f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.55f))
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = AppStrings.cameraName(activeCamera, language),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanTelemetry
                                )
                                if (hud.totalSteps > 0) {
                                    Text(
                                        text = "${minOf(hud.activeStepIndex + 1, hud.totalSteps)}/${hud.totalSteps}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberSignal
                                    )
                                }
                            }
                            Text(
                                text = if (isAr) hud.instructorAr else hud.instructorEn,
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    // Engine Stall Banner
                    AnimatedVisibility(visible = hud.stallWarning) {
                        Surface(
                            color = AmberSignal.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = if (isAr) "انطفأ المحرك! اضغط الكلتش أو حرر القير وأعد تشغيل المحرك مع وقود خفيف."
                                else "Engine Stalled! Press Clutch or Neutral, restart engine & feed gentle gas.",
                                style = MaterialTheme.typography.labelSmall,
                                color = CockpitObsidian,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Speed Bump Bounce Warning Banner
                    AnimatedVisibility(visible = hud.speedBumpWarning) {
                        Surface(
                            color = AmberSignal.copy(alpha = 0.94f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CrimsonViolation)
                        ) {
                            Text(
                                text = if (isAr) "مطب صناعي! خفف السرعة لأقل من 25 كم/س لتفادي ارتداد التعليق."
                                else "Speed Bump! Slow below 25 km/h to protect suspension.",
                                style = MaterialTheme.typography.labelSmall,
                                color = CockpitObsidian,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }

                    // Educational Violation Alert Banner
                    AnimatedVisibility(visible = hud.latestViolation != null) {
                        hud.latestViolation?.let { v ->
                            Surface(
                                color = CrimsonViolation.copy(alpha = 0.92f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Filled.Warning, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Column {
                                        Text(
                                            text = "${AppStrings.violationTitle(v.type, language)} (-${v.type.penaltyPoints})",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = Color.White
                                        )
                                        Text(
                                            text = if (isAr) v.detailAr else v.detailEn,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.95f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Top-End: Speed Limit Sign + Digital Speedometer / RPM / Score + Final Exam Checklist
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        // UK Circular Speed Limit Sign
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .border(4.dp, CrimsonViolation, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${hud.activeSpeedLimitKmh.toInt()}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.Black,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            color = CockpitObsidian.copy(alpha = 0.84f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CockpitBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = "${hud.speedKmh.toInt()} km/h",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (hud.speedKmh > hud.activeSpeedLimitKmh + 5f) CrimsonViolation else CyanTelemetry
                                )
                                Text(
                                    text = "RPM ${hud.rpm.toInt()} • ${hud.score}pt",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (hud.score >= 70) EmeraldPass else AmberSignal
                                )
                            }
                        }
                    }

                    if (config.mode == GameMode.FINAL_TEST && hud.examinerChecklist.isNotEmpty()) {
                        ExaminerChecklistCard(
                            language = language,
                            items = hud.examinerChecklist
                        )
                    }
                }
            }

            // BOTTOM CONTROLS LAYER
            // Left Bottom: Steering (Wheel / Arrows / Gyro indicator) + Indicators + Lights/Wipers
            Column(
                modifier = Modifier.align(Alignment.BottomStart),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val indPlace = controlLayouts[ControlElementId.INDICATORS]
                    Row(
                        modifier = Modifier.applyControlPlacement(indPlace, screenW, screenH),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        SmallToggleChip(
                            label = "◄",
                            active = hud.leftIndicator,
                            activeColor = AmberSignal,
                            testTag = "sim_left_indicator_btn"
                        ) { renderer.toggleLeftIndicator() }
                        SmallToggleChip(
                            label = "►",
                            active = hud.rightIndicator,
                            activeColor = AmberSignal,
                            testTag = "sim_right_indicator_btn"
                        ) { renderer.toggleRightIndicator() }
                    }

                    val lwPlace = controlLayouts[ControlElementId.LIGHTS_WIPERS]
                    Row(
                        modifier = Modifier.applyControlPlacement(lwPlace, screenW, screenH),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        IconButton(
                            onClick = { renderer.toggleHeadlights() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (hud.headlightsOn) CyanTelemetry else CockpitSlate.copy(alpha = 0.8f))
                                .testTag("sim_headlights_btn")
                        ) {
                            Icon(
                                Icons.Filled.Highlight,
                                contentDescription = "Headlights",
                                tint = if (hud.headlightsOn) CockpitObsidian else Color.White
                            )
                        }
                        IconButton(
                            onClick = { renderer.toggleWipers() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (hud.wipersOn) CyanTelemetry else CockpitSlate.copy(alpha = 0.8f))
                                .testTag("sim_wipers_btn")
                        ) {
                            Icon(
                                Icons.Filled.CleaningServices,
                                contentDescription = "Wipers",
                                tint = if (hud.wipersOn) CockpitObsidian else Color.White
                            )
                        }
                    }
                }

                val steerPlace = controlLayouts[ControlElementId.STEERING]
                Box(modifier = Modifier.applyControlPlacement(steerPlace, screenW, screenH)) {
                    when (steeringMode) {
                        SteeringMode.WHEEL -> {
                            VirtualSteeringWheel(
                                steeringValue = steerTouchVal,
                                onSteeringChange = { steerTouchVal = it }
                            )
                        }
                        SteeringMode.ARROWS -> {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                HoldPedalButton("◄", CyanTelemetry, 74.dp, 68.dp, "steer_left_arrow") {
                                    steerTouchVal = if (it) -1f else 0f
                                }
                                HoldPedalButton("►", CyanTelemetry, 74.dp, 68.dp, "steer_right_arrow") {
                                    steerTouchVal = if (it) 1f else 0f
                                }
                            }
                        }
                        SteeringMode.GYROSCOPE -> {
                            Surface(
                                color = CockpitSlate.copy(alpha = 0.82f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, CyanTelemetry)
                            ) {
                                Text(
                                    text = if (isAr) "تحكم الجيروسكوب مفعّل" else "Gyroscope Steering Active",
                                    modifier = Modifier.padding(14.dp),
                                    color = CyanTelemetry,
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }

            // Right Bottom: Ignition + Handbrake + Gear Selector + Pedals (Clutch if Manual, Brake, Throttle)
            Column(
                modifier = Modifier.align(Alignment.BottomEnd),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    val ignPlace = controlLayouts[ControlElementId.IGNITION]
                    IconButton(
                        onClick = { renderer.toggleIgnition() },
                        modifier = Modifier
                            .applyControlPlacement(ignPlace, screenW, screenH)
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (hud.engineOn) EmeraldPass else CrimsonViolation.copy(alpha = 0.85f))
                            .testTag("sim_ignition_btn")
                    ) {
                        Icon(Icons.Filled.PowerSettingsNew, contentDescription = "Engine Start/Stop", tint = Color.White)
                    }

                    val hbPlace = controlLayouts[ControlElementId.HANDBRAKE]
                    SmallToggleChip(
                        label = if (isAr) "فرامل يد" else "PARK (P)",
                        active = hud.handbrakeOn,
                        activeColor = CrimsonViolation,
                        testTag = "sim_handbrake_btn",
                        modifier = Modifier.applyControlPlacement(hbPlace, screenW, screenH)
                    ) { renderer.toggleHandbrake() }

                    val gearPlace = controlLayouts[ControlElementId.GEAR_PANEL]
                    GearShifterBar(
                        transmission = config.vehicleSpec.transmission,
                        activeGear = hud.gear,
                        modifier = Modifier.applyControlPlacement(gearPlace, screenW, screenH),
                        onShift = { renderer.shiftGear(it) }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    if (config.vehicleSpec.transmission == TransmissionType.MANUAL) {
                        val clutchPlace = controlLayouts[ControlElementId.CLUTCH]
                        HoldPedalButton(
                            label = if (isAr) "كلتش" else "CLUTCH",
                            accent = AmberSignal,
                            width = 64.dp,
                            height = 92.dp,
                            testTag = "sim_clutch_pedal",
                            modifier = Modifier.applyControlPlacement(clutchPlace, screenW, screenH),
                            onPressChanged = { clutchVal = if (it) 1f else 0f }
                        )
                    }

                    val brakePlace = controlLayouts[ControlElementId.BRAKE]
                    HoldPedalButton(
                        label = if (isAr) "فرامل" else "BRAKE",
                        accent = CrimsonViolation,
                        width = 74.dp,
                        height = 102.dp,
                        testTag = "sim_brake_pedal",
                        modifier = Modifier.applyControlPlacement(brakePlace, screenW, screenH),
                        onPressChanged = { brakeVal = if (it) 1f else 0f }
                    )

                    val gasPlace = controlLayouts[ControlElementId.THROTTLE]
                    HoldPedalButton(
                        label = if (isAr) "وقود" else "GAS",
                        accent = EmeraldPass,
                        width = 74.dp,
                        height = 122.dp,
                        testTag = "sim_throttle_pedal",
                        modifier = Modifier.applyControlPlacement(gasPlace, screenW, screenH),
                        onPressChanged = { throttleVal = if (it) 1f else 0f }
                    )
                }
            }
        }
    }

    if (pauseDialogVisible) {
        Dialog(onDismissRequest = { pauseDialogVisible = false }) {
            Card(
                colors = CardDefaults.cardColors(containerColor = CockpitSlate),
                border = BorderStroke(1.dp, CockpitBorder)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(if (isAr) "إيقاف المحاكاة مؤقتاً" else "Simulation Paused", style = MaterialTheme.typography.headlineMedium)
                    Button(
                        onClick = { pauseDialogVisible = false },
                        colors = ButtonDefaults.buttonColors(containerColor = CyanTelemetry, contentColor = CockpitObsidian),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isAr) "استئناف القيادة" else "Resume Driving", fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = {
                            pauseDialogVisible = false
                            val res = renderer.finishAndCollectResult()
                            onSimulationFinished(res)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isAr) "إنهاء وعرض التقييم" else "Finish & View Evaluation")
                    }
                    OutlinedButton(
                        onClick = {
                            pauseDialogVisible = false
                            onExitToMenu()
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(if (isAr) "العودة للقائمة" else "Exit to Menu", color = CrimsonViolation)
                    }
                }
            }
        }
    }

    if (customizerVisible) {
        ControlCustomizerDialog(
            language = language,
            layouts = controlLayouts,
            onSavePlacement = onSaveControlPlacement,
            onResetAll = onResetControlPlacements,
            onDismiss = { customizerVisible = false }
        )
    }

    if (partsGuideVisible) {
        CarPartsGuideDialog(
            language = language,
            isManual = config.vehicleSpec.transmission == TransmissionType.MANUAL,
            onDismiss = { partsGuideVisible = false }
        )
    }
}

@Composable
private fun ExaminerChecklistCard(
    language: AppLanguage,
    items: List<ExaminerCheckItem>
) {
    val isAr = language == AppLanguage.AR
    Surface(
        color = CockpitObsidian.copy(alpha = 0.86f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, AmberSignal.copy(alpha = 0.65f)),
        modifier = Modifier
            .width(220.dp)
            .testTag("examiner_checklist_card")
    ) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = if (isAr) "قائمة الفاحص العملي" else "Examiner Checklist",
                style = MaterialTheme.typography.labelLarge,
                color = AmberSignal
            )
            items.forEach { item ->
                val tint = when {
                    item.failed -> CrimsonViolation
                    item.passed -> EmeraldPass
                    else -> Color.White.copy(alpha = 0.55f)
                }
                val icon = when {
                    item.failed -> Icons.Filled.Close
                    item.passed -> Icons.Filled.CheckCircle
                    else -> Icons.Filled.RadioButtonUnchecked
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (isAr) item.labelAr else item.labelEn,
                        style = MaterialTheme.typography.labelSmall,
                        color = tint
                    )
                }
            }
        }
    }
}

@Composable
private fun CarPartsGuideDialog(
    language: AppLanguage,
    isManual: Boolean,
    onDismiss: () -> Unit
) {
    val isAr = language == AppLanguage.AR
    val parts = buildList {
        add((if (isAr) "زر التشغيل (Ignition)" else "Ignition Button") to
            (if (isAr) "يشغّل المحرك قبل التعشيق. تأكد أن القير على الوضع الحيادي N." else "Starts the engine before shifting. Keep gear in Neutral (N)."))
        add((if (isAr) "عجلة القيادة (Steering)" else "Steering Wheel") to
            (if (isAr) "توجيه المركبة يميناً ويساراً بسلاسة مع مراعاة مسار اليسار البريطاني." else "Steers smoothly left or right while maintaining UK left-lane position."))
        add((if (isAr) "دواسة الوقود (Gas)" else "Accelerator Pedal") to
            (if (isAr) "تزيد عزم المحرك والسرعة تدريجياً دون اندفاع مفاجئ." else "Controls engine torque and speed smoothly without sudden jerks."))
        add((if (isAr) "دواسة الفرامل (Brake)" else "Brake Pedal") to
            (if (isAr) "تبطئ السيارة وتوقفها بالكامل عند الخطوط والمطبات والإشارات." else "Decelerates and brings the car to a full stop at lines, bumps, and lights."))
        if (isManual) {
            add((if (isAr) "دواسة القابض / الكلتش (Clutch)" else "Clutch Pedal") to
                (if (isAr) "تفصل المحرك عن القير عند التبديل أو التوقف لتجنب انطفاء المحرك." else "Disengages engine during shifts or stops to prevent engine stalling."))
        }
        add((if (isAr) "ناقل الحركة وفرامل اليد" else "Gearbox & Handbrake") to
            (if (isAr) "الوضع R للرجوع للخلف، N للحياد، D/1..5 للانطلاق. فُكّ فرامل اليد قبل التحرك." else "R for reverse, N for neutral, D/1..5 to drive. Release handbrake before moving."))
        add((if (isAr) "المرايا الثلاثية المستقلة" else "Independent Triple Mirrors") to
            (if (isAr) "مرآة الوسط والجانبين تعرض زوايا خلفية مستقلة لكشف النقطة العمياء قبل تغيير المسار." else "Center, left, and right wing mirrors show independent rear/blind-spot angles."))
        add((if (isAr) "الإشارات والأنوار والمسّاحات" else "Indicators, Lights & Wipers") to
            (if (isAr) "فعّل الغماز قبل الالتفاف بـ 3 ثوانٍ، والأنوار والمسّاحات في المطر والضباب والليل." else "Signal 3s before turns; use headlights and wipers in rain, fog, and night."))
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            colors = CardDefaults.cardColors(containerColor = CockpitSlate),
            border = BorderStroke(1.dp, CyanTelemetry.copy(alpha = 0.6f))
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Filled.DirectionsCar, contentDescription = null, tint = CyanTelemetry)
                    Text(
                        text = if (isAr) "دليل أجزاء السيارة التفاعلي" else "Interactive Car Parts Guide",
                        style = MaterialTheme.typography.titleLarge,
                        color = CyanTelemetry
                    )
                }
                parts.forEach { (title, desc) ->
                    Surface(
                        color = CockpitSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CockpitBorder)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(title, style = MaterialTheme.typography.titleSmall, color = AmberSignal, fontWeight = FontWeight.Bold)
                            Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = CyanTelemetry, contentColor = CockpitObsidian),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("parts_guide_close_btn")
                ) {
                    Text(if (isAr) "فهمت — العودة للتدريب" else "Got It — Resume Training", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun SmallToggleChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = if (active) activeColor else CockpitSlate.copy(alpha = 0.85f),
            contentColor = if (active) CockpitObsidian else Color.White
        ),
        border = BorderStroke(1.dp, if (active) activeColor else CockpitBorder),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
    ) {
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun GearShifterBar(
    transmission: TransmissionType,
    activeGear: Int,
    modifier: Modifier = Modifier,
    onShift: (Int) -> Unit
) {
    val options = if (transmission == TransmissionType.AUTOMATIC) {
        listOf(2 to "P", -1 to "R", 0 to "N", 1 to "D")
    } else {
        listOf(-1 to "R", 0 to "N", 1 to "1", 2 to "2", 3 to "3", 4 to "4", 5 to "5")
    }
    Surface(
        color = CockpitObsidian.copy(alpha = 0.85f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CockpitBorder),
        modifier = modifier
    ) {
        Row(modifier = Modifier.padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            options.forEach { (gearVal, label) ->
                val selected = activeGear == gearVal
                Surface(
                    onClick = { onShift(gearVal) },
                    color = if (selected) CyanTelemetry else CockpitSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .size(width = 36.dp, height = 42.dp)
                        .testTag("gear_btn_$label")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) CockpitObsidian else Color.White
                        )
                    }
                }
            }
        }
    }
}

private fun Modifier.applyControlPlacement(
    placement: ControlPlacement?,
    screenW: Float,
    screenH: Float
): Modifier {
    if (placement == null) return this
    return this
        .offset {
            IntOffset(
                x = (placement.offsetXFraction * screenW).roundToInt(),
                y = (placement.offsetYFraction * screenH).roundToInt()
            )
        }
        .graphicsLayer {
            scaleX = placement.scale
            scaleY = placement.scale
        }
        .alpha(placement.alpha)
}
