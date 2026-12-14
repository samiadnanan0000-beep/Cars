package com.example.gl

import android.opengl.Matrix
import com.example.domain.CameraAngle
import com.example.domain.GraphicsQuality
import com.example.domain.VehicleSpec
import com.example.simulation.DriverInputState
import com.example.simulation.VehiclePhysicsState
import kotlin.math.PI
import kotlin.math.sin

class CarAndCockpitDrawer {

    private val carMat = FloatArray(16)
    private val partMat = FloatArray(16)
    private val tmpMat = FloatArray(16)

    fun drawPlayerVehicle(
        draw: GlDrawHelper,
        spec: VehicleSpec,
        state: VehiclePhysicsState,
        input: DriverInputState,
        cameraAngle: CameraAngle,
        centerMirrorTexId: Int,
        leftMirrorTexId: Int,
        rightMirrorTexId: Int,
        quality: GraphicsQuality
    ) {
        Matrix.setIdentityM(carMat, 0)
        Matrix.translateM(carMat, 0, state.x, state.y + state.bumpOffsetY, state.z)
        Matrix.rotateM(carMat, 0, -state.headingRad * 180f / PI.toFloat(), 0f, 1f, 0f)
        Matrix.rotateM(carMat, 0, state.pitchRad * 180f / PI.toFloat(), 1f, 0f, 0f)
        Matrix.rotateM(carMat, 0, state.rollRad * 180f / PI.toFloat(), 0f, 0f, 1f)

        if (cameraAngle == CameraAngle.COCKPIT) {
            drawRightHandDriveCockpit(draw, spec, state, centerMirrorTexId, leftMirrorTexId, rightMirrorTexId, quality)
        } else {
            drawExteriorCar(draw, spec, state, input)
            if (cameraAngle == CameraAngle.REVERSE) {
                drawReverseGuidelines(draw, state)
            }
        }
    }

    fun drawShowroomCar(draw: GlDrawHelper, spec: VehicleSpec, turntableAngleDeg: Float) {
        Matrix.setIdentityM(carMat, 0)
        Matrix.rotateM(carMat, 0, turntableAngleDeg, 0f, 1f, 0f)
        drawExteriorCar(
            draw = draw,
            spec = spec,
            state = VehiclePhysicsState(headlightsOn = true),
            input = DriverInputState()
        )
    }

    private fun drawExteriorCar(
        draw: GlDrawHelper,
        spec: VehicleSpec,
        state: VehiclePhysicsState,
        input: DriverInputState
    ) {
        val w = spec.widthM
        val l = spec.lengthM
        val h = spec.heightM

        drawLocalBox(draw, 0f, 0.56f, 0f, w, h * 0.42f, l, r = spec.bodyR, g = spec.bodyG, b = spec.bodyB)
        drawLocalBox(draw, 0f, 0.72f, -l * 0.27f, w * 0.94f, 0.16f, l * 0.38f, rotX = 6f, r = spec.bodyR, g = spec.bodyG, b = spec.bodyB)
        drawLocalBox(draw, 0f, 1.08f, l * 0.04f, w * 0.86f, h * 0.42f, l * 0.52f, r = 0.12f, g = 0.18f, b = 0.25f)
        drawLocalBox(draw, 0f, 1.08f + h * 0.21f, l * 0.06f, w * 0.82f, 0.06f, l * 0.46f, r = spec.bodyR, g = spec.bodyG, b = spec.bodyB)

        if (spec.isDrivingSchoolCar) {
            drawLocalBox(draw, 0f, 1.08f + h * 0.28f, l * 0.06f, 0.65f, 0.22f, 0.24f, r = 0.95f, g = 0.95f, b = 0.95f, emR = 0.3f, emG = 0.3f, emB = 0.3f)
            drawLocalBox(draw, 0f, 1.08f + h * 0.29f, l * 0.06f, 0.22f, 0.18f, 0.26f, r = 0.92f, g = 0.15f, b = 0.15f, emR = 0.4f, emG = 0.05f, emB = 0.05f)
        }

        drawLocalBox(draw, -w * 0.54f, 0.92f, -l * 0.14f, 0.20f, 0.12f, 0.14f, r = spec.bodyR, g = spec.bodyG, b = spec.bodyB)
        drawLocalBox(draw, w * 0.54f, 0.92f, -l * 0.14f, 0.20f, 0.12f, 0.14f, r = spec.bodyR, g = spec.bodyG, b = spec.bodyB)

        val headEm = if (state.headlightsOn) 1.0f else 0.12f
        val brakeEm = if (input.brake > 0.05f || state.handbrakeOn) 1.0f else 0.28f
        val leftBlinkEm = if (state.leftIndicator && state.indicatorBlinkOn) 1.0f else 0f
        val rightBlinkEm = if (state.rightIndicator && state.indicatorBlinkOn) 1.0f else 0f

        drawLocalBox(draw, -w * 0.34f, 0.62f, -l * 0.50f, 0.34f, 0.16f, 0.08f, r = 1f, g = 0.98f, b = 0.86f, emR = headEm, emG = headEm, emB = headEm * 0.85f)
        drawLocalBox(draw, w * 0.34f, 0.62f, -l * 0.50f, 0.34f, 0.16f, 0.08f, r = 1f, g = 0.98f, b = 0.86f, emR = headEm, emG = headEm, emB = headEm * 0.85f)

        drawLocalBox(draw, -w * 0.34f, 0.68f, l * 0.50f, 0.36f, 0.18f, 0.08f, r = 0.95f, g = 0.08f, b = 0.08f, emR = brakeEm, emG = 0.02f, emB = 0.02f)
        drawLocalBox(draw, w * 0.34f, 0.68f, l * 0.50f, 0.36f, 0.18f, 0.08f, r = 0.95f, g = 0.08f, b = 0.08f, emR = brakeEm, emG = 0.02f, emB = 0.02f)

        drawLocalBox(draw, -w * 0.45f, 0.66f, l * 0.49f, 0.14f, 0.16f, 0.10f, r = 1f, g = 0.65f, b = 0f, emR = leftBlinkEm, emG = leftBlinkEm * 0.62f, emB = 0f)
        drawLocalBox(draw, w * 0.45f, 0.66f, l * 0.49f, 0.14f, 0.16f, 0.10f, r = 1f, g = 0.65f, b = 0f, emR = rightBlinkEm, emG = rightBlinkEm * 0.62f, emB = 0f)

        val wheelPositions = listOf(
            Triple(-w * 0.46f, -l * 0.31f, true),
            Triple(w * 0.46f, -l * 0.31f, true),
            Triple(-w * 0.46f, l * 0.31f, false),
            Triple(w * 0.46f, l * 0.31f, false)
        )
        val steerDeg = -state.steeringAngleRad * 180f / PI.toFloat()
        val spinDeg = state.wheelSpinRad * 180f / PI.toFloat()

        for ((wx, wz, isFront) in wheelPositions) {
            Matrix.setIdentityM(partMat, 0)
            Matrix.translateM(partMat, 0, wx, 0.34f, wz)
            if (isFront) Matrix.rotateM(partMat, 0, steerDeg, 0f, 1f, 0f)
            Matrix.rotateM(partMat, 0, 90f, 0f, 0f, 1f)
            Matrix.rotateM(partMat, 0, spinDeg, 0f, 1f, 0f)
            Matrix.scaleM(partMat, 0, 0.68f, 0.25f, 0.68f)
            Matrix.multiplyMM(tmpMat, 0, carMat, 0, partMat, 0)
            draw.drawWithModelMatrix(draw.wheel, tmpMat, 0.08f, 0.09f, 0.11f)
        }
    }

    private fun drawRightHandDriveCockpit(
        draw: GlDrawHelper,
        spec: VehicleSpec,
        state: VehiclePhysicsState,
        centerMirrorTexId: Int,
        leftMirrorTexId: Int,
        rightMirrorTexId: Int,
        quality: GraphicsQuality
    ) {
        val w = spec.widthM
        val l = spec.lengthM

        drawLocalBox(draw, 0f, 0.78f, -l * 0.34f, w * 0.90f, 0.12f, l * 0.35f, rotX = 4f, r = spec.bodyR, g = spec.bodyG, b = spec.bodyB)
        drawLocalBox(draw, 0f, 0.85f, -0.58f, w * 0.86f, 0.26f, 0.42f, r = 0.11f, g = 0.13f, b = 0.16f)
        drawLocalBox(draw, 0f, 0.62f, -0.35f, 0.24f, 0.35f, 0.72f, r = 0.13f, g = 0.15f, b = 0.18f)

        drawLocalBox(draw, -w * 0.45f, 0.75f, -0.15f, 0.08f, 0.55f, 1.3f, r = 0.12f, g = 0.14f, b = 0.17f)
        drawLocalBox(draw, w * 0.45f, 0.75f, -0.15f, 0.08f, 0.55f, 1.3f, r = 0.12f, g = 0.14f, b = 0.17f)
        drawLocalBox(draw, -w * 0.42f, 1.24f, -0.48f, 0.07f, 0.68f, 0.08f, rotX = -26f, r = 0.10f, g = 0.12f, b = 0.15f)
        drawLocalBox(draw, w * 0.42f, 1.24f, -0.48f, 0.07f, 0.68f, 0.08f, rotX = -26f, r = 0.10f, g = 0.12f, b = 0.15f)
        drawLocalBox(draw, 0f, 1.54f, -0.32f, w * 0.88f, 0.07f, 0.16f, r = 0.10f, g = 0.12f, b = 0.15f)

        drawLocalBox(draw, -0.38f, 0.68f, 0.15f, 0.48f, 0.14f, 0.50f, r = 0.18f, g = 0.20f, b = 0.24f)
        drawLocalBox(draw, -0.38f, 0.98f, 0.34f, 0.46f, 0.58f, 0.14f, rotX = 12f, r = 0.18f, g = 0.20f, b = 0.24f)

        val driverX = 0.38f
        drawLocalBox(draw, driverX, 0.99f, -0.56f, 0.36f, 0.15f, 0.12f, r = 0.06f, g = 0.08f, b = 0.11f)
        val dialEm = if (state.engineOn) 0.35f else 0.04f
        drawLocalBox(draw, driverX - 0.085f, 0.99f, -0.505f, 0.11f, 0.11f, 0.01f, r = 0.1f, g = 0.22f, b = 0.28f, emR = 0.02f, emG = dialEm, emB = dialEm)
        drawLocalBox(draw, driverX + 0.085f, 0.99f, -0.505f, 0.11f, 0.11f, 0.01f, r = 0.1f, g = 0.22f, b = 0.28f, emR = 0.02f, emG = dialEm, emB = dialEm)

        val speedAngleDeg = 125f - (state.speedKmh.coerceIn(0f, 180f) / 180f) * 250f
        val rpmAngleDeg = 125f - (state.rpm.coerceIn(0f, 7000f) / 7000f) * 250f
        drawLocalBox(draw, driverX - 0.085f, 0.99f, -0.498f, 0.010f, 0.046f, 0.008f, rotZ = speedAngleDeg, r = 1f, g = 0.3f, b = 0.15f, emR = 0.9f, emG = 0.25f, emB = 0.1f)
        drawLocalBox(draw, driverX + 0.085f, 0.99f, -0.498f, 0.010f, 0.046f, 0.008f, rotZ = rpmAngleDeg, r = 0.2f, g = 0.9f, b = 1f, emR = 0.1f, emG = 0.8f, emB = 0.95f)

        if (state.leftIndicator && state.indicatorBlinkOn) {
            drawLocalBox(draw, driverX - 0.15f, 1.04f, -0.498f, 0.022f, 0.018f, 0.008f, r = 0.1f, g = 1f, b = 0.3f, emR = 0.1f, emG = 1f, emB = 0.3f)
        }
        if (state.rightIndicator && state.indicatorBlinkOn) {
            drawLocalBox(draw, driverX + 0.15f, 1.04f, -0.498f, 0.022f, 0.018f, 0.008f, r = 0.1f, g = 1f, b = 0.3f, emR = 0.1f, emG = 1f, emB = 0.3f)
        }

        val wheelRotDeg = -state.steeringAngleRad * 180f / PI.toFloat() * 3.6f
        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, driverX, 0.92f, -0.37f)
        Matrix.rotateM(partMat, 0, -22f, 1f, 0f, 0f)
        Matrix.rotateM(partMat, 0, wheelRotDeg, 0f, 0f, 1f)
        Matrix.multiplyMM(tmpMat, 0, carMat, 0, partMat, 0)
        draw.drawWithModelMatrix(draw.steeringTorus, tmpMat, 0.16f, 0.18f, 0.21f)

        for (spokeRot in listOf(0f, 115f, -115f)) {
            Matrix.setIdentityM(partMat, 0)
            Matrix.translateM(partMat, 0, driverX, 0.92f, -0.37f)
            Matrix.rotateM(partMat, 0, -22f, 1f, 0f, 0f)
            Matrix.rotateM(partMat, 0, wheelRotDeg + spokeRot, 0f, 0f, 1f)
            Matrix.translateM(partMat, 0, 0f, -0.075f, 0f)
            Matrix.scaleM(partMat, 0, 0.032f, 0.14f, 0.018f)
            Matrix.multiplyMM(tmpMat, 0, carMat, 0, partMat, 0)
            draw.drawWithModelMatrix(draw.unitCube, tmpMat, 0.28f, 0.32f, 0.38f)
        }

        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, driverX, 0.92f, -0.365f)
        Matrix.rotateM(partMat, 0, -22f, 1f, 0f, 0f)
        Matrix.rotateM(partMat, 0, wheelRotDeg, 0f, 0f, 1f)
        Matrix.scaleM(partMat, 0, 0.085f, 0.085f, 0.025f)
        Matrix.multiplyMM(tmpMat, 0, carMat, 0, partMat, 0)
        draw.drawWithModelMatrix(draw.unitCube, tmpMat, 0.08f, 0.52f, 0.65f, emissiveR = 0.05f, emissiveG = 0.22f, emissiveB = 0.28f)

        val sweepDeg = if (state.wipersOn) 38f * (0.5f - 0.5f * kotlin.math.cos(state.wiperPhaseRad)) else 0f
        drawLocalBox(draw, -0.22f, 1.02f, -0.72f, 0.44f, 0.018f, 0.018f, rotZ = 10f + sweepDeg, r = 0.07f, g = 0.07f, b = 0.08f)
        drawLocalBox(draw, 0.28f, 1.02f, -0.72f, 0.44f, 0.018f, 0.018f, rotZ = 10f + sweepDeg, r = 0.07f, g = 0.07f, b = 0.08f)

        // Independent Center + Left + Right Wing Mirror Housings
        drawLocalBox(draw, 0f, 1.44f, -0.34f, 0.25f, 0.075f, 0.04f, r = 0.08f, g = 0.09f, b = 0.11f)
        drawLocalBox(draw, -w * 0.52f, 0.98f, -0.48f, 0.19f, 0.11f, 0.06f, rotY = -20f, r = spec.bodyR, g = spec.bodyG, b = spec.bodyB)
        drawLocalBox(draw, w * 0.52f, 0.98f, -0.48f, 0.19f, 0.11f, 0.06f, rotY = 20f, r = spec.bodyR, g = spec.bodyG, b = spec.bodyB)

        // Independent FBO Mirror Quads!
        if (quality != GraphicsQuality.LOW && centerMirrorTexId != 0) {
            drawMirrorQuad(draw, 0f, 1.44f, -0.315f, 0.23f, 0.062f, 0f, centerMirrorTexId)
            val lTex = if (leftMirrorTexId != 0) leftMirrorTexId else centerMirrorTexId
            val rTex = if (rightMirrorTexId != 0) rightMirrorTexId else centerMirrorTexId
            drawMirrorQuad(draw, -w * 0.52f, 0.98f, -0.445f, 0.17f, 0.092f, -20f, lTex)
            drawMirrorQuad(draw, w * 0.52f, 0.98f, -0.445f, 0.17f, 0.092f, 20f, rTex)
        }
    }

    private fun drawReverseGuidelines(draw: GlDrawHelper, state: VehiclePhysicsState) {
        val steerShift = sin(state.steeringAngleRad) * 1.4f
        for (i in 1..4) {
            val z = 2.6f + i * 1.1f
            val curve = steerShift * (i * 0.45f)
            val colorR = if (i == 1) 0.95f else 0.15f
            val colorG = if (i == 1) 0.22f else 0.88f
            drawLocalBox(draw, -0.82f + curve, 0.05f, z, 0.12f, 0.02f, 0.85f, r = colorR, g = colorG, b = 0.25f, emR = colorR * 0.6f, emG = colorG * 0.6f, emB = 0.1f)
            drawLocalBox(draw, 0.82f + curve, 0.05f, z, 0.12f, 0.02f, 0.85f, r = colorR, g = colorG, b = 0.25f, emR = colorR * 0.6f, emG = colorG * 0.6f, emB = 0.1f)
        }
    }

    private fun drawLocalBox(
        draw: GlDrawHelper,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rotY: Float = 0f, rotX: Float = 0f, rotZ: Float = 0f,
        r: Float, g: Float, b: Float,
        emR: Float = 0f, emG: Float = 0f, emB: Float = 0f
    ) {
        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, x, y, z)
        if (rotY != 0f) Matrix.rotateM(partMat, 0, rotY, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(partMat, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(partMat, 0, rotZ, 0f, 0f, 1f)
        Matrix.scaleM(partMat, 0, sx, sy, sz)
        Matrix.multiplyMM(tmpMat, 0, carMat, 0, partMat, 0)
        draw.drawWithModelMatrix(draw.unitCube, tmpMat, r, g, b, 1f, emR, emG, emB)
    }

    private fun drawMirrorQuad(
        draw: GlDrawHelper,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, rotY: Float,
        texId: Int
    ) {
        Matrix.setIdentityM(partMat, 0)
        Matrix.translateM(partMat, 0, x, y, z)
        if (rotY != 0f) Matrix.rotateM(partMat, 0, rotY, 0f, 1f, 0f)
        Matrix.scaleM(partMat, 0, sx, sy, 1f)
        Matrix.multiplyMM(tmpMat, 0, carMat, 0, partMat, 0)
        draw.drawMirrorTexture(tmpMat, texId)
    }
}
