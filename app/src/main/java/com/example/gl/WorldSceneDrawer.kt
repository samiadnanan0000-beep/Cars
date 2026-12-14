package com.example.gl

import com.example.domain.GraphicsQuality
import com.example.domain.LessonStepSpec
import com.example.domain.WeatherType
import com.example.simulation.LightPhase
import com.example.simulation.SignType
import com.example.simulation.WorldData
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class WorldSceneDrawer {

    private val rainDrops = FloatArray(220 * 3).apply {
        for (i in 0 until 220) {
            this[i * 3] = ((i * 37 % 100) / 100f - 0.5f) * 38f
            this[i * 3 + 1] = ((i * 53 % 100) / 100f) * 16f
            this[i * 3 + 2] = ((i * 71 % 100) / 100f - 0.5f) * 44f
        }
    }
    private var rainTime = 0f

    fun drawWorld(
        draw: GlDrawHelper,
        world: WorldData,
        activeStep: LessonStepSpec?,
        isNight: Boolean,
        weather: WeatherType,
        quality: GraphicsQuality,
        camX: Float,
        camZ: Float,
        playerX: Float,
        playerZ: Float,
        dt: Float
    ) {
        val maxDistSq = when (quality) {
            GraphicsQuality.LOW -> 150f * 150f
            GraphicsQuality.MEDIUM -> 240f * 240f
            GraphicsQuality.HIGH -> 350f * 350f
        }

        // Ground terrain base
        draw.drawBox(
            x = playerX, y = -0.18f, z = playerZ,
            sx = 700f, sy = 0.2f, sz = 700f,
            r = 0.14f, g = 0.26f, b = 0.15f
        )

        // Hills / Ramps
        for (hill in world.hills) {
            val midX = (hill.minX + hill.maxX) * 0.5f
            val w = hill.maxX - hill.minX
            val upLen = hill.startZ - hill.peakZ
            val upAngle = atan2(hill.peakHeight, upLen) * 180f / PI.toFloat()
            val upHyp = sqrt(upLen * upLen + hill.peakHeight * hill.peakHeight)
            draw.drawBox(
                x = midX, y = hill.peakHeight * 0.5f - 0.08f, z = (hill.startZ + hill.peakZ) * 0.5f,
                sx = w, sy = 0.25f, sz = upHyp,
                rotXDeg = upAngle,
                r = 0.20f, g = 0.22f, b = 0.25f
            )
            val downLen = hill.peakZ - hill.endZ
            val downAngle = -atan2(hill.peakHeight, downLen) * 180f / PI.toFloat()
            val downHyp = sqrt(downLen * downLen + hill.peakHeight * hill.peakHeight)
            draw.drawBox(
                x = midX, y = hill.peakHeight * 0.5f - 0.08f, z = (hill.peakZ + hill.endZ) * 0.5f,
                sx = w, sy = 0.25f, sz = downHyp,
                rotXDeg = downAngle,
                r = 0.20f, g = 0.22f, b = 0.25f
            )
        }

        // Roads + UK dashed lane dividers + sidewalks + double yellow no-parking curbs
        for (road in world.roads) {
            val dx = road.x2 - road.x1
            val dz = road.z2 - road.z1
            val len = sqrt(dx * dx + dz * dz)
            if (len < 0.5f) continue
            val cx = (road.x1 + road.x2) * 0.5f
            val cz = (road.z1 + road.z2) * 0.5f
            val rotY = atan2(dx, -dz) * 180f / PI.toFloat()
            val h = world.terrainHeight(cx, cz)

            // Asphalt deck
            draw.drawBox(
                x = cx, y = h - 0.04f, z = cz,
                sx = road.width, sy = 0.10f, sz = len,
                rotYDeg = rotY,
                r = 0.18f, g = 0.19f, b = 0.22f
            )

            // Sidewalks on both sides
            val normX = -dz / len
            val normZ = dx / len
            val swOffset = road.width * 0.5f + 1.25f
            draw.drawBox(
                x = cx + normX * swOffset, y = h + 0.05f, z = cz + normZ * swOffset,
                sx = 2.5f, sy = 0.16f, sz = len,
                rotYDeg = rotY,
                r = 0.42f, g = 0.44f, b = 0.47f
            )
            draw.drawBox(
                x = cx - normX * swOffset, y = h + 0.05f, z = cz - normZ * swOffset,
                sx = 2.5f, sy = 0.16f, sz = len,
                rotYDeg = rotY,
                r = 0.42f, g = 0.44f, b = 0.47f
            )

            // Double yellow lines if no-parking zone
            if (road.hasNoParkingZone) {
                val edge = road.width * 0.5f - 0.35f
                draw.drawBox(
                    x = cx + normX * edge, y = h + 0.02f, z = cz + normZ * edge,
                    sx = 0.18f, sy = 0.02f, sz = len,
                    rotYDeg = rotY,
                    r = 0.92f, g = 0.74f, b = 0.10f
                )
                draw.drawBox(
                    x = cx - normX * edge, y = h + 0.02f, z = cz - normZ * edge,
                    sx = 0.18f, sy = 0.02f, sz = len,
                    rotYDeg = rotY,
                    r = 0.92f, g = 0.74f, b = 0.10f
                )
            }

            // Center dashed white markings
            val dashCount = (len / 7.5f).toInt().coerceAtLeast(1)
            for (i in 0 until dashCount) {
                val t = (i + 0.5f) / dashCount
                val mx = road.x1 + dx * t
                val mz = road.z1 + dz * t
                val mh = world.terrainHeight(mx, mz)
                if (distSq(mx, mz, camX, camZ) < maxDistSq) {
                    draw.drawBox(
                        x = mx, y = mh + 0.02f, z = mz,
                        sx = 0.22f, sy = 0.02f, sz = 3.2f,
                        rotYDeg = rotY,
                        r = 0.92f, g = 0.92f, b = 0.92f
                    )
                }
            }
        }

        // Roundabouts
        for (rb in world.roundabouts) {
            draw.drawMesh(
                draw.cylinder,
                rb.centerX, 0.01f, rb.centerZ,
                rb.outerRadius * 2f, 0.08f, rb.outerRadius * 2f,
                r = 0.18f, g = 0.19f, b = 0.22f
            )
            draw.drawMesh(
                draw.cylinder,
                rb.centerX, 0.28f, rb.centerZ,
                rb.innerRadius * 2f, 0.55f, rb.innerRadius * 2f,
                r = 0.22f, g = 0.48f, b = 0.24f
            )
        }

        // Slippery patches
        for (sz in world.slipperyZones) {
            val h = world.terrainHeight(sz.x, sz.z)
            draw.drawMesh(
                draw.cylinder,
                sz.x, h + 0.025f, sz.z,
                sz.radius * 1.4f, 0.02f, sz.radius * 1.4f,
                r = 0.12f, g = 0.24f, b = 0.34f
            )
        }

        // Zebra Crossings
        for (z in world.zebraCrossings) {
            val h = world.terrainHeight(z.x, z.z)
            for (s in -5..5 step 2) {
                val ox = if (z.isHorizontal) s * 1.0f else 0f
                val oz = if (z.isHorizontal) 0f else s * 1.0f
                draw.drawBox(
                    x = z.x + ox, y = h + 0.03f, z = z.z + oz,
                    sx = if (z.isHorizontal) 0.85f else 3.2f,
                    sy = 0.02f,
                    sz = if (z.isHorizontal) 3.2f else 0.85f,
                    r = 0.94f, g = 0.94f, b = 0.94f
                )
            }
        }

        // Speed Bumps
        for (b in world.speedBumps) {
            val h = world.terrainHeight(b.x, b.z)
            draw.drawBox(
                x = b.x, y = h + 0.08f, z = b.z,
                sx = if (b.isHorizontal) b.width else 0.9f,
                sy = 0.14f,
                sz = if (b.isHorizontal) 0.9f else b.width,
                r = 0.92f, g = 0.68f, b = 0.10f
            )
        }

        // Parking Bays
        for (bay in world.parkingBays) {
            val h = world.terrainHeight(bay.x, bay.z)
            draw.drawBox(
                x = bay.x, y = h + 0.02f, z = bay.z,
                sx = bay.width, sy = 0.02f, sz = bay.length,
                rotYDeg = bay.targetHeadingRad * 180f / PI.toFloat(),
                r = 0.16f, g = 0.35f, b = 0.45f
            )
            // Corner white border markers
            draw.drawBox(
                x = bay.x - bay.width * 0.48f, y = h + 0.035f, z = bay.z,
                sx = 0.14f, sy = 0.02f, sz = bay.length,
                r = 0.95f, g = 0.95f, b = 0.95f
            )
            draw.drawBox(
                x = bay.x + bay.width * 0.48f, y = h + 0.035f, z = bay.z,
                sx = 0.14f, sy = 0.02f, sz = bay.length,
                r = 0.95f, g = 0.95f, b = 0.95f
            )
        }

        // Active Objective Checkpoint Beacon
        if (activeStep != null && (activeStep.targetX != 0f || activeStep.targetZ != 0f)) {
            val tx = activeStep.targetX
            val tz = activeStep.targetZ
            val th = world.terrainHeight(tx, tz)
            draw.drawMesh(
                draw.cylinder,
                tx, th + 0.05f, tz,
                activeStep.radiusM * 1.15f, 0.06f, activeStep.radiusM * 1.15f,
                r = 0.1f, g = 0.85f, b = 0.55f,
                emissiveR = 0.08f, emissiveG = 0.55f, emissiveB = 0.32f
            )
            // Translucent-style vertical guide pylon above checkpoint
            draw.drawMesh(
                draw.cylinder,
                tx, th + 4.5f, tz,
                0.5f, 9.0f, 0.5f,
                r = 0.1f, g = 0.9f, b = 0.6f,
                emissiveR = 0.1f, emissiveG = 0.65f, emissiveB = 0.4f
            )
        }

        // Traffic Lights
        for (tl in world.trafficLights) {
            if (distSq(tl.x, tl.z, camX, camZ) > maxDistSq) continue
            // Stop line on road
            draw.drawBox(
                x = tl.stopLineX, y = 0.03f, z = tl.stopLineZ,
                sx = if (kotlin.math.abs(tl.facingDirZ) > 0.5f) 5.5f else 0.4f,
                sy = 0.02f,
                sz = if (kotlin.math.abs(tl.facingDirZ) > 0.5f) 0.4f else 5.5f,
                r = 0.95f, g = 0.95f, b = 0.95f
            )
            // Pole + housing
            draw.drawBox(tl.x, 2.3f, tl.z, 0.22f, 4.6f, 0.22f, r = 0.25f, g = 0.28f, b = 0.32f)
            draw.drawBox(tl.x, 4.2f, tl.z, 0.65f, 1.55f, 0.55f, r = 0.12f, g = 0.12f, b = 0.14f)

            val redOn = tl.currentPhase == LightPhase.RED || tl.currentPhase == LightPhase.RED_AMBER
            val amberOn = tl.currentPhase == LightPhase.AMBER || tl.currentPhase == LightPhase.RED_AMBER
            val greenOn = tl.currentPhase == LightPhase.GREEN

            draw.drawBox(
                tl.x, 4.65f, tl.z, 0.36f, 0.32f, 0.62f,
                r = if (redOn) 1f else 0.25f, g = 0.05f, b = 0.05f,
                emissiveR = if (redOn) 1.0f else 0f, emissiveG = 0f, emissiveB = 0f
            )
            draw.drawBox(
                tl.x, 4.2f, tl.z, 0.36f, 0.32f, 0.62f,
                r = if (amberOn) 1f else 0.28f, g = if (amberOn) 0.72f else 0.18f, b = 0.02f,
                emissiveR = if (amberOn) 0.95f else 0f, emissiveG = if (amberOn) 0.6f else 0f, emissiveB = 0f
            )
            draw.drawBox(
                tl.x, 3.75f, tl.z, 0.36f, 0.32f, 0.62f,
                r = 0.05f, g = if (greenOn) 1f else 0.22f, b = 0.12f,
                emissiveR = 0f, emissiveG = if (greenOn) 0.95f else 0f, emissiveB = if (greenOn) 0.35f else 0f
            )
        }

        // STOP lines
        for (stop in world.stopSigns) {
            draw.drawBox(stop.x, 0.03f, stop.z, 5.2f, 0.02f, 0.45f, r = 0.95f, g = 0.95f, b = 0.95f)
        }

        // UK Traffic Signs
        for (s in world.signs) {
            if (distSq(s.x, s.z, camX, camZ) > maxDistSq) continue
            val h = world.terrainHeight(s.x, s.z)
            draw.drawBox(s.x, h + 1.4f, s.z, 0.12f, 2.8f, 0.12f, r = 0.55f, g = 0.58f, b = 0.62f)
            val (sr, sg, sb) = when (s.type) {
                SignType.STOP -> Triple(0.88f, 0.12f, 0.12f)
                SignType.GIVE_WAY -> Triple(0.95f, 0.95f, 0.95f)
                SignType.NO_PARKING -> Triple(0.12f, 0.32f, 0.78f)
                SignType.ROUNDABOUT -> Triple(0.15f, 0.45f, 0.85f)
                else -> Triple(0.92f, 0.20f, 0.20f)
            }
            draw.drawBox(
                s.x, h + 2.75f, s.z, 0.95f, 0.95f, 0.10f,
                rotYDeg = s.rotY * 180f / PI.toFloat(),
                r = sr, g = sg, b = sb
            )
        }

        // Buildings (with glowing windows at night)
        for (b in world.buildings) {
            if (distSq(b.x, b.z, camX, camZ) > maxDistSq) continue
            draw.drawBox(b.x, b.h * 0.5f, b.z, b.w, b.h, b.d, r = b.r, g = b.g, b = b.b)
            if (isNight && quality != GraphicsQuality.LOW) {
                draw.drawBox(
                    b.x, b.h * 0.6f, b.z, b.w + 0.15f, b.h * 0.12f, b.d + 0.15f,
                    r = 0.95f, g = 0.82f, b = 0.45f,
                    emissiveR = 0.55f, emissiveG = 0.45f, emissiveB = 0.22f
                )
            }
        }

        // Hazard Barriers
        for (hz in world.hazardBoxes) {
            val h = world.terrainHeight(hz.x, hz.z)
            draw.drawBox(
                hz.x, h + hz.h * 0.5f, hz.z, hz.w, hz.h, hz.d,
                r = hz.r, g = hz.g, b = hz.b,
                emissiveR = 0.35f, emissiveG = 0.15f, emissiveB = 0.0f
            )
        }

        // Trees
        for (t in world.trees) {
            if (distSq(t.x, t.z, camX, camZ) > maxDistSq) continue
            val h = world.terrainHeight(t.x, t.z)
            draw.drawMesh(draw.cylinder, t.x, h + 1.4f * t.scale, t.z, 0.45f * t.scale, 2.8f * t.scale, 0.45f * t.scale, r = 0.36f, g = 0.24f, b = 0.15f)
            draw.drawMesh(draw.cone, t.x, h + 3.8f * t.scale, t.z, 2.6f * t.scale, 3.4f * t.scale, 2.6f * t.scale, r = 0.14f, g = 0.44f, b = 0.18f)
        }

        // Street Lamps
        for (l in world.lamps) {
            if (distSq(l.x, l.z, camX, camZ) > maxDistSq) continue
            val h = world.terrainHeight(l.x, l.z)
            draw.drawBox(l.x, h + 2.8f, l.z, 0.18f, 5.6f, 0.18f, r = 0.45f, g = 0.48f, b = 0.52f)
            draw.drawBox(
                l.x, h + 5.5f, l.z, 0.8f, 0.2f, 0.4f,
                r = 0.95f, g = 0.90f, b = 0.72f,
                emissiveR = if (isNight) 0.95f else 0.1f,
                emissiveG = if (isNight) 0.85f else 0.1f,
                emissiveB = if (isNight) 0.55f else 0.1f
            )
        }

        // Traffic Cones
        for (c in world.cones) {
            if (distSq(c.x, c.z, camX, camZ) > maxDistSq) continue
            val h = world.terrainHeight(c.x, c.z)
            draw.drawMesh(
                draw.cone, c.x, h + if (c.knocked) 0.2f else 0.45f, c.z,
                0.55f, 0.9f, 0.55f,
                rotXDeg = if (c.knocked) 82f else 0f,
                r = 0.96f, g = 0.42f, b = 0.08f
            )
        }

        // Stationary Parked Cars (framing parallel & bay parking spots)
        for (pc in world.parkedCars) {
            if (distSq(pc.x, pc.z, camX, camZ) > maxDistSq) continue
            val h = world.terrainHeight(pc.x, pc.z)
            val rotY = -pc.headingRad * 180f / PI.toFloat()
            draw.drawBox(pc.x, h + 0.56f, pc.z, 1.82f, 0.68f, 4.25f, rotYDeg = rotY, r = pc.r, g = pc.g, b = pc.b)
            draw.drawBox(pc.x, h + 1.15f, pc.z, 1.60f, 0.56f, 2.25f, rotYDeg = rotY, r = 0.14f, g = 0.20f, b = 0.28f)
        }

        // AI Vehicles
        for (ai in world.aiVehicles) {
            if (distSq(ai.x, ai.z, camX, camZ) > maxDistSq) continue
            val h = world.terrainHeight(ai.x, ai.z)
            val rotY = -ai.headingRad * 180f / PI.toFloat()
            val len = if (ai.isHeavyTruck) 7.6f else 4.3f
            val wid = if (ai.isHeavyTruck) 2.35f else 1.84f
            val bodyH = if (ai.isHeavyTruck) 2.2f else 0.75f

            // Chassis
            draw.drawBox(ai.x, h + bodyH * 0.5f + 0.3f, ai.z, wid, bodyH, len, rotYDeg = rotY, r = ai.bodyR, g = ai.bodyG, b = ai.bodyB)
            // Cabin
            if (!ai.isHeavyTruck) {
                draw.drawBox(ai.x, h + 1.25f, ai.z, wid * 0.88f, 0.62f, len * 0.52f, rotYDeg = rotY, r = 0.15f, g = 0.22f, b = 0.30f)
            } else {
                val fx = sin(ai.headingRad) * (len * 0.32f)
                val fz = -cos(ai.headingRad) * (len * 0.32f)
                draw.drawBox(ai.x + fx, h + 1.55f, ai.z + fz, wid * 0.92f, 1.85f, 2.2f, rotYDeg = rotY, r = 0.22f, g = 0.30f, b = 0.42f)
            }

            // Headlights + Brake lights
            val fwdX = sin(ai.headingRad)
            val fwdZ = -cos(ai.headingRad)
            val rightX = cos(ai.headingRad)
            val rightZ = sin(ai.headingRad)
            for (side in listOf(-0.65f, 0.65f)) {
                // Headlight
                draw.drawBox(
                    ai.x + fwdX * (len * 0.49f) + rightX * side,
                    h + 0.65f,
                    ai.z + fwdZ * (len * 0.49f) + rightZ * side,
                    0.3f, 0.18f, 0.1f, rotYDeg = rotY,
                    r = 1f, g = 0.98f, b = 0.85f,
                    emissiveR = if (isNight) 0.95f else 0.35f,
                    emissiveG = if (isNight) 0.92f else 0.32f,
                    emissiveB = if (isNight) 0.75f else 0.20f
                )
                // Taillight / Brake light
                val br = if (ai.braking) 1.0f else 0.35f
                draw.drawBox(
                    ai.x - fwdX * (len * 0.49f) + rightX * side,
                    h + 0.68f,
                    ai.z - fwdZ * (len * 0.49f) + rightZ * side,
                    0.34f, 0.18f, 0.1f, rotYDeg = rotY,
                    r = 0.9f, g = 0.08f, b = 0.08f,
                    emissiveR = br, emissiveG = 0.02f, emissiveB = 0.02f
                )
            }
        }

        // Pedestrians with animated walk cycle
        for (ped in world.pedestrians) {
            if (distSq(ped.x, ped.z, camX, camZ) > maxDistSq) continue
            val h = world.terrainHeight(ped.x, ped.z)
            val legSwing = sin(ped.walkPhase) * 24f
            // Torso
            draw.drawBox(ped.x, h + 1.05f, ped.z, 0.44f, 0.65f, 0.26f, r = 0.18f, g = 0.56f, b = 0.82f)
            // Head
            draw.drawBox(ped.x, h + 1.56f, ped.z, 0.28f, 0.28f, 0.28f, r = 0.92f, g = 0.76f, b = 0.64f)
            // Legs
            draw.drawBox(ped.x - 0.11f, h + 0.4f, ped.z, 0.16f, 0.72f, 0.18f, rotXDeg = legSwing, r = 0.14f, g = 0.18f, b = 0.26f)
            draw.drawBox(ped.x + 0.11f, h + 0.4f, ped.z, 0.16f, 0.72f, 0.18f, rotXDeg = -legSwing, r = 0.14f, g = 0.18f, b = 0.26f)
        }

        // 3D Rain streaks
        if (weather == WeatherType.RAIN) {
            rainTime += dt
            val count = when (quality) {
                GraphicsQuality.LOW -> 70
                GraphicsQuality.MEDIUM -> 140
                GraphicsQuality.HIGH -> 220
            }
            for (i in 0 until count) {
                val rx = playerX + rainDrops[i * 3]
                val ry = ((rainDrops[i * 3 + 1] - rainTime * 24f) % 16f + 16f) % 16f
                val rz = playerZ + rainDrops[i * 3 + 2]
                draw.drawBox(rx, ry, rz, 0.03f, 0.75f, 0.03f, r = 0.72f, g = 0.84f, b = 0.98f, emissiveR = 0.15f, emissiveG = 0.20f, emissiveB = 0.28f)
            }
        }
    }

    private fun distSq(x1: Float, z1: Float, x2: Float, z2: Float): Float {
        val dx = x1 - x2
        val dz = z1 - z2
        return dx * dx + dz * dz
    }
}
