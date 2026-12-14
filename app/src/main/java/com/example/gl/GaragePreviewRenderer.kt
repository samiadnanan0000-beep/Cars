package com.example.gl

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.domain.CurriculumCatalog
import com.example.domain.VehicleSpec
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10

class GaragePreviewRenderer(initialSpec: VehicleSpec) : GLSurfaceView.Renderer {

    private lateinit var shaders: ShaderPrograms
    private lateinit var draw: GlDrawHelper
    private val carDrawer = CarAndCockpitDrawer()

    @Volatile
    var activeSpec: VehicleSpec = initialSpec

    @Volatile
    private var yawDeg = 32f

    @Volatile
    private var autoSpin = true

    private var lastNs = 0L
    private val view = FloatArray(16)
    private val proj = FloatArray(16)

    fun addManualRotation(deltaDeg: Float) {
        autoSpin = false
        yawDeg = (yawDeg + deltaDeg) % 360f
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        shaders = ShaderPrograms()
        draw = GlDrawHelper(shaders)
        lastNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val w = width.coerceAtLeast(1)
        val h = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, w, h)
        Matrix.perspectiveM(proj, 0, 46f, w.toFloat() / h.toFloat(), 0.2f, 60f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1_000_000_000.0).toFloat().coerceIn(0.001f, 0.05f)
        lastNs = now
        if (autoSpin) {
            yawDeg = (yawDeg + dt * 24f) % 360f
        }

        GLES30.glClearColor(0.05f, 0.08f, 0.13f, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        Matrix.setLookAtM(view, 0, 4.6f, 2.25f, 5.2f, 0f, 0.72f, 0f, 0f, 1f, 0f)

        GLES30.glUseProgram(shaders.sceneProgram)
        GLES30.glUniform3f(shaders.uLightDir, 0.4f, 0.9f, 0.5f)
        GLES30.glUniform3f(shaders.uLightColor, 0.95f, 0.96f, 1.0f)
        GLES30.glUniform3f(shaders.uAmbientColor, 0.45f, 0.48f, 0.55f)
        GLES30.glUniform3f(shaders.uFogColor, 0.05f, 0.08f, 0.13f)
        GLES30.glUniform1f(shaders.uFogDensity, 0.012f)
        GLES30.glUniform3f(shaders.uCameraPos, 4.6f, 2.25f, 5.2f)
        GLES30.glUniform1f(shaders.uHeadlightOn, 0f)
        GLES30.glUniform1f(shaders.uWetRoad, 0.35f)

        draw.setViewProjection(view, proj)

        // Showroom circular turntable floor
        draw.drawMesh(
            draw.cylinder, 0f, -0.09f, 0f, 6.2f, 0.18f, 6.2f,
            r = 0.14f, g = 0.18f, b = 0.25f
        )
        draw.drawMesh(
            draw.cylinder, 0f, -0.01f, 0f, 5.8f, 0.04f, 5.8f,
            r = 0.08f, g = 0.52f, b = 0.68f,
            emissiveR = 0.04f, emissiveG = 0.24f, emissiveB = 0.32f
        )

        carDrawer.drawShowroomCar(draw, activeSpec, yawDeg)
    }
}
