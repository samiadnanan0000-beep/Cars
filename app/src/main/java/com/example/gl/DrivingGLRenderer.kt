package com.example.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.domain.CameraAngle
import com.example.domain.ExaminerCheckItem
import com.example.domain.GameMode
import com.example.domain.GraphicsQuality
import com.example.domain.LevelSpec
import com.example.domain.SimulationResult
import com.example.domain.TimeOfDay
import com.example.domain.TransmissionType
import com.example.domain.VehicleSpec
import com.example.domain.ViolationEvent
import com.example.domain.WeatherType
import com.example.simulation.DriverInputState
import com.example.simulation.SoundEffectsEngine
import com.example.simulation.TrafficAndRulesEngine
import com.example.simulation.VehiclePhysicsEngine
import com.example.simulation.VehiclePhysicsState
import com.example.simulation.WorldBuilder
import com.example.simulation.WorldData
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin

data class SimulationHudSnapshot(
    val speedKmh: Float = 0f,
    val rpm: Float = 0f,
    val gear: Int = 0,
    val engineOn: Boolean = false,
    val engineStalled: Boolean = false,
    val handbrakeOn: Boolean = true,
    val leftIndicator: Boolean = false,
    val rightIndicator: Boolean = false,
    val headlightsOn: Boolean = false,
    val wipersOn: Boolean = false,
    val isSkidding: Boolean = false,
    val score: Int = 100,
    val activeSpeedLimitKmh: Float = 50f,
    val activeStepIndex: Int = 0,
    val totalSteps: Int = 0,
    val instructorAr: String = "",
    val instructorEn: String = "",
    val latestViolation: ViolationEvent? = null,
    val stallWarning: Boolean = false,
    val speedBumpWarning: Boolean = false,
    val examinerChecklist: List<ExaminerCheckItem> = emptyList(),
    val playerX: Float = 0f,
    val playerZ: Float = 0f,
    val playerHeadingRad: Float = 0f,
    val targetX: Float = 0f,
    val targetZ: Float = 0f,
    val elapsedSec: Int = 0,
    val completed: Boolean = false
)

class DrivingGLRenderer(
    private val mode: GameMode,
    private val levelSpec: LevelSpec?,
    private val vehicleSpec: VehicleSpec,
    private val weather: WeatherType,
    private val timeOfDay: TimeOfDay,
    private var quality: GraphicsQuality,
    private val soundEngine: SoundEffectsEngine,
    private val onHudUpdate: (SimulationHudSnapshot) -> Unit,
    private val onSimulationCompleted: (SimulationResult) -> Unit
) : GLSurfaceView.Renderer {

    private lateinit var shaders: ShaderPrograms
    private lateinit var draw: GlDrawHelper
    private val worldDrawer = WorldSceneDrawer()
    private val carDrawer = CarAndCockpitDrawer()

    private lateinit var world: WorldData
    private lateinit var physics: VehiclePhysicsEngine
    private lateinit var rulesEngine: TrafficAndRulesEngine

    @Volatile
    private var vehicleState = VehiclePhysicsState()

    @Volatile
    private var inputState = DriverInputState()

    @Volatile
    var cameraAngle: CameraAngle = CameraAngle.COCKPIT

    @Volatile
    var paused: Boolean = false

    private var surfaceWidth = 1280
    private var surfaceHeight = 720
    private var lastFrameNs = 0L
    private var hudEmitAccum = 0f
    private var elapsedTimeSec = 0f
    private var stallBannerTimer = 0f
    private var speedBumpBannerTimer = 0f
    private var finishedEmitted = false
    private var lastViolationTimestamp = 0L

    // Triple Independent Mirror FBOs (Center, Left Wing -24deg, Right Wing +24deg)
    private data class MirrorTarget(var fbo: Int = 0, var tex: Int = 0, var rb: Int = 0)
    private val centerMirror = MirrorTarget()
    private val leftMirror = MirrorTarget()
    private val rightMirror = MirrorTarget()
    private var mirrorSizeW = 240
    private var mirrorSizeH = 120

    private val viewMatrix = FloatArray(16)
    private val projMatrix = FloatArray(16)
    private val mirrorViewMatrix = FloatArray(16)
    private val mirrorProjMatrix = FloatArray(16)

    init {
        resetSession()
    }

    fun resetSession() {
        val worldType = levelSpec?.worldType ?: com.example.domain.WorldType.OPEN_CITY
        world = WorldBuilder.build(worldType)
        physics = VehiclePhysicsEngine(vehicleSpec)
        rulesEngine = TrafficAndRulesEngine(world, levelSpec, mode, vehicleSpec, weather)
        val initialGear = if (vehicleSpec.transmission == TransmissionType.AUTOMATIC) 2 else 0
        vehicleState = VehiclePhysicsState(
            x = world.spawnX,
            y = world.terrainHeight(world.spawnX, world.spawnZ),
            z = world.spawnZ,
            headingRad = world.spawnHeadingRad,
            gear = initialGear,
            engineOn = false,
            handbrakeOn = true
        )
        elapsedTimeSec = 0f
        finishedEmitted = false
        lastViolationTimestamp = 0L
    }

    fun setQuality(newQuality: GraphicsQuality) {
        quality = newQuality
    }

    fun updateDriverInput(throttle: Float, brake: Float, clutch: Float, steering: Float) {
        inputState = DriverInputState(throttle, brake, clutch, steering)
    }

    fun toggleIgnition() {
        val s = vehicleState
        vehicleState = if (s.engineOn) {
            s.copy(engineOn = false, rpm = 0f, engineStalled = false)
        } else {
            s.copy(engineOn = true, rpm = 850f, engineStalled = false)
        }
    }

    fun shiftGear(newGear: Int) {
        vehicleState = vehicleState.copy(gear = newGear)
    }

    fun toggleHandbrake() {
        vehicleState = vehicleState.copy(handbrakeOn = !vehicleState.handbrakeOn)
    }

    fun toggleLeftIndicator() {
        val next = !vehicleState.leftIndicator
        vehicleState = vehicleState.copy(leftIndicator = next, rightIndicator = false)
    }

    fun toggleRightIndicator() {
        val next = !vehicleState.rightIndicator
        vehicleState = vehicleState.copy(rightIndicator = next, leftIndicator = false)
    }

    fun toggleHeadlights() {
        vehicleState = vehicleState.copy(headlightsOn = !vehicleState.headlightsOn)
    }

    fun toggleWipers() {
        vehicleState = vehicleState.copy(wipersOn = !vehicleState.wipersOn)
    }

    fun cycleCamera(): CameraAngle {
        val all = CameraAngle.entries
        val next = all[(cameraAngle.ordinal + 1) % all.size]
        cameraAngle = next
        return next
    }

    fun finishAndCollectResult(): SimulationResult {
        finishedEmitted = true
        return rulesEngine.buildFinalResult(
            durationSec = elapsedTimeSec.toInt(),
            distanceM = vehicleState.distanceTraveledM,
            completedObjectives = false
        )
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        shaders = ShaderPrograms()
        draw = GlDrawHelper(shaders)
        setupMirrorFbo(centerMirror)
        setupMirrorFbo(leftMirror)
        setupMirrorFbo(rightMirror)
        lastFrameNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
        val aspect = surfaceWidth.toFloat() / surfaceHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, 58f, aspect, 0.12f, 420f)
        Matrix.perspectiveM(mirrorProjMatrix, 0, 52f, 2.0f, 0.2f, 160f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastFrameNs = now

        var latestOut = rulesEngine.update(vehicleState, 0f)
        if (!paused && !finishedEmitted) {
            elapsedTimeSec += dt
            if (stallBannerTimer > 0f) stallBannerTimer -= dt
            if (speedBumpBannerTimer > 0f) speedBumpBannerTimer -= dt

            val onBump = world.isOnSpeedBump(vehicleState.x, vehicleState.z)
            val stepped = physics.step(
                state = vehicleState,
                input = inputState,
                dt = dt,
                weather = weather,
                terrainHeightFn = { x, z -> world.terrainHeight(x, z) },
                terrainSlopeForwardFn = { x, z, h -> world.terrainSlopeForward(x, z, h) },
                isSlipperyPatch = world.isInSlipperyZone(vehicleState.x, vehicleState.z),
                isOnSpeedBump = onBump,
                onEngineStall = {
                    stallBannerTimer = 3.2f
                    soundEngine.playAlertChime()
                },
                onFastSpeedBumpHit = {
                    speedBumpBannerTimer = 2.8f
                    soundEngine.playAlertChime()
                }
            )
            latestOut = rulesEngine.update(stepped, dt)
            vehicleState = latestOut.updatedVehicle

            val currentVTime = latestOut.latestViolation?.timestampMs ?: 0L
            if (currentVTime != 0L && lastViolationTimestamp != currentVTime) {
                lastViolationTimestamp = currentVTime
                soundEngine.playAlertChime()
            }

            soundEngine.updateTelemetry(
                engineOn = vehicleState.engineOn,
                rpm = vehicleState.rpm,
                indicatorBlinkOn = vehicleState.indicatorBlinkOn,
                anyIndicator = vehicleState.leftIndicator || vehicleState.rightIndicator
            )

            if (latestOut.levelCompleted && !finishedEmitted) {
                finishedEmitted = true
                val result = rulesEngine.buildFinalResult(
                    durationSec = elapsedTimeSec.toInt(),
                    distanceM = vehicleState.distanceTraveledM,
                    completedObjectives = true
                )
                onSimulationCompleted(result)
            }
        }

        val nightFactor = when (timeOfDay) {
            TimeOfDay.DAY -> 0.0f
            TimeOfDay.NIGHT -> 1.0f
            TimeOfDay.DYNAMIC -> ((sin(elapsedTimeSec * 0.04f - 1.2f) + 1f) * 0.5f)
        }
        val isNight = nightFactor > 0.55f

        val (skyR, skyG, skyB) = when (weather) {
            WeatherType.FOG -> Triple(0.56f * (1f - nightFactor * 0.72f), 0.60f * (1f - nightFactor * 0.72f), 0.64f * (1f - nightFactor * 0.68f))
            WeatherType.RAIN -> Triple(0.24f * (1f - nightFactor * 0.75f), 0.28f * (1f - nightFactor * 0.75f), 0.35f * (1f - nightFactor * 0.70f))
            WeatherType.CLEAR -> Triple(
                0.38f * (1f - nightFactor) + 0.03f * nightFactor,
                0.62f * (1f - nightFactor) + 0.05f * nightFactor,
                0.86f * (1f - nightFactor) + 0.11f * nightFactor
            )
        }

        val fogDensity = when (weather) {
            WeatherType.FOG -> 0.026f
            WeatherType.RAIN -> 0.008f
            WeatherType.CLEAR -> if (isNight) 0.006f else 0.0032f
        }

        GLES30.glUseProgram(shaders.sceneProgram)
        GLES30.glUniform3f(shaders.uLightDir, 0.45f, 0.85f, 0.30f)
        GLES30.glUniform3f(
            shaders.uLightColor,
            0.95f * (1f - nightFactor * 0.78f),
            0.92f * (1f - nightFactor * 0.74f),
            0.85f * (1f - nightFactor * 0.58f)
        )
        GLES30.glUniform3f(
            shaders.uAmbientColor,
            0.42f * (1f - nightFactor * 0.68f),
            0.45f * (1f - nightFactor * 0.66f),
            0.50f * (1f - nightFactor * 0.58f)
        )
        GLES30.glUniform3f(shaders.uFogColor, skyR, skyG, skyB)
        GLES30.glUniform1f(shaders.uFogDensity, fogDensity)
        GLES30.glUniform1f(shaders.uWetRoad, if (weather == WeatherType.RAIN) 1.0f else 0.0f)

        val fwdX = sin(vehicleState.headingRad)
        val fwdZ = -cos(vehicleState.headingRad)
        val rightX = cos(vehicleState.headingRad)
        val rightZ = sin(vehicleState.headingRad)
        GLES30.glUniform3f(shaders.uHeadlightPos, vehicleState.x + fwdX * 1.8f, vehicleState.y + 0.8f, vehicleState.z + fwdZ * 1.8f)
        GLES30.glUniform3f(shaders.uHeadlightDir, fwdX, -0.14f, fwdZ)
        GLES30.glUniform1f(shaders.uHeadlightOn, if (vehicleState.headlightsOn) 1.0f else 0.0f)

        val activeStep = levelSpec?.steps?.getOrNull(latestOut.activeStepIndex)

        // 1. Triple Independent Rear-View Mirror FBO passes (Center, Left Wing, Right Wing)
        if (cameraAngle == CameraAngle.COCKPIT && quality != GraphicsQuality.LOW && centerMirror.fbo != 0) {
            // Center rear mirror (straight back)
            renderMirrorPass(
                target = centerMirror,
                camX = vehicleState.x - fwdX * 1.2f,
                camY = vehicleState.y + 1.38f + vehicleState.bumpOffsetY,
                camZ = vehicleState.z - fwdZ * 1.2f,
                lookAngleOffsetRad = 0f,
                activeStep = activeStep,
                isNight = isNight,
                skyR = skyR, skyG = skyG, skyB = skyB
            )
            // Left blind-spot wing mirror (-26 degrees outward)
            renderMirrorPass(
                target = leftMirror,
                camX = vehicleState.x - rightX * (vehicleSpec.widthM * 0.52f) - fwdX * 0.5f,
                camY = vehicleState.y + 0.98f + vehicleState.bumpOffsetY,
                camZ = vehicleState.z - rightZ * (vehicleSpec.widthM * 0.52f) - fwdZ * 0.5f,
                lookAngleOffsetRad = -0.44f,
                activeStep = activeStep,
                isNight = isNight,
                skyR = skyR, skyG = skyG, skyB = skyB
            )
            // Right blind-spot wing mirror (+26 degrees outward)
            renderMirrorPass(
                target = rightMirror,
                camX = vehicleState.x + rightX * (vehicleSpec.widthM * 0.52f) - fwdX * 0.5f,
                camY = vehicleState.y + 0.98f + vehicleState.bumpOffsetY,
                camZ = vehicleState.z + rightZ * (vehicleSpec.widthM * 0.52f) - fwdZ * 0.5f,
                lookAngleOffsetRad = 0.44f,
                activeStep = activeStep,
                isNight = isNight,
                skyR = skyR, skyG = skyG, skyB = skyB
            )
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        }

        // 2. Main Camera Pass
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
        GLES30.glClearColor(skyR, skyG, skyB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val (camX, camY, camZ) = setupMainCamera(fwdX, fwdZ, rightX, rightZ)
        GLES30.glUniform3f(shaders.uCameraPos, camX, camY, camZ)
        draw.setViewProjection(viewMatrix, projMatrix)

        worldDrawer.drawWorld(draw, world, activeStep, isNight, weather, quality, camX, camZ, vehicleState.x, vehicleState.z, dt)
        carDrawer.drawPlayerVehicle(
            draw = draw,
            spec = vehicleSpec,
            state = vehicleState,
            input = inputState,
            cameraAngle = cameraAngle,
            centerMirrorTexId = centerMirror.tex,
            leftMirrorTexId = leftMirror.tex,
            rightMirrorTexId = rightMirror.tex,
            quality = quality
        )

        hudEmitAccum += dt
        if (hudEmitAccum >= 0.05f) {
            hudEmitAccum = 0f
            onHudUpdate(
                SimulationHudSnapshot(
                    speedKmh = vehicleState.speedKmh,
                    rpm = vehicleState.rpm,
                    gear = vehicleState.gear,
                    engineOn = vehicleState.engineOn,
                    engineStalled = vehicleState.engineStalled,
                    handbrakeOn = vehicleState.handbrakeOn,
                    leftIndicator = vehicleState.leftIndicator,
                    rightIndicator = vehicleState.rightIndicator,
                    headlightsOn = vehicleState.headlightsOn,
                    wipersOn = vehicleState.wipersOn,
                    isSkidding = vehicleState.isSkidding,
                    score = latestOut.currentScore,
                    activeSpeedLimitKmh = latestOut.activeSpeedLimitKmh,
                    activeStepIndex = latestOut.activeStepIndex,
                    totalSteps = latestOut.totalSteps,
                    instructorAr = latestOut.instructorMessageAr,
                    instructorEn = latestOut.instructorMessageEn,
                    latestViolation = latestOut.latestViolation,
                    stallWarning = stallBannerTimer > 0f,
                    speedBumpWarning = speedBumpBannerTimer > 0f,
                    examinerChecklist = latestOut.examinerChecklist,
                    playerX = vehicleState.x,
                    playerZ = vehicleState.z,
                    playerHeadingRad = vehicleState.headingRad,
                    targetX = activeStep?.targetX ?: 0f,
                    targetZ = activeStep?.targetZ ?: 0f,
                    elapsedSec = elapsedTimeSec.toInt(),
                    completed = finishedEmitted
                )
            )
        }
    }

    private fun renderMirrorPass(
        target: MirrorTarget,
        camX: Float,
        camY: Float,
        camZ: Float,
        lookAngleOffsetRad: Float,
        activeStep: com.example.domain.LessonStepSpec?,
        isNight: Boolean,
        skyR: Float,
        skyG: Float,
        skyB: Float
    ) {
        if (target.fbo == 0) return
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, target.fbo)
        GLES30.glViewport(0, 0, mirrorSizeW, mirrorSizeH)
        GLES30.glClearColor(skyR, skyG, skyB, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val backAngle = vehicleState.headingRad + Math.PI.toFloat() + lookAngleOffsetRad
        val dirX = sin(backAngle)
        val dirZ = -cos(backAngle)
        Matrix.setLookAtM(
            mirrorViewMatrix, 0,
            camX, camY, camZ,
            camX + dirX * 25f, camY - 0.5f, camZ + dirZ * 25f,
            0f, 1f, 0f
        )
        GLES30.glUniform3f(shaders.uCameraPos, camX, camY, camZ)
        draw.setViewProjection(mirrorViewMatrix, mirrorProjMatrix)
        worldDrawer.drawWorld(draw, world, activeStep, isNight, weather, GraphicsQuality.LOW, camX, camZ, vehicleState.x, vehicleState.z, 0f)
    }

    private fun setupMainCamera(fwdX: Float, fwdZ: Float, rightX: Float, rightZ: Float): Triple<Float, Float, Float> {
        val px = vehicleState.x
        val py = vehicleState.y + vehicleState.bumpOffsetY
        val pz = vehicleState.z

        return when (cameraAngle) {
            CameraAngle.COCKPIT -> {
                val cx = px + rightX * 0.38f + fwdX * 0.02f
                val cy = py + 1.18f
                val cz = pz + rightZ * 0.38f + fwdZ * 0.02f
                Matrix.setLookAtM(
                    viewMatrix, 0,
                    cx, cy, cz,
                    cx + fwdX * 22f, cy - 0.9f, cz + fwdZ * 22f,
                    0f, 1f, 0f
                )
                Triple(cx, cy, cz)
            }
            CameraAngle.CHASE -> {
                val cx = px - fwdX * 6.8f
                val cy = vehicleState.y + 2.85f
                val cz = pz - fwdZ * 6.8f
                Matrix.setLookAtM(
                    viewMatrix, 0,
                    cx, cy, cz,
                    px + fwdX * 6f, py + 1.0f, pz + fwdZ * 6f,
                    0f, 1f, 0f
                )
                Triple(cx, cy, cz)
            }
            CameraAngle.HOOD -> {
                val cx = px + fwdX * 1.15f
                val cy = py + 1.25f
                val cz = pz + fwdZ * 1.15f
                Matrix.setLookAtM(
                    viewMatrix, 0,
                    cx, cy, cz,
                    cx + fwdX * 24f, cy - 0.6f, cz + fwdZ * 24f,
                    0f, 1f, 0f
                )
                Triple(cx, cy, cz)
            }
            CameraAngle.TOP_DOWN -> {
                val cx = px - fwdX * 2.5f
                val cy = vehicleState.y + 22f
                val cz = pz - fwdZ * 2.5f
                Matrix.setLookAtM(
                    viewMatrix, 0,
                    cx, cy, cz,
                    px + fwdX * 2f, vehicleState.y, pz + fwdZ * 2f,
                    fwdX, 0f, fwdZ
                )
                Triple(cx, cy, cz)
            }
            CameraAngle.SIDE_WHEEL -> {
                val cx = px + rightX * 3.4f + fwdX * 0.8f
                val cy = vehicleState.y + 1.05f
                val cz = pz + rightZ * 3.4f + fwdZ * 0.8f
                Matrix.setLookAtM(
                    viewMatrix, 0,
                    cx, cy, cz,
                    px + fwdX * 1.6f, py + 0.55f, pz + fwdZ * 1.6f,
                    0f, 1f, 0f
                )
                Triple(cx, cy, cz)
            }
            CameraAngle.REVERSE -> {
                val cx = px + fwdX * 0.8f
                val cy = py + 2.15f
                val cz = pz + fwdZ * 0.8f
                Matrix.setLookAtM(
                    viewMatrix, 0,
                    cx, cy, cz,
                    px - fwdX * 10f, py + 0.25f, pz - fwdZ * 10f,
                    0f, 1f, 0f
                )
                Triple(cx, cy, cz)
            }
        }
    }

    private fun setupMirrorFbo(target: MirrorTarget) {
        val fbos = IntArray(1)
        val texs = IntArray(1)
        val rbs = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        GLES30.glGenTextures(1, texs, 0)
        GLES30.glGenRenderbuffers(1, rbs, 0)
        target.fbo = fbos[0]
        target.tex = texs[0]
        target.rb = rbs[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, target.tex)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA, mirrorSizeW, mirrorSizeH, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)

        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, target.rb)
        GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT16, mirrorSizeW, mirrorSizeH)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, target.fbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, target.tex, 0)
        GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_RENDERBUFFER, target.rb)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }
}
