package com.example.simulation

import com.example.domain.WorldType
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

enum class LightPhase { GREEN, AMBER, RED, RED_AMBER }

data class RoadSegment(
    val x1: Float,
    val z1: Float,
    val x2: Float,
    val z2: Float,
    val width: Float,
    val speedLimitKmh: Float,
    val isOneWay: Boolean = false,
    val hasNoParkingZone: Boolean = false
)

data class TrafficLightNode(
    val id: String,
    val x: Float,
    val z: Float,
    val stopLineX: Float,
    val stopLineZ: Float,
    val facingDirX: Float,
    val facingDirZ: Float,
    val phaseOffsetSec: Float,
    var currentPhase: LightPhase = LightPhase.GREEN
)

data class StopSignNode(
    val x: Float,
    val z: Float,
    val facingDirX: Float,
    val facingDirZ: Float
)

data class ZebraCrossingNode(
    val x: Float,
    val z: Float,
    val width: Float,
    val isHorizontal: Boolean
)

data class SpeedBumpNode(
    val x: Float,
    val z: Float,
    val width: Float,
    val isHorizontal: Boolean
)

data class ParkingBayNode(
    val x: Float,
    val z: Float,
    val length: Float,
    val width: Float,
    val targetHeadingRad: Float,
    val isParallel: Boolean
)

data class ParkedCarObstacle(
    val x: Float,
    val z: Float,
    val headingRad: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

data class RoundaboutNode(
    val centerX: Float,
    val centerZ: Float,
    val innerRadius: Float,
    val outerRadius: Float
)

data class BuildingBox(
    val x: Float,
    val z: Float,
    val w: Float,
    val d: Float,
    val h: Float,
    val r: Float,
    val g: Float,
    val b: Float
)

data class TreeProp(val x: Float, val z: Float, val scale: Float)

data class LampProp(val x: Float, val z: Float, val rotY: Float)

data class ConeProp(val x: Float, val z: Float, var knocked: Boolean = false)

data class SignProp(
    val x: Float,
    val z: Float,
    val rotY: Float,
    val type: SignType
)

enum class SignType { STOP, GIVE_WAY, SPEED_30, SPEED_50, SPEED_70, NO_PARKING, ROUNDABOUT }

data class HillZone(
    val minX: Float,
    val maxX: Float,
    val startZ: Float,
    val peakZ: Float,
    val endZ: Float,
    val peakHeight: Float
)

data class SlipperyZone(val x: Float, val z: Float, val radius: Float)

data class Waypoint(val x: Float, val z: Float, val speedKmh: Float = 36f)

data class AiVehicle(
    val id: Int,
    var x: Float,
    var z: Float,
    var headingRad: Float,
    var speedMs: Float,
    val targetCruiseKmh: Float,
    val isHeavyTruck: Boolean,
    val bodyR: Float,
    val bodyG: Float,
    val bodyB: Float,
    val route: List<Waypoint>,
    var routeIdx: Int = 0,
    var braking: Boolean = false
)

data class Pedestrian(
    val id: Int,
    var x: Float,
    var z: Float,
    val startX: Float,
    val startZ: Float,
    val endX: Float,
    val endZ: Float,
    var progress: Float = 0f,
    var forward: Boolean = true,
    var walkPhase: Float = 0f,
    val speedMs: Float = 1.35f,
    val isCrossingRoad: Boolean = false
)

data class WorldData(
    val worldType: WorldType,
    val spawnX: Float,
    val spawnZ: Float,
    val spawnHeadingRad: Float,
    val roads: List<RoadSegment>,
    val roundabouts: List<RoundaboutNode>,
    val trafficLights: List<TrafficLightNode>,
    val stopSigns: List<StopSignNode>,
    val zebraCrossings: List<ZebraCrossingNode>,
    val speedBumps: List<SpeedBumpNode>,
    val parkingBays: List<ParkingBayNode>,
    val parkedCars: List<ParkedCarObstacle>,
    val buildings: List<BuildingBox>,
    val trees: List<TreeProp>,
    val lamps: List<LampProp>,
    val cones: MutableList<ConeProp>,
    val signs: List<SignProp>,
    val hills: List<HillZone>,
    val slipperyZones: List<SlipperyZone>,
    val aiVehicles: MutableList<AiVehicle>,
    val pedestrians: MutableList<Pedestrian>,
    val hazardBoxes: List<BuildingBox>
) {
    fun terrainHeight(x: Float, z: Float): Float {
        var h = 0f
        for (hill in hills) {
            if (x in hill.minX..hill.maxX && z in hill.endZ..hill.startZ) {
                val hillVal = if (z >= hill.peakZ) {
                    val t = ((hill.startZ - z) / (hill.startZ - hill.peakZ)).coerceIn(0f, 1f)
                    t * hill.peakHeight
                } else {
                    val t = ((z - hill.endZ) / (hill.peakZ - hill.endZ)).coerceIn(0f, 1f)
                    t * hill.peakHeight
                }
                h = max(h, hillVal)
            }
        }
        return h
    }

    fun terrainSlopeForward(x: Float, z: Float, headingRad: Float): Float {
        val step = 0.6f
        val fwdX = sin(headingRad) * step
        val fwdZ = -cos(headingRad) * step
        val h1 = terrainHeight(x - fwdX, z - fwdZ)
        val h2 = terrainHeight(x + fwdX, z + fwdZ)
        return kotlin.math.atan2(h2 - h1, 2f * step)
    }

    fun isInSlipperyZone(x: Float, z: Float): Boolean {
        for (sz in slipperyZones) {
            val dx = x - sz.x
            val dz = z - sz.z
            if (dx * dx + dz * dz <= sz.radius * sz.radius) return true
        }
        return false
    }

    fun isOnSpeedBump(x: Float, z: Float): Boolean {
        for (b in speedBumps) {
            val halfW = if (b.isHorizontal) b.width * 0.5f else 0.7f
            val halfD = if (b.isHorizontal) 0.7f else b.width * 0.5f
            if (abs(x - b.x) <= halfW && abs(z - b.z) <= halfD) return true
        }
        return false
    }
}

object WorldBuilder {

    fun build(worldType: WorldType): WorldData = when (worldType) {
        WorldType.SCHOOL_YARD -> buildSchoolYard()
        WorldType.OPEN_CITY -> buildOpenCity()
        WorldType.MOTORWAY -> buildMotorway()
        WorldType.MOUNTAIN_HARSH -> buildMountainHarsh()
    }

    private fun buildSchoolYard(): WorldData {
        val roads = listOf(
            RoadSegment(0f, 20f, 0f, -120f, width = 14f, speedLimitKmh = 45f),
            RoadSegment(-70f, -84f, 65f, -84f, width = 12f, speedLimitKmh = 35f),
            RoadSegment(28f, -20f, 28f, -110f, width = 11f, speedLimitKmh = 30f),
            RoadSegment(49f, -25f, 49f, -95f, width = 12f, speedLimitKmh = 30f),
            RoadSegment(-46f, -6f, -46f, -72f, width = 10f, speedLimitKmh = 30f),
            RoadSegment(-62f, -18f, -12f, -18f, width = 14f, speedLimitKmh = 25f)
        )

        val cones = mutableListOf<ConeProp>()
        val slalomOffsets = listOf(-2.4f, 2.4f, -2.4f, 2.4f, -2.4f, 2.4f)
        slalomOffsets.forEachIndexed { i, offset ->
            cones.add(ConeProp(28f + offset, -34f - i * 10f))
        }
        for (a in 0 until 8) {
            val ang = a * (Math.PI * 2.0 / 8.0)
            cones.add(ConeProp((47f + 4.8f * cos(ang)).toFloat(), (-74f + 4.8f * sin(ang)).toFloat()))
        }

        val parkingBays = listOf(
            ParkingBayNode(-26f, -18f, length = 6.5f, width = 3.6f, targetHeadingRad = 0f, isParallel = false),
            ParkingBayNode(-32f, -18f, length = 6.5f, width = 3.6f, targetHeadingRad = 0f, isParallel = false),
            // Parallel curb parking bay between two parked cars at x=53.2f, z=-58f
            ParkingBayNode(53.2f, -58f, length = 7.4f, width = 3.2f, targetHeadingRad = 0f, isParallel = true)
        )

        val parkedCars = listOf(
            // Framing the parallel parking bay at (53.2, -58)
            ParkedCarObstacle(53.2f, -49.5f, 0f, 0.78f, 0.24f, 0.24f),
            ParkedCarObstacle(53.2f, -66.5f, 0f, 0.22f, 0.45f, 0.76f),
            // Framing perpendicular bays at (-26, -18)
            ParkedCarObstacle(-21.5f, -18f, 0f, 0.85f, 0.72f, 0.20f)
        )

        val stopSigns = listOf(
            StopSignNode(x = -3.5f, z = -75f, facingDirX = 0f, facingDirZ = -1f)
        )

        val hills = listOf(
            HillZone(minX = -52f, maxX = -40f, startZ = -18f, peakZ = -35f, endZ = -56f, peakHeight = 3.6f)
        )

        val buildings = listOf(
            BuildingBox(-18f, 6f, 16f, 12f, 6.5f, 0.24f, 0.30f, 0.40f),
            BuildingBox(68f, -45f, 14f, 40f, 9f, 0.28f, 0.32f, 0.38f),
            BuildingBox(-80f, -55f, 14f, 55f, 8f, 0.26f, 0.29f, 0.35f)
        )

        val signs = listOf(
            SignProp(-8.2f, -75f, 0f, SignType.STOP),
            SignProp(-8.2f, -30f, 0f, SignType.SPEED_30),
            SignProp(35f, -30f, 0f, SignType.SPEED_30)
        )

        val trees = listOf(
            TreeProp(-14f, -28f, 1.1f), TreeProp(-14f, -52f, 1.0f),
            TreeProp(12f, -28f, 1.2f), TreeProp(12f, -52f, 1.0f),
            TreeProp(60f, -20f, 1.1f), TreeProp(-64f, -96f, 1.2f)
        )

        val lamps = listOf(
            LampProp(-8f, -15f, 0f), LampProp(-8f, -45f, 0f),
            LampProp(8f, -45f, 3.14f), LampProp(35f, -60f, 3.14f)
        )

        val aiCars = mutableListOf(
            AiVehicle(
                id = 1, x = -50f, z = -80.5f, headingRad = (Math.PI / 2).toFloat(),
                speedMs = 6f, targetCruiseKmh = 28f, isHeavyTruck = false,
                bodyR = 0.78f, bodyG = 0.78f, bodyB = 0.82f,
                route = listOf(
                    Waypoint(-55f, -80.5f, 28f),
                    Waypoint(45f, -80.5f, 28f),
                    Waypoint(45f, -87.5f, 28f),
                    Waypoint(-55f, -87.5f, 28f)
                )
            )
        )

        return WorldData(
            worldType = WorldType.SCHOOL_YARD,
            spawnX = -3.5f,
            spawnZ = 10f,
            spawnHeadingRad = 0f,
            roads = roads,
            roundabouts = listOf(RoundaboutNode(47f, -74f, innerRadius = 4.2f, outerRadius = 10.5f)),
            trafficLights = emptyList(),
            stopSigns = stopSigns,
            zebraCrossings = listOf(ZebraCrossingNode(0f, -68f, 14f, isHorizontal = true)),
            speedBumps = listOf(SpeedBumpNode(0f, -38f, 14f, isHorizontal = true)),
            parkingBays = parkingBays,
            parkedCars = parkedCars,
            buildings = buildings,
            trees = trees,
            lamps = lamps,
            cones = cones,
            signs = signs,
            hills = hills,
            slipperyZones = emptyList(),
            aiVehicles = aiCars,
            pedestrians = mutableListOf(
                Pedestrian(1, -10f, -68f, -10f, -68f, 10f, -68f, isCrossingRoad = true)
            ),
            hazardBoxes = emptyList()
        )
    }

    private fun buildOpenCity(): WorldData {
        val roads = listOf(
            RoadSegment(0f, 30f, 0f, -180f, width = 14f, speedLimitKmh = 50f, hasNoParkingZone = true),
            RoadSegment(75f, 20f, 75f, -175f, width = 15f, speedLimitKmh = 45f),
            RoadSegment(-85f, 10f, -85f, -165f, width = 15f, speedLimitKmh = 40f),
            RoadSegment(-105f, -90f, 95f, -90f, width = 14f, speedLimitKmh = 50f),
            RoadSegment(-105f, -150f, 95f, -150f, width = 14f, speedLimitKmh = 50f),
            RoadSegment(-105f, -20f, 95f, -20f, width = 12f, speedLimitKmh = 40f, isOneWay = true)
        )

        val roundabouts = listOf(
            RoundaboutNode(centerX = -42f, centerZ = -90f, innerRadius = 6.5f, outerRadius = 15.5f)
        )

        val lights = listOf(
            TrafficLightNode("tl_main_south", -8.5f, -76f, -3.5f, -78f, 0f, -1f, 0f),
            TrafficLightNode("tl_main_north", 8.5f, -104f, 3.5f, -102f, 0f, 1f, 0f),
            TrafficLightNode("tl_east_west", 14f, -98f, 12f, -93.5f, -1f, 0f, 10f),
            TrafficLightNode("tl_upper_ns", -8.5f, -138f, -3.5f, -140f, 0f, -1f, 6f)
        )

        val zebras = listOf(
            ZebraCrossingNode(0f, -66f, 14f, isHorizontal = true),
            ZebraCrossingNode(75f, -138f, 14f, isHorizontal = true),
            ZebraCrossingNode(-16f, -90f, 14f, isHorizontal = false)
        )

        val bumps = listOf(
            SpeedBumpNode(0f, -118f, 14f, isHorizontal = true),
            SpeedBumpNode(75f, -64f, 15f, isHorizontal = true)
        )

        val parkingBays = listOf(
            ParkingBayNode(-90.5f, -48f, length = 7.4f, width = 3.2f, targetHeadingRad = 0f, isParallel = true),
            ParkingBayNode(80.5f, -40f, length = 7.4f, width = 3.2f, targetHeadingRad = Math.PI.toFloat(), isParallel = true)
        )

        val parkedCars = listOf(
            // Framing west city parallel bay (-90.5, -48)
            ParkedCarObstacle(-90.5f, -39.5f, 0f, 0.25f, 0.52f, 0.78f),
            ParkedCarObstacle(-90.5f, -56.5f, 0f, 0.85f, 0.85f, 0.88f),
            // Framing commercial street parallel bay (80.5, -40)
            ParkedCarObstacle(80.5f, -31.5f, Math.PI.toFloat(), 0.76f, 0.24f, 0.24f),
            ParkedCarObstacle(80.5f, -48.5f, Math.PI.toFloat(), 0.26f, 0.58f, 0.42f)
        )

        val buildings = listOf(
            BuildingBox(-24f, -48f, 24f, 34f, 16f, 0.25f, 0.30f, 0.38f),
            BuildingBox(26f, -48f, 28f, 36f, 22f, 0.30f, 0.34f, 0.42f),
            BuildingBox(46f, -52f, 20f, 32f, 14f, 0.36f, 0.28f, 0.26f),
            BuildingBox(24f, -120f, 26f, 34f, 26f, 0.20f, 0.26f, 0.36f),
            BuildingBox(50f, -120f, 22f, 34f, 18f, 0.29f, 0.31f, 0.37f),
            BuildingBox(-24f, -120f, 24f, 34f, 19f, 0.27f, 0.30f, 0.36f),
            BuildingBox(-66f, -120f, 20f, 34f, 15f, 0.33f, 0.29f, 0.28f),
            BuildingBox(100f, -70f, 22f, 60f, 24f, 0.24f, 0.28f, 0.34f),
            BuildingBox(-110f, -75f, 22f, 70f, 20f, 0.26f, 0.31f, 0.36f)
        )

        val signs = listOf(
            SignProp(-8.5f, -35f, 0f, SignType.SPEED_50),
            SignProp(-22f, -82f, 1.57f, SignType.ROUNDABOUT),
            SignProp(-56f, -98f, -1.57f, SignType.GIVE_WAY),
            SignProp(8.5f, -128f, 3.14f, SignType.SPEED_50),
            SignProp(66f, -75f, 0f, SignType.NO_PARKING)
        )

        val trees = listOf(
            TreeProp(-11f, -32f, 1.2f), TreeProp(-11f, -54f, 1.0f),
            TreeProp(11f, -32f, 1.1f), TreeProp(11f, -58f, 1.3f),
            TreeProp(63f, -45f, 1.2f), TreeProp(63f, -108f, 1.1f),
            TreeProp(-60f, -55f, 1.2f), TreeProp(-60f, -110f, 1.1f),
            TreeProp(16f, -162f, 1.3f), TreeProp(-16f, -162f, 1.2f)
        )

        val lamps = listOf(
            LampProp(-8f, -28f, 0f), LampProp(-8f, -60f, 0f), LampProp(-8f, -116f, 0f),
            LampProp(8f, -44f, 3.14f), LampProp(8f, -124f, 3.14f),
            LampProp(66f, -40f, 0f), LampProp(66f, -115f, 0f),
            LampProp(-76f, -50f, 0f), LampProp(-76f, -125f, 0f)
        )

        val aiCars = mutableListOf(
            AiVehicle(
                id = 1, x = -3.5f, z = -35f, headingRad = 0f,
                speedMs = 9f, targetCruiseKmh = 38f, isHeavyTruck = false,
                bodyR = 0.85f, bodyG = 0.25f, bodyB = 0.22f,
                route = listOf(
                    Waypoint(-3.5f, -153.5f, 38f),
                    Waypoint(71.5f, -153.5f, 38f),
                    Waypoint(71.5f, -146.5f, 35f),
                    Waypoint(3.5f, -146.5f, 38f),
                    Waypoint(3.5f, -23.5f, 38f),
                    Waypoint(-3.5f, -23.5f, 30f)
                )
            ),
            AiVehicle(
                id = 2, x = 78.5f, z = -120f, headingRad = Math.PI.toFloat(),
                speedMs = 8f, targetCruiseKmh = 36f, isHeavyTruck = false,
                bodyR = 0.20f, bodyG = 0.56f, bodyB = 0.86f,
                route = listOf(
                    Waypoint(78.5f, -86.5f, 36f),
                    Waypoint(-26f, -86.5f, 32f),
                    Waypoint(-42f, -101f, 24f),
                    Waypoint(-53f, -90f, 24f),
                    Waypoint(-42f, -79f, 24f),
                    Waypoint(-31f, -93.5f, 26f),
                    Waypoint(78.5f, -93.5f, 36f)
                )
            ),
            AiVehicle(
                id = 3, x = -88.5f, z = -60f, headingRad = 0f,
                speedMs = 8f, targetCruiseKmh = 34f, isHeavyTruck = true,
                bodyR = 0.90f, bodyG = 0.65f, bodyB = 0.16f,
                route = listOf(
                    Waypoint(-88.5f, -153.5f, 34f),
                    Waypoint(-3.5f, -153.5f, 34f),
                    Waypoint(-3.5f, -86.5f, 32f),
                    Waypoint(-81.5f, -86.5f, 32f),
                    Waypoint(-81.5f, -23.5f, 30f),
                    Waypoint(-88.5f, -23.5f, 30f)
                )
            )
        )

        val pedestrians = mutableListOf(
            Pedestrian(1, -10f, -66f, -10f, -66f, 10f, -66f, isCrossingRoad = true),
            Pedestrian(2, 65f, -138f, 65f, -138f, 85f, -138f, isCrossingRoad = true),
            Pedestrian(3, -10f, -35f, -10f, -35f, -10f, -58f, isCrossingRoad = false),
            Pedestrian(4, 10f, -108f, 10f, -108f, 10f, -132f, isCrossingRoad = false)
        )

        return WorldData(
            worldType = WorldType.OPEN_CITY,
            spawnX = -3.5f,
            spawnZ = 14f,
            spawnHeadingRad = 0f,
            roads = roads,
            roundabouts = roundabouts,
            trafficLights = lights,
            stopSigns = listOf(StopSignNode(71.5f, -82f, 0f, -1f)),
            zebraCrossings = zebras,
            speedBumps = bumps,
            parkingBays = parkingBays,
            parkedCars = parkedCars,
            buildings = buildings,
            trees = trees,
            lamps = lamps,
            cones = mutableListOf(),
            signs = signs,
            hills = emptyList(),
            slipperyZones = emptyList(),
            aiVehicles = aiCars,
            pedestrians = pedestrians,
            hazardBoxes = emptyList()
        )
    }

    private fun buildMotorway(): WorldData {
        val roads = listOf(
            RoadSegment(0f, 30f, 0f, -460f, width = 20f, speedLimitKmh = 112f),
            RoadSegment(-14f, 20f, -10f, -110f, width = 8f, speedLimitKmh = 90f, isOneWay = true),
            RoadSegment(-14f, -360f, -18f, -445f, width = 8f, speedLimitKmh = 60f, isOneWay = true)
        )

        val parkingBays = listOf(
            ParkingBayNode(-18f, -420f, length = 8f, width = 4.5f, targetHeadingRad = 0f, isParallel = false)
        )

        val signs = listOf(
            SignProp(-19f, -40f, 0f, SignType.SPEED_70),
            SignProp(-12f, -160f, 0f, SignType.SPEED_70),
            SignProp(-12f, -280f, 0f, SignType.SPEED_70),
            SignProp(-22f, -390f, 0f, SignType.SPEED_50)
        )

        val trees = (-420..0 step 35).flatMap { z ->
            listOf(TreeProp(-22f, z.toFloat(), 1.3f), TreeProp(18f, z.toFloat(), 1.4f))
        }

        val lamps = (-430..0 step 40).flatMap { z ->
            listOf(LampProp(-11.5f, z.toFloat(), 0f), LampProp(11.5f, z.toFloat(), 3.14f))
        }

        val aiCars = mutableListOf(
            AiVehicle(
                id = 1, x = -6f, z = -155f, headingRad = 0f,
                speedMs = 19f, targetCruiseKmh = 72f, isHeavyTruck = true,
                bodyR = 0.82f, bodyG = 0.84f, bodyB = 0.88f,
                route = listOf(Waypoint(-6f, -430f, 72f), Waypoint(-6f, -30f, 72f))
            ),
            AiVehicle(
                id = 2, x = 0f, z = -220f, headingRad = 0f,
                speedMs = 25f, targetCruiseKmh = 95f, isHeavyTruck = false,
                bodyR = 0.16f, bodyG = 0.45f, bodyB = 0.78f,
                route = listOf(Waypoint(0f, -430f, 95f), Waypoint(0f, -20f, 95f))
            ),
            AiVehicle(
                id = 3, x = 6f, z = -95f, headingRad = 0f,
                speedMs = 29f, targetCruiseKmh = 108f, isHeavyTruck = false,
                bodyR = 0.75f, bodyG = 0.22f, bodyB = 0.25f,
                route = listOf(Waypoint(6f, -430f, 108f), Waypoint(6f, -20f, 108f))
            )
        )

        return WorldData(
            worldType = WorldType.MOTORWAY,
            spawnX = -14f,
            spawnZ = 10f,
            spawnHeadingRad = 0f,
            roads = roads,
            roundabouts = emptyList(),
            trafficLights = emptyList(),
            stopSigns = emptyList(),
            zebraCrossings = emptyList(),
            speedBumps = emptyList(),
            parkingBays = parkingBays,
            parkedCars = emptyList(),
            buildings = listOf(
                BuildingBox(-32f, -420f, 16f, 22f, 9f, 0.26f, 0.30f, 0.38f)
            ),
            trees = trees,
            lamps = lamps,
            cones = mutableListOf(),
            signs = signs,
            hills = emptyList(),
            slipperyZones = emptyList(),
            aiVehicles = aiCars,
            pedestrians = mutableListOf(),
            hazardBoxes = emptyList()
        )
    }

    private fun buildMountainHarsh(): WorldData {
        val roads = listOf(
            RoadSegment(0f, 20f, 28f, -110f, width = 9.5f, speedLimitKmh = 40f),
            RoadSegment(28f, -110f, -16f, -215f, width = 9.5f, speedLimitKmh = 40f),
            RoadSegment(-16f, -215f, 12f, -320f, width = 9.5f, speedLimitKmh = 40f)
        )

        val hills = listOf(
            HillZone(minX = -45f, maxX = 50f, startZ = -30f, peakZ = -180f, endZ = -335f, peakHeight = 8.5f)
        )

        val slipperyZones = listOf(
            SlipperyZone(12f, -165f, radius = 18f),
            SlipperyZone(-4f, -245f, radius = 16f)
        )

        val cones = mutableListOf(
            ConeProp(-18.5f, -198f), ConeProp(-16.5f, -200f), ConeProp(-14.5f, -202f)
        )

        val hazards = listOf(
            BuildingBox(-18.5f, -203f, 2.6f, 2.2f, 1.4f, 0.85f, 0.42f, 0.12f)
        )

        val parkingBays = listOf(
            ParkingBayNode(12f, -310f, length = 7.5f, width = 4.2f, targetHeadingRad = 0f, isParallel = false)
        )

        val trees = (-310..0 step 28).flatMap { z ->
            listOf(TreeProp(-38f, z.toFloat(), 1.4f), TreeProp(42f, z.toFloat(), 1.3f))
        }

        val signs = listOf(
            SignProp(-6f, -22f, 0f, SignType.SPEED_30),
            SignProp(20f, -118f, -0.4f, SignType.GIVE_WAY)
        )

        val aiCars = mutableListOf(
            AiVehicle(
                id = 1, x = 10f, z = -270f, headingRad = Math.PI.toFloat(),
                speedMs = 8f, targetCruiseKmh = 30f, isHeavyTruck = false,
                bodyR = 0.25f, bodyG = 0.65f, bodyB = 0.55f,
                route = listOf(
                    Waypoint(-13f, -215f, 30f),
                    Waypoint(31f, -110f, 30f),
                    Waypoint(3f, -10f, 30f),
                    Waypoint(-3f, -10f, 30f),
                    Waypoint(25f, -110f, 30f),
                    Waypoint(-19f, -215f, 30f),
                    Waypoint(9f, -305f, 30f)
                )
            )
        )

        return WorldData(
            worldType = WorldType.MOUNTAIN_HARSH,
            spawnX = -2.5f,
            spawnZ = 10f,
            spawnHeadingRad = 0f,
            roads = roads,
            roundabouts = emptyList(),
            trafficLights = emptyList(),
            stopSigns = emptyList(),
            zebraCrossings = emptyList(),
            speedBumps = emptyList(),
            parkingBays = parkingBays,
            parkedCars = emptyList(),
            buildings = emptyList(),
            trees = trees,
            lamps = listOf(LampProp(12f, -305f, 0f)),
            cones = cones,
            signs = signs,
            hills = hills,
            slipperyZones = slipperyZones,
            aiVehicles = aiCars,
            pedestrians = mutableListOf(),
            hazardBoxes = hazards
        )
    }
}
