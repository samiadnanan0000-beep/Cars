package com.example.simulation

import com.example.domain.TransmissionType
import com.example.domain.VehicleSpec
import com.example.domain.WeatherType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin
import kotlin.math.sqrt

data class DriverInputState(
    val throttle: Float = 0f,      // 0..1
    val brake: Float = 0f,         // 0..1
    val clutch: Float = 0f,        // 0..1 (1 = pressed/disengaged)
    val steeringTarget: Float = 0f // -1 (left) .. +1 (right)
)

data class VehiclePhysicsState(
    val x: Float = 0f,
    val y: Float = 0f,
    val z: Float = 0f,
    val headingRad: Float = 0f,    // 0 = facing -Z (north)
    val speedMs: Float = 0f,       // forward signed speed (m/s)
    val lateralSpeedMs: Float = 0f,
    val steeringAngleRad: Float = 0f,
    val wheelSpinRad: Float = 0f,
    val rpm: Float = 0f,
    val gear: Int = 0,             // -1=R, 0=N, 1..5=Forward, 2=Park(auto)
    val engineOn: Boolean = false,
    val engineStalled: Boolean = false,
    val handbrakeOn: Boolean = true,
    val leftIndicator: Boolean = false,
    val rightIndicator: Boolean = false,
    val headlightsOn: Boolean = false,
    val wipersOn: Boolean = false,
    val pitchRad: Float = 0f,
    val rollRad: Float = 0f,
    val bumpOffsetY: Float = 0f,
    val bumpVelY: Float = 0f,
    val isSkidding: Boolean = false,
    val distanceTraveledM: Float = 0f,
    val wiperPhaseRad: Float = 0f,
    val indicatorBlinkOn: Boolean = false
) {
    val speedKmh: Float get() = abs(speedMs) * 3.6f
    val signedSpeedKmh: Float get() = speedMs * 3.6f
}

class VehiclePhysicsEngine(private val spec: VehicleSpec) {

    private var blinkTimer = 0f
    private var stallMessageCooldown = 0f
    private var wasOnBump = false

    private val manualRatios = mapOf(
        -1 to -3.25f,
        0 to 0f,
        1 to 3.45f,
        2 to 2.05f,
        3 to 1.38f,
        4 to 1.00f,
        5 to 0.78f
    )

    fun step(
        state: VehiclePhysicsState,
        input: DriverInputState,
        dt: Float,
        weather: WeatherType,
        terrainHeightFn: (Float, Float) -> Float,
        terrainSlopeForwardFn: (Float, Float, Float) -> Float,
        isSlipperyPatch: Boolean,
        isOnSpeedBump: Boolean = false,
        onEngineStall: () -> Unit = {},
        onFastSpeedBumpHit: () -> Unit = {}
    ): VehiclePhysicsState {
        val clampedDt = dt.coerceIn(0.001f, 0.05f)
        blinkTimer += clampedDt
        if (stallMessageCooldown > 0f) stallMessageCooldown -= clampedDt
        val blinkOn = ((blinkTimer * 2.2f).toInt() % 2) == 0

        val wiperPhase = if (state.wipersOn) {
            (state.wiperPhaseRad + clampedDt * 4.5f) % (2f * PI.toFloat())
        } else {
            0f
        }

        // Speed bump suspension jounce impulse
        var bumpVel = state.bumpVelY
        var bumpOff = state.bumpOffsetY
        var bumpPitchKick = 0f
        if (isOnSpeedBump && !wasOnBump && abs(state.speedMs) > 1.2f) {
            val speedFactor = (abs(state.speedMs) / 7.5f).coerceIn(0.35f, 2.2f)
            bumpVel += (1.15f * speedFactor) / spec.suspensionStiffness.coerceIn(0.75f, 1.4f)
            bumpPitchKick = 0.05f * speedFactor
            if (state.speedKmh > 25f) {
                onFastSpeedBumpHit()
            }
        }
        wasOnBump = isOnSpeedBump

        // Spring-damper vertical bounce
        val springAcc = -155f * bumpOff - (15f * spec.suspensionStiffness) * bumpVel
        bumpVel += springAcc * clampedDt
        bumpOff = (bumpOff + bumpVel * clampedDt).coerceIn(-0.14f, 0.32f)
        if (abs(bumpOff) < 0.001f && abs(bumpVel) < 0.005f) {
            bumpOff = 0f
            bumpVel = 0f
        }

        // Smooth steering response with speed-sensitive reduction at high speed
        val speedKmh = abs(state.speedMs) * 3.6f
        val speedSteerFactor = (1f - (speedKmh / 220f)).coerceIn(0.32f, 1f)
        val maxSteerRad = (spec.steeringRateDeg * PI.toFloat() / 180f) * speedSteerFactor
        val targetWheelAngle = input.steeringTarget.coerceIn(-1f, 1f) * maxSteerRad
        val steerDiff = targetWheelAngle - state.steeringAngleRad
        val steerRate = 5.4f * clampedDt
        val newSteerAngle = state.steeringAngleRad + steerDiff.coerceIn(-steerRate, steerRate)

        val surfaceGrip = when {
            isSlipperyPatch -> 0.50f
            weather == WeatherType.RAIN -> 0.62f
            weather == WeatherType.FOG -> 0.88f
            else -> 1.0f
        }

        val isAutoPark = spec.transmission == TransmissionType.AUTOMATIC && state.gear == 2
        val effectiveHandbrake = state.handbrakeOn || isAutoPark

        // Compute drivetrain force & RPM
        var driveForce = 0f
        var newRpm = state.rpm
        var newEngineOn = state.engineOn
        var newStalled = state.engineStalled

        if (!state.engineOn) {
            newRpm = max(0f, state.rpm - 2200f * clampedDt)
        } else {
            val idleRpm = 820f
            val redlineRpm = 6600f
            val throttle = input.throttle.coerceIn(0f, 1f)

            if (spec.transmission == TransmissionType.AUTOMATIC) {
                val activeRatio = when (state.gear) {
                    -1 -> -3.1f
                    1 -> {
                        when {
                            speedKmh < 24f -> 3.3f
                            speedKmh < 48f -> 2.1f
                            speedKmh < 82f -> 1.45f
                            speedKmh < 120f -> 1.05f
                            else -> 0.80f
                        }
                    }
                    else -> 0f
                }

                if (activeRatio == 0f || isAutoPark) {
                    val targetRpm = idleRpm + throttle * 3800f
                    newRpm += (targetRpm - newRpm) * min(1f, clampedDt * 8f)
                } else {
                    val creepThrottle = if (!effectiveHandbrake && input.brake < 0.1f && throttle < 0.05f) 0.12f else 0f
                    val effThrottle = max(throttle, creepThrottle)
                    val wheelRpm = abs(state.speedMs) * 60f / (2f * PI.toFloat() * 0.33f)
                    val coupledRpm = max(idleRpm + effThrottle * 1400f, wheelRpm * abs(activeRatio) * 3.6f)
                    newRpm += (coupledRpm.coerceAtMost(redlineRpm) - newRpm) * min(1f, clampedDt * 10f)

                    val maxSpdMs = spec.maxSpeedKmh / 3.6f
                    val speedLimiter = if (abs(state.speedMs) >= maxSpdMs && sign(state.speedMs) == sign(activeRatio)) 0f else 1f
                    driveForce = effThrottle * spec.maxTorqueNm * activeRatio * 9.5f * speedLimiter
                    if (throttle < 0.05f && abs(state.speedMs) > 1.2f) {
                        driveForce -= sign(state.speedMs) * 260f
                    }
                }
            } else {
                val clutchPressed = input.clutch.coerceIn(0f, 1f)
                val engagement = (1f - clutchPressed).coerceIn(0f, 1f)
                val ratio = manualRatios[state.gear] ?: 0f

                if (ratio == 0f || engagement < 0.15f) {
                    val targetRpm = idleRpm + throttle * 4600f
                    newRpm += (targetRpm - newRpm) * min(1f, clampedDt * 9f)
                } else {
                    val wheelRpm = abs(state.speedMs) * 60f / (2f * PI.toFloat() * 0.33f)
                    val loadRpm = wheelRpm * abs(ratio) * 3.7f
                    val targetRpm = max(idleRpm * 0.45f + throttle * 2200f, loadRpm)
                    newRpm += (targetRpm.coerceAtMost(redlineRpm) - newRpm) * min(1f, clampedDt * 9f)

                    val wrongDirection = (ratio > 0f && state.speedMs < -1.5f) || (ratio < 0f && state.speedMs > 1.5f)
                    if ((abs(state.speedMs) < 1.8f && engagement > 0.78f && throttle < 0.08f && effectiveHandbrake) ||
                        (abs(state.speedMs) < 1.2f && engagement > 0.85f && throttle < 0.06f && abs(ratio) > 0f && state.gear >= 2) ||
                        wrongDirection
                    ) {
                        newRpm -= 1600f * clampedDt
                        if (newRpm < 520f) {
                            newEngineOn = false
                            newStalled = true
                            newRpm = 0f
                            if (stallMessageCooldown <= 0f) {
                                stallMessageCooldown = 2.5f
                                onEngineStall()
                            }
                        }
                    }

                    val maxGearSpeedMs = when (abs(state.gear)) {
                        1 -> if (state.gear == -1) 12f else 13f
                        2 -> 24f
                        3 -> 36f
                        4 -> 48f
                        else -> spec.maxSpeedKmh / 3.6f
                    }
                    val revFactor = if (abs(state.speedMs) > maxGearSpeedMs) 0.1f else 1f
                    driveForce = throttle * spec.maxTorqueNm * ratio * 9.8f * engagement * revFactor
                    if (throttle < 0.05f && abs(state.speedMs) > 0.8f) {
                        driveForce -= sign(state.speedMs) * 420f * engagement
                    }
                }
            }
        }

        val brakeMag = input.brake.coerceIn(0f, 1f) * spec.brakeForceN * surfaceGrip
        val handbrakeMag = if (effectiveHandbrake) spec.brakeForceN * 0.85f * surfaceGrip else 0f
        val totalBrakeMag = max(brakeMag, handbrakeMag)

        val aeroDrag = 0.5f * 1.225f * spec.dragCoeff * 2.2f * state.speedMs * abs(state.speedMs)
        val rollingResistance = spec.massKg * 9.81f * 0.015f * sign(state.speedMs)
        val slopeAngle = terrainSlopeForwardFn(state.x, state.z, state.headingRad)
        val gravitySlopeForce = -spec.massKg * 9.81f * sin(slopeAngle)

        val netForce = driveForce - aeroDrag - rollingResistance + gravitySlopeForce
        var newSpeedMs = state.speedMs + (netForce / spec.massKg) * clampedDt

        if (totalBrakeMag > 0f) {
            val brakeDelta = (totalBrakeMag / spec.massKg) * clampedDt
            if (abs(newSpeedMs) <= brakeDelta) {
                newSpeedMs = 0f
            } else {
                newSpeedMs -= sign(newSpeedMs) * brakeDelta
            }
        }

        val wheelbase = spec.lengthM * 0.62f
        val yawRate = if (abs(newSpeedMs) > 0.08f) {
            (newSpeedMs / wheelbase) * kotlin.math.tan(newSteerAngle)
        } else {
            0f
        }

        val lateralAccel = abs(newSpeedMs * yawRate)
        val maxLateralGrip = 9.81f * surfaceGrip * 0.92f
        val isSkidding = lateralAccel > maxLateralGrip && abs(newSpeedMs) > 5f
        val effectiveYawRate = if (isSkidding) yawRate * 0.72f else yawRate
        val newHeading = state.headingRad + effectiveYawRate * clampedDt

        val lateralSlip = if (isSkidding) {
            (lateralAccel - maxLateralGrip) * 0.25f * sign(newSteerAngle)
        } else {
            state.lateralSpeedMs * 0.85f
        }

        val fwdX = sin(newHeading)
        val fwdZ = -cos(newHeading)
        val rightX = cos(newHeading)
        val rightZ = sin(newHeading)

        val dx = (fwdX * newSpeedMs + rightX * lateralSlip) * clampedDt
        val dz = (fwdZ * newSpeedMs + rightZ * lateralSlip) * clampedDt

        val newX = state.x + dx
        val newZ = state.z + dz
        val newY = terrainHeightFn(newX, newZ)

        val accelMs2 = (newSpeedMs - state.speedMs) / clampedDt
        val targetPitch = (-accelMs2 / (18f * spec.suspensionStiffness)).coerceIn(-0.06f, 0.06f) + slopeAngle + bumpPitchKick
        val targetRoll = ((newSpeedMs * effectiveYawRate) / (18f * spec.suspensionStiffness)).coerceIn(-0.07f, 0.07f)
        val newPitch = state.pitchRad + (targetPitch - state.pitchRad) * min(1f, clampedDt * 10f)
        val newRoll = state.rollRad + (targetRoll - state.rollRad) * min(1f, clampedDt * 8f)

        val wheelSpin = (state.wheelSpinRad + (newSpeedMs / 0.33f) * clampedDt) % (2f * PI.toFloat())
        val stepDist = sqrt(dx * dx + dz * dz)

        return state.copy(
            x = newX,
            y = newY,
            z = newZ,
            headingRad = newHeading,
            speedMs = newSpeedMs,
            lateralSpeedMs = lateralSlip,
            steeringAngleRad = newSteerAngle,
            wheelSpinRad = wheelSpin,
            rpm = newRpm,
            engineOn = newEngineOn,
            engineStalled = newStalled,
            pitchRad = newPitch,
            rollRad = newRoll,
            bumpOffsetY = bumpOff,
            bumpVelY = bumpVel,
            isSkidding = isSkidding,
            distanceTraveledM = state.distanceTraveledM + stepDist,
            wiperPhaseRad = wiperPhase,
            indicatorBlinkOn = blinkOn
        )
    }
}
