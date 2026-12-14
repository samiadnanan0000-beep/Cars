package com.example.simulation

import com.example.domain.AppLanguage
import com.example.domain.AppStrings
import com.example.domain.ExaminerCheckItem
import com.example.domain.GameMode
import com.example.domain.LessonStepSpec
import com.example.domain.LevelSpec
import com.example.domain.SimulationResult
import com.example.domain.VehicleSpec
import com.example.domain.ViolationEvent
import com.example.domain.ViolationType
import com.example.domain.WeatherType
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class SimulationStepOutput(
    val updatedVehicle: VehiclePhysicsState,
    val activeStepIndex: Int,
    val totalSteps: Int,
    val instructorMessageAr: String,
    val instructorMessageEn: String,
    val latestViolation: ViolationEvent?,
    val currentScore: Int,
    val activeSpeedLimitKmh: Float,
    val levelCompleted: Boolean,
    val collisionImpulse: Boolean,
    val examinerChecklist: List<ExaminerCheckItem>
)

class TrafficAndRulesEngine(
    private val world: WorldData,
    private val levelSpec: LevelSpec?,
    private val mode: GameMode,
    private val vehicleSpec: VehicleSpec,
    private val weather: WeatherType
) {
    private var simTimeSec = 0f
    private var score = 100
    private val violations = mutableListOf<ViolationEvent>()
    private val violationCooldowns = mutableMapOf<ViolationType, Float>()

    private var currentStepIndex = 0
    private var stopHoldTimer = 0f
    private var illegalParkTimer = 0f
    private var lastYawRad = world.spawnHeadingRad
    private var turnAccumulator = 0f
    private var stoppedAtStopSign = false
    private val clearedStopSigns = mutableSetOf<Int>()
    private val clearedRedLights = mutableSetOf<String>()

    fun update(
        player: VehiclePhysicsState,
        dt: Float
    ): SimulationStepOutput {
        val clampedDt = dt.coerceIn(0.001f, 0.05f)
        simTimeSec += clampedDt

        violationCooldowns.keys.toList().forEach { key ->
            val rem = (violationCooldowns[key] ?: 0f) - clampedDt
            if (rem <= 0f) violationCooldowns.remove(key) else violationCooldowns[key] = rem
        }

        // 1. Update Traffic Lights (UK cycle: 8s Green, 2s Amber, 7s Red, 1s Red+Amber = 18s)
        for (tl in world.trafficLights) {
            val cycle = (simTimeSec + tl.phaseOffsetSec) % 18f
            tl.currentPhase = when {
                cycle < 8f -> LightPhase.GREEN
                cycle < 10f -> LightPhase.AMBER
                cycle < 17f -> LightPhase.RED
                else -> LightPhase.RED_AMBER
            }
        }

        // 2. Update Pedestrians
        for (ped in world.pedestrians) {
            val step = (ped.speedMs * clampedDt) / max(1f, dist(ped.startX, ped.startZ, ped.endX, ped.endZ))
            if (ped.forward) {
                ped.progress += step
                if (ped.progress >= 1f) {
                    ped.progress = 1f
                    ped.forward = false
                }
            } else {
                ped.progress -= step
                if (ped.progress <= 0f) {
                    ped.progress = 0f
                    ped.forward = true
                }
            }
            ped.x = ped.startX + (ped.endX - ped.startX) * ped.progress
            ped.z = ped.startZ + (ped.endZ - ped.startZ) * ped.progress
            ped.walkPhase = (ped.walkPhase + clampedDt * 6.2f) % (2f * PI.toFloat())
        }

        // 3. Update AI Vehicles
        updateAiVehicles(player, clampedDt)

        // 4. Collisions with AI, parked cars, cones, hazards, buildings
        var adjustedPlayer = player
        var collisionOccurred = false
        val playerHalfL = vehicleSpec.lengthM * 0.48f
        val playerHalfW = vehicleSpec.widthM * 0.46f

        for (ai in world.aiVehicles) {
            val d = dist(adjustedPlayer.x, adjustedPlayer.z, ai.x, ai.z)
            val minSep = if (ai.isHeavyTruck) 3.4f else 2.65f
            if (d < minSep && d > 0.01f) {
                val nx = (adjustedPlayer.x - ai.x) / d
                val nz = (adjustedPlayer.z - ai.z) / d
                adjustedPlayer = adjustedPlayer.copy(
                    x = adjustedPlayer.x + nx * (minSep - d + 0.2f),
                    z = adjustedPlayer.z + nz * (minSep - d + 0.2f),
                    speedMs = -adjustedPlayer.speedMs * 0.25f
                )
                ai.speedMs = 0f
                collisionOccurred = true
                triggerViolation(ViolationType.VEHICLE_COLLISION, adjustedPlayer.speedKmh)
            }
        }

        // Collisions with stationary parked cars (crucial for parallel parking!)
        for (pc in world.parkedCars) {
            val d = dist(adjustedPlayer.x, adjustedPlayer.z, pc.x, pc.z)
            val minSep = 2.60f
            if (d < minSep) {
                val safeD = if (d > 0.01f) d else 1f
                val nx = if (d > 0.01f) (adjustedPlayer.x - pc.x) / safeD else 1f
                val nz = if (d > 0.01f) (adjustedPlayer.z - pc.z) / safeD else 0f
                adjustedPlayer = adjustedPlayer.copy(
                    x = adjustedPlayer.x + nx * (minSep - d + 0.16f),
                    z = adjustedPlayer.z + nz * (minSep - d + 0.16f),
                    speedMs = -adjustedPlayer.speedMs * 0.22f
                )
                collisionOccurred = true
                triggerViolation(ViolationType.VEHICLE_COLLISION, adjustedPlayer.speedKmh)
            }
        }

        for (cone in world.cones) {
            if (!cone.knocked && dist(adjustedPlayer.x, adjustedPlayer.z, cone.x, cone.z) < 1.35f) {
                cone.knocked = true
                collisionOccurred = true
                triggerViolation(ViolationType.VEHICLE_COLLISION, adjustedPlayer.speedKmh)
            }
        }

        for (b in world.buildings + world.hazardBoxes) {
            val hitX = abs(adjustedPlayer.x - b.x) < (b.w * 0.5f + playerHalfW)
            val hitZ = abs(adjustedPlayer.z - b.z) < (b.d * 0.5f + playerHalfL)
            if (hitX && hitZ) {
                val dx = adjustedPlayer.x - b.x
                val dz = adjustedPlayer.z - b.z
                val overlapX = (b.w * 0.5f + playerHalfW) - abs(dx)
                val overlapZ = (b.d * 0.5f + playerHalfL) - abs(dz)
                adjustedPlayer = if (overlapX < overlapZ) {
                    adjustedPlayer.copy(
                        x = adjustedPlayer.x + (if (dx >= 0) overlapX else -overlapX),
                        speedMs = -adjustedPlayer.speedMs * 0.2f
                    )
                } else {
                    adjustedPlayer.copy(
                        z = adjustedPlayer.z + (if (dz >= 0) overlapZ else -overlapZ),
                        speedMs = -adjustedPlayer.speedMs * 0.2f
                    )
                }
                collisionOccurred = true
                triggerViolation(ViolationType.VEHICLE_COLLISION, adjustedPlayer.speedKmh)
            }
        }

        for (ped in world.pedestrians) {
            if (dist(adjustedPlayer.x, adjustedPlayer.z, ped.x, ped.z) < 1.65f) {
                adjustedPlayer = adjustedPlayer.copy(speedMs = 0f)
                collisionOccurred = true
                triggerViolation(ViolationType.PEDESTRIAN_COLLISION, adjustedPlayer.speedKmh)
            }
        }

        // 5. Evaluate 12 UK Traffic Rules
        val activeRoad = findActiveRoad(adjustedPlayer.x, adjustedPlayer.z)
        val activeLimit = activeRoad?.speedLimitKmh ?: levelSpec?.speedLimitKmh ?: 50f

        evaluateTrafficRules(adjustedPlayer, activeRoad, activeLimit, clampedDt)

        // 6. Evaluate Lesson / Mode Objectives
        var completed = false
        val steps = levelSpec?.steps ?: emptyList()
        if (steps.isNotEmpty() && currentStepIndex < steps.size) {
            val step = steps[currentStepIndex]
            if (isStepSatisfied(step, adjustedPlayer, clampedDt)) {
                currentStepIndex++
                stopHoldTimer = 0f
                if (currentStepIndex >= steps.size) {
                    completed = true
                }
            }
        }

        val currentStep = steps.getOrNull(currentStepIndex)
        val instrAr = currentStep?.instructionAr ?: if (mode == GameMode.FINAL_TEST) {
            "أكمل مسار الاختبار النهائي بأمان."
        } else {
            "قيادة حرة: التزم بالمسار الأيسر وقواعد المرور البريطانية."
        }
        val instrEn = currentStep?.instructionEn ?: if (mode == GameMode.FINAL_TEST) {
            "Complete the final exam route safely."
        } else {
            "Free Drive: Keep left and follow UK Highway Code rules."
        }

        val recentViolation = violations.lastOrNull()?.takeIf {
            System.currentTimeMillis() - it.timestampMs < 4200L
        }

        val checklist = if (mode == GameMode.FINAL_TEST) buildExaminerChecklist() else emptyList()

        return SimulationStepOutput(
            updatedVehicle = adjustedPlayer,
            activeStepIndex = currentStepIndex,
            totalSteps = steps.size,
            instructorMessageAr = instrAr,
            instructorMessageEn = instrEn,
            latestViolation = recentViolation,
            currentScore = score,
            activeSpeedLimitKmh = activeLimit,
            levelCompleted = completed,
            collisionImpulse = collisionOccurred,
            examinerChecklist = checklist
        )
    }

    private fun buildExaminerChecklist(): List<ExaminerCheckItem> {
        val violated = violations.map { it.type }.toSet()
        return listOf(
            ExaminerCheckItem(
                id = "ex_cockpit",
                labelAr = "فحص التشغيل والإشارة",
                labelEn = "Cockpit & Pull-Out Signal",
                passed = currentStepIndex >= 1,
                failed = false
            ),
            ExaminerCheckItem(
                id = "ex_signals",
                labelAr = "الالتزام بالإشارات الضوئية",
                labelEn = "Traffic Lights & Crossings",
                passed = currentStepIndex >= 2 && !violated.contains(ViolationType.RED_LIGHT),
                failed = violated.contains(ViolationType.RED_LIGHT) || violated.contains(ViolationType.CROSSWALK_VIOLATION)
            ),
            ExaminerCheckItem(
                id = "ex_roundabout",
                labelAr = "الدوار وأولوية اليمين",
                labelEn = "Clockwise Roundabout",
                passed = currentStepIndex >= 3 && !violated.contains(ViolationType.FAILURE_TO_GIVE_WAY),
                failed = violated.contains(ViolationType.FAILURE_TO_GIVE_WAY)
            ),
            ExaminerCheckItem(
                id = "ex_speed_lane",
                labelAr = "المسار الأيسر والسرعة",
                labelEn = "Left Lane & Speed Limit",
                passed = currentStepIndex >= 4 && !violated.contains(ViolationType.SPEEDING) && !violated.contains(ViolationType.WRONG_WAY),
                failed = violated.contains(ViolationType.SPEEDING) || violated.contains(ViolationType.WRONG_WAY)
            ),
            ExaminerCheckItem(
                id = "ex_parking",
                labelAr = "الركن النهائي الآمن",
                labelEn = "Final Curb Parking",
                passed = currentStepIndex >= 5 && !violated.contains(ViolationType.VEHICLE_COLLISION),
                failed = violated.contains(ViolationType.VEHICLE_COLLISION)
            )
        )
    }

    private fun updateAiVehicles(player: VehiclePhysicsState, dt: Float) {
        for (ai in world.aiVehicles) {
            if (ai.route.isEmpty()) continue
            val wp = ai.route[ai.routeIdx]
            val dx = wp.x - ai.x
            val dz = wp.z - ai.z
            val d = sqrt(dx * dx + dz * dz)
            if (d < 3.5f) {
                ai.routeIdx = (ai.routeIdx + 1) % ai.route.size
            }

            val targetHeading = atan2(dx, -dz)
            var angleDiff = targetHeading - ai.headingRad
            while (angleDiff > PI) angleDiff -= (2 * PI).toFloat()
            while (angleDiff < -PI) angleDiff += (2 * PI).toFloat()
            ai.headingRad += angleDiff.coerceIn(-2.2f * dt, 2.2f * dt)

            val fwdX = sin(ai.headingRad)
            val fwdZ = -cos(ai.headingRad)

            val desiredSpeedMs = min(ai.targetCruiseKmh, wp.speedKmh) / 3.6f
            var mustStop = false

            for (tl in world.trafficLights) {
                if (tl.currentPhase == LightPhase.RED || tl.currentPhase == LightPhase.AMBER) {
                    val toLightX = tl.stopLineX - ai.x
                    val toLightZ = tl.stopLineZ - ai.z
                    val forwardDist = toLightX * fwdX + toLightZ * fwdZ
                    val sideDist = abs(toLightX * (-fwdZ) + toLightZ * fwdX)
                    if (forwardDist in 1.5f..16f && sideDist < 4f) {
                        mustStop = true
                    }
                }
            }

            for (ped in world.pedestrians) {
                if (ped.isCrossingRoad) {
                    val toPedX = ped.x - ai.x
                    val toPedZ = ped.z - ai.z
                    val forwardDist = toPedX * fwdX + toPedZ * fwdZ
                    val sideDist = abs(toPedX * (-fwdZ) + toPedZ * fwdX)
                    if (forwardDist in 1f..14f && sideDist < 5.5f) {
                        mustStop = true
                    }
                }
            }

            val toPlayerX = player.x - ai.x
            val toPlayerZ = player.z - ai.z
            val pFwdDist = toPlayerX * fwdX + toPlayerZ * fwdZ
            val pSideDist = abs(toPlayerX * (-fwdZ) + toPlayerZ * fwdX)
            if (pFwdDist in 1.5f..16f && pSideDist < 3.2f) {
                mustStop = true
            }

            for (other in world.aiVehicles) {
                if (other.id == ai.id) continue
                val ox = other.x - ai.x
                val oz = other.z - ai.z
                val oFwd = ox * fwdX + oz * fwdZ
                val oSide = abs(ox * (-fwdZ) + oz * fwdX)
                if (oFwd in 1.5f..14f && oSide < 2.8f) {
                    mustStop = true
                }
            }

            ai.braking = mustStop
            val targetMs = if (mustStop) 0f else desiredSpeedMs
            val accel = if (targetMs > ai.speedMs) 4.2f else 9.5f
            if (ai.speedMs < targetMs) {
                ai.speedMs = min(targetMs, ai.speedMs + accel * dt)
            } else {
                ai.speedMs = max(targetMs, ai.speedMs - accel * dt)
            }

            ai.x += fwdX * ai.speedMs * dt
            ai.z += fwdZ * ai.speedMs * dt
        }
    }

    private fun evaluateTrafficRules(
        player: VehiclePhysicsState,
        activeRoad: RoadSegment?,
        speedLimitKmh: Float,
        dt: Float
    ) {
        val fwdX = sin(player.headingRad)
        val fwdZ = -cos(player.headingRad)

        if (player.speedKmh > speedLimitKmh + 5f) {
            triggerViolation(ViolationType.SPEEDING, player.speedKmh)
        }

        for (tl in world.trafficLights) {
            val dStop = dist(player.x, player.z, tl.stopLineX, tl.stopLineZ)
            val alignment = fwdX * tl.facingDirX + fwdZ * tl.facingDirZ
            if (dStop < 3.5f && alignment > 0.6f && player.speedKmh > 5f) {
                if ((tl.currentPhase == LightPhase.RED || tl.currentPhase == LightPhase.AMBER) &&
                    !clearedRedLights.contains(tl.id)
                ) {
                    clearedRedLights.add(tl.id)
                    triggerViolation(ViolationType.RED_LIGHT, player.speedKmh)
                }
            } else if (dStop > 12f) {
                clearedRedLights.remove(tl.id)
            }
        }

        world.stopSigns.forEachIndexed { idx, stop ->
            val d = dist(player.x, player.z, stop.x, stop.z)
            if (d < 7f) {
                if (player.speedKmh < 2.2f) stoppedAtStopSign = true
            }
            if (d < 2.5f && !stoppedAtStopSign && !clearedStopSigns.contains(idx) && player.speedKmh > 4f) {
                clearedStopSigns.add(idx)
                triggerViolation(ViolationType.STOP_SIGN, player.speedKmh)
            }
            if (d > 14f) {
                stoppedAtStopSign = false
                clearedStopSigns.remove(idx)
            }
        }

        var dyaw = player.headingRad - lastYawRad
        while (dyaw > PI) dyaw -= (2 * PI).toFloat()
        while (dyaw < -PI) dyaw += (2 * PI).toFloat()
        lastYawRad = player.headingRad

        if (player.speedKmh > 12f) {
            turnAccumulator += dyaw
            if (abs(turnAccumulator) > 0.72f) {
                val turningLeft = turnAccumulator < 0f
                val signalled = if (turningLeft) player.leftIndicator else player.rightIndicator
                if (!signalled && world.worldType != com.example.domain.WorldType.MOUNTAIN_HARSH) {
                    triggerViolation(ViolationType.NO_INDICATOR, player.speedKmh)
                }
                turnAccumulator = 0f
            } else if (abs(dyaw) < 0.002f) {
                turnAccumulator *= 0.94f
            }

            if (abs(dyaw / dt) > 1.35f && player.speedKmh > 42f && !player.leftIndicator && !player.rightIndicator) {
                triggerViolation(ViolationType.DANGEROUS_LANE_CHANGE, player.speedKmh)
            }
        } else {
            turnAccumulator = 0f
        }

        if (activeRoad != null && !activeRoad.isOneWay && player.speedKmh > 14f && player.gear >= 1) {
            val rx = activeRoad.x2 - activeRoad.x1
            val rz = activeRoad.z2 - activeRoad.z1
            val len = max(1f, sqrt(rx * rx + rz * rz))
            val dirX = rx / len
            val dirZ = rz / len
            val rightNormX = -dirZ
            val rightNormZ = dirX
            val dotDir = fwdX * dirX + fwdZ * dirZ
            val lateralOffset = (player.x - activeRoad.x1) * rightNormX + (player.z - activeRoad.z1) * rightNormZ
            val onWrongSide = (dotDir > 0.7f && lateralOffset > 1.3f) || (dotDir < -0.7f && lateralOffset < -1.3f)
            if (onWrongSide) {
                triggerViolation(ViolationType.WRONG_WAY, player.speedKmh)
            }
        }

        for (z in world.zebraCrossings) {
            if (dist(player.x, player.z, z.x, z.z) < 6.5f && player.speedKmh > 6f) {
                val pedOnCrossing = world.pedestrians.any {
                    it.isCrossingRoad && dist(it.x, it.z, z.x, z.z) < 8.5f
                }
                if (pedOnCrossing) {
                    triggerViolation(ViolationType.CROSSWALK_VIOLATION, player.speedKmh)
                }
            }
        }

        for (rb in world.roundabouts) {
            val d = dist(player.x, player.z, rb.centerX, rb.centerZ)
            if (d in (rb.innerRadius + 1f)..(rb.outerRadius + 2f) && player.speedKmh > 10f) {
                val hazardOnRight = world.aiVehicles.any { ai ->
                    val aiDist = dist(ai.x, ai.z, rb.centerX, rb.centerZ)
                    aiDist < rb.outerRadius && dist(ai.x, ai.z, player.x, player.z) < 11f
                }
                if (hazardOnRight) {
                    triggerViolation(ViolationType.FAILURE_TO_GIVE_WAY, player.speedKmh)
                }
            }
        }

        if (player.speedKmh > 25f) {
            val safeGapM = (player.speedMs * 1.4f) * (if (weather == WeatherType.RAIN) 1.4f else 1.0f)
            for (ai in world.aiVehicles) {
                val toAiX = ai.x - player.x
                val toAiZ = ai.z - player.z
                val fwdDist = toAiX * fwdX + toAiZ * fwdZ
                val sideDist = abs(toAiX * (-fwdZ) + toAiZ * fwdX)
                if (fwdDist in 2.6f..safeGapM && sideDist < 2.1f) {
                    triggerViolation(ViolationType.UNSAFE_FOLLOWING_DISTANCE, player.speedKmh)
                }
            }
        }

        if (activeRoad?.hasNoParkingZone == true && player.speedKmh < 1.0f && player.engineOn) {
            val nearLight = world.trafficLights.any { dist(player.x, player.z, it.stopLineX, it.stopLineZ) < 12f }
            val nearZebra = world.zebraCrossings.any { dist(player.x, player.z, it.x, it.z) < 10f }
            if (!nearLight && !nearZebra) {
                illegalParkTimer += dt
                if (illegalParkTimer > 4.5f) {
                    illegalParkTimer = 0f
                    triggerViolation(ViolationType.ILLEGAL_PARKING, player.speedKmh)
                }
            } else {
                illegalParkTimer = 0f
            }
        } else {
            illegalParkTimer = 0f
        }
    }

    private fun isStepSatisfied(step: LessonStepSpec, player: VehiclePhysicsState, dt: Float): Boolean {
        if (step.requireEngineOn && !player.engineOn) return false
        if (step.requireHeadlights && !player.headlightsOn) return false
        if (step.requireWipers && !player.wipersOn) return false
        if (step.requireIndicator == -1 && !player.leftIndicator) return false
        if (step.requireIndicator == 1 && !player.rightIndicator) return false
        if (step.requireGear != null && player.gear != step.requireGear) return false
        if (step.requireMinSpeedKmh > 0f && player.speedKmh < step.requireMinSpeedKmh) return false

        val hasSpatialTarget = step.targetX != 0f || step.targetZ != 0f
        if (hasSpatialTarget) {
            val d = dist(player.x, player.z, step.targetX, step.targetZ)
            if (d > step.radiusM) {
                stopHoldTimer = 0f
                return false
            }
        }

        if (step.requireParkingAlignment) {
            var angleDiff = (player.headingRad - step.targetHeadingRad) % (2f * PI.toFloat())
            while (angleDiff > PI) angleDiff -= (2f * PI).toFloat()
            while (angleDiff < -PI) angleDiff += (2f * PI).toFloat()
            // Allow facing either aligned direction (parallel bay works either forward or reverse entry)
            val aligned = abs(angleDiff) < 0.42f || abs(abs(angleDiff) - PI.toFloat()) < 0.42f
            if (!aligned) {
                stopHoldTimer = 0f
                return false
            }
        }

        if (step.requireFullStop) {
            if (player.speedKmh < 1.4f) {
                stopHoldTimer += dt
                return stopHoldTimer >= 0.75f
            } else {
                stopHoldTimer = 0f
                return false
            }
        }
        return true
    }

    private fun findActiveRoad(x: Float, z: Float): RoadSegment? {
        for (road in world.roads) {
            val dx = road.x2 - road.x1
            val dz = road.z2 - road.z1
            val lenSq = dx * dx + dz * dz
            if (lenSq < 1f) continue
            val t = (((x - road.x1) * dx + (z - road.z1) * dz) / lenSq).coerceIn(0f, 1f)
            val projX = road.x1 + t * dx
            val projZ = road.z1 + t * dz
            if (dist(x, z, projX, projZ) <= road.width * 0.55f) {
                return road
            }
        }
        return null
    }

    private fun triggerViolation(type: ViolationType, speedKmh: Float) {
        if (violationCooldowns.containsKey(type)) return
        violationCooldowns[type] = when (type) {
            ViolationType.SPEEDING -> 5.5f
            ViolationType.UNSAFE_FOLLOWING_DISTANCE -> 5.0f
            ViolationType.WRONG_WAY -> 4.5f
            else -> 3.5f
        }
        score = max(0, score - type.penaltyPoints)
        violations.add(
            ViolationEvent(
                type = type,
                timestampMs = System.currentTimeMillis(),
                speedKmh = speedKmh,
                detailAr = AppStrings.violationLesson(type, AppLanguage.AR),
                detailEn = AppStrings.violationLesson(type, AppLanguage.EN)
            )
        )
    }

    fun buildFinalResult(durationSec: Int, distanceM: Float, completedObjectives: Boolean): SimulationResult {
        val passingThreshold = levelSpec?.passingScore ?: 70
        val hasDisqualifying = mode == GameMode.FINAL_TEST &&
            violations.any { it.type.isDisqualifyingOnExam }
        val passed = completedObjectives && score >= passingThreshold && !hasDisqualifying
        val mastery = if (completedObjectives) score else (score * 0.65f).toInt()

        // Earn coins based on distance, score, pass bonus, and clean drive bonus!
        val distanceCoins = (distanceM / 25f).toInt().coerceIn(0, 60)
        val passBonus = if (passed) 120 + (levelSpec?.levelNumber ?: 0) * 15 else 20
        val cleanBonus = if (completedObjectives && violations.isEmpty()) 60 else 0
        val coinsEarned = (score / 2) + distanceCoins + passBonus + cleanBonus

        val strengthsAr = mutableListOf<String>()
        val strengthsEn = mutableListOf<String>()
        val improvementsAr = mutableListOf<String>()
        val improvementsEn = mutableListOf<String>()

        val violatedTypes = violations.map { it.type }.toSet()
        if (!violatedTypes.contains(ViolationType.SPEEDING)) {
            strengthsAr.add("الالتزام الممتاز بالسرعة القانونية")
            strengthsEn.add("Consistent speed limit compliance")
        } else {
            improvementsAr.add("مراقبة عداد السرعة واللوحات الإرشادية")
            improvementsEn.add("Speed control & sign observation")
        }

        if (!violatedTypes.contains(ViolationType.NO_INDICATOR)) {
            strengthsAr.add("استخدام صحيح لإشارات الانعطاف")
            strengthsEn.add("Proper turn indicator signaling")
        } else {
            improvementsAr.add("تفعيل الغماز قبل الانعطاف وتغيير المسار")
            improvementsEn.add("Signalling early before turns and lane shifts")
        }

        if (!violatedTypes.contains(ViolationType.VEHICLE_COLLISION) && !violatedTypes.contains(ViolationType.PEDESTRIAN_COLLISION)) {
            strengthsAr.add("تحكم آمن وخالٍ من التصادمات")
            strengthsEn.add("Collision-free defensive control")
        } else {
            improvementsAr.add("الفرملة المبكرة وتقدير أبعاد المركبة عند الركن")
            improvementsEn.add("Early braking & parking clearance awareness")
        }

        if (violatedTypes.contains(ViolationType.RED_LIGHT) || violatedTypes.contains(ViolationType.STOP_SIGN)) {
            improvementsAr.add("التوقف التام عند الإشارات الحمراء وعلامة قف")
            improvementsEn.add("Full stops at red traffic lights and STOP lines")
        }
        if (violatedTypes.contains(ViolationType.WRONG_WAY) || violatedTypes.contains(ViolationType.FAILURE_TO_GIVE_WAY)) {
            improvementsAr.add("الالتزام بالمسار الأيسر وأولوية الدوار البريطاني")
            improvementsEn.add("UK left-lane discipline & roundabout give-way")
        }

        return SimulationResult(
            levelNumber = levelSpec?.levelNumber ?: 0,
            mode = mode,
            vehicleId = vehicleSpec.id,
            score = score,
            masteryPercent = mastery.coerceIn(0, 100),
            passed = passed,
            durationSec = durationSec,
            distanceMeters = distanceM,
            coinsEarned = coinsEarned,
            violations = violations.toList(),
            strengthsAr = strengthsAr,
            strengthsEn = strengthsEn,
            improvementsAr = improvementsAr,
            improvementsEn = improvementsEn
        )
    }

    private fun dist(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x1 - x2
        val dz = z1 - z2
        return sqrt(dx * dx + dz * dz)
    }
}
