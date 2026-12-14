package com.example

import com.example.domain.CurriculumCatalog
import com.example.domain.GameMode
import com.example.domain.ViolationType
import com.example.domain.WeatherType
import com.example.domain.WorldType
import com.example.simulation.DriverInputState
import com.example.simulation.TrafficAndRulesEngine
import com.example.simulation.VehiclePhysicsEngine
import com.example.simulation.VehiclePhysicsState
import com.example.simulation.WorldBuilder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DrivingSimulatorUnitTest {

    @Test
    fun `curriculum has 7 vehicles and 10 progressive levels across 6 modes`() {
        assertEquals(7, CurriculumCatalog.vehicles.size)
        assertEquals(10, CurriculumCatalog.levels.size)
        val coveredModes = CurriculumCatalog.levels.map { it.mode }.toSet()
        assertEquals(GameMode.entries.toSet(), coveredModes)
    }

    @Test
    fun `manual car accelerates in first gear with clutch released and stalls if handbrake engaged`() {
        val manualCar = CurriculumCatalog.vehicles.first { it.id == "school_hatch" }
        val physics = VehiclePhysicsEngine(manualCar)
        var state = VehiclePhysicsState(engineOn = true, gear = 1, handbrakeOn = false, rpm = 900f)

        repeat(60) {
            state = physics.step(
                state = state,
                input = DriverInputState(throttle = 0.8f, brake = 0f, clutch = 0f, steeringTarget = 0f),
                dt = 0.016f,
                weather = WeatherType.CLEAR,
                terrainHeightFn = { _, _ -> 0f },
                terrainSlopeForwardFn = { _, _, _ -> 0f },
                isSlipperyPatch = false,
                onEngineStall = {}
            )
        }
        assertTrue("Manual car should accelerate smoothly", state.speedKmh > 12f)

        // Now test stall when handbrake is locked and clutch dropped in 2nd gear with no throttle
        var stalled = false
        var stallState = VehiclePhysicsState(engineOn = true, gear = 2, handbrakeOn = true, rpm = 850f)
        repeat(40) {
            stallState = physics.step(
                state = stallState,
                input = DriverInputState(throttle = 0f, brake = 0f, clutch = 0f, steeringTarget = 0f),
                dt = 0.016f,
                weather = WeatherType.CLEAR,
                terrainHeightFn = { _, _ -> 0f },
                terrainSlopeForwardFn = { _, _, _ -> 0f },
                isSlipperyPatch = false,
                onEngineStall = { stalled = true }
            )
        }
        assertTrue("Engine should stall when clutch engaged with handbrake locked", stalled)
    }

    @Test
    fun `uk left-hand traffic rules detect speeding and wrong-way driving`() {
        val world = WorldBuilder.build(WorldType.OPEN_CITY)
        val level5 = CurriculumCatalog.levels.first { it.levelNumber == 5 }
        val car = CurriculumCatalog.vehicles.first()
        val engine = TrafficAndRulesEngine(world, level5, GameMode.OPEN_CITY, car, WeatherType.CLEAR)

        // Place player on right-hand side (wrong side for UK) driving North (-Z) above speed limit
        val badState = VehiclePhysicsState(
            x = 3.5f,
            z = -45f,
            headingRad = 0f,
            speedMs = 20f, // 72 km/h > 50 km/h limit
            gear = 3,
            engineOn = true,
            handbrakeOn = false
        )

        val out = engine.update(badState, 0.016f)
        val result = engine.buildFinalResult(10, 50f, completedObjectives = false)
        val types = result.violations.map { it.type }.toSet()
        assertTrue("Speeding should be detected", types.contains(ViolationType.SPEEDING))
        assertTrue("Wrong-way UK right-lane driving should be detected", types.contains(ViolationType.WRONG_WAY))
        assertTrue("Score should be deducted on violations", out.currentScore < 100)
    }

    @Test
    fun `vehicle tuning boosts performance and applies custom paint`() {
        val base = CurriculumCatalog.vehicles.first { it.id == "school_hatch" }
        val tuning = com.example.domain.VehicleTuning(
            vehicleId = base.id,
            owned = true,
            paintColorIndex = 3,
            engineLevel = 3,
            brakeLevel = 2,
            suspensionLevel = 2
        )
        val tuned = CurriculumCatalog.applyTuning(base, tuning)
        assertTrue("Engine upgrade should increase torque", tuned.maxTorqueNm > base.maxTorqueNm)
        assertTrue("Brake upgrade should increase brake force", tuned.brakeForceN > base.brakeForceN)
        assertTrue("Suspension upgrade should increase stiffness", tuned.suspensionStiffness > base.suspensionStiffness)
        val swatch = CurriculumCatalog.paintSwatches.first { it.index == 3 }
        assertEquals(swatch.r, tuned.bodyR, 0.001f)
    }

    @Test
    fun `speed bump causes vertical suspension bounce and warns above 25 kmh`() {
        val car = CurriculumCatalog.vehicles.first()
        val physics = VehiclePhysicsEngine(car)
        val fastState = VehiclePhysicsState(
            engineOn = true,
            gear = 2,
            handbrakeOn = false,
            speedMs = 10f // 36 km/h > 25 km/h
        )
        var fastBumpTriggered = false
        val afterBump = physics.step(
            state = fastState,
            input = DriverInputState(),
            dt = 0.016f,
            weather = WeatherType.CLEAR,
            terrainHeightFn = { _, _ -> 0f },
            terrainSlopeForwardFn = { _, _, _ -> 0f },
            isSlipperyPatch = false,
            isOnSpeedBump = true,
            onFastSpeedBumpHit = { fastBumpTriggered = true }
        )
        assertTrue("Fast speed bump hit should trigger warning", fastBumpTriggered)
        assertTrue("Speed bump should excite vertical suspension offset", afterBump.bumpOffsetY > 0f)
    }

    @Test
    fun `final exam generates examiner checklist and awards coins on result`() {
        val world = WorldBuilder.build(WorldType.OPEN_CITY)
        val level10 = CurriculumCatalog.levels.first { it.levelNumber == 10 }
        val car = CurriculumCatalog.vehicles.first()
        val engine = TrafficAndRulesEngine(world, level10, GameMode.FINAL_TEST, car, WeatherType.CLEAR)

        val out = engine.update(
            VehiclePhysicsState(x = world.spawnX, z = world.spawnZ, headingRad = world.spawnHeadingRad, engineOn = true),
            0.016f
        )
        assertTrue("Final exam should emit examiner checklist", out.examinerChecklist.isNotEmpty())
        val result = engine.buildFinalResult(durationSec = 95, distanceM = 650f, completedObjectives = true)
        assertTrue("Passed exam should award coins", result.coinsEarned > 0)
    }

    @Test
    fun `parked car collision in parallel parking bay deducts points`() {
        val world = WorldBuilder.build(WorldType.SCHOOL_YARD)
        val level4 = CurriculumCatalog.levels.first { it.levelNumber == 4 }
        val car = CurriculumCatalog.vehicles.first()
        val engine = TrafficAndRulesEngine(world, level4, GameMode.TRAINING_YARD, car, WeatherType.CLEAR)
        val parked = world.parkedCars.first()

        val out = engine.update(
            VehiclePhysicsState(x = parked.x + 1.1f, z = parked.z + 0.5f, headingRad = 0f, speedMs = 2f, engineOn = true),
            0.016f
        )
        assertTrue("Parked car collision should trigger impulse", out.collisionImpulse)
        assertTrue("Parked car collision should reduce score", out.currentScore < 100)
    }
}

