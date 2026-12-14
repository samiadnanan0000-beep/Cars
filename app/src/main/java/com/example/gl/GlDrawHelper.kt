package com.example.gl

import android.opengl.GLES30
import android.opengl.Matrix

class GlDrawHelper(private val shaders: ShaderPrograms) {
    val unitCube = MeshFactory.createUnitCube()
    val cylinder = MeshFactory.createCylinder(16, 1.0f)
    val cone = MeshFactory.createCylinder(12, 0.22f)
    val wheel = MeshFactory.createCylinder(18, 1.0f)
    val steeringTorus = MeshFactory.createTorusSteeringWheel()
    val mirrorQuad = TexturedQuadMesh()

    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private val vpMatrix = FloatArray(16)

    fun setViewProjection(view: FloatArray, proj: FloatArray) {
        Matrix.multiplyMM(vpMatrix, 0, proj, 0, view, 0)
    }

    fun drawBox(
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        r: Float, g: Float, b: Float, a: Float = 1f,
        emissiveR: Float = 0f, emissiveG: Float = 0f, emissiveB: Float = 0f
    ) {
        drawMesh(
            unitCube, x, y, z, sx, sy, sz,
            rotYDeg, rotXDeg, rotZDeg,
            r, g, b, a, emissiveR, emissiveG, emissiveB
        )
    }

    fun drawMesh(
        mesh: GlMesh,
        x: Float, y: Float, z: Float,
        sx: Float, sy: Float, sz: Float,
        rotYDeg: Float = 0f,
        rotXDeg: Float = 0f,
        rotZDeg: Float = 0f,
        r: Float, g: Float, b: Float, a: Float = 1f,
        emissiveR: Float = 0f, emissiveG: Float = 0f, emissiveB: Float = 0f
    ) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        if (rotYDeg != 0f) Matrix.rotateM(model, 0, rotYDeg, 0f, 1f, 0f)
        if (rotXDeg != 0f) Matrix.rotateM(model, 0, rotXDeg, 1f, 0f, 0f)
        if (rotZDeg != 0f) Matrix.rotateM(model, 0, rotZDeg, 0f, 0f, 1f)
        Matrix.scaleM(model, 0, sx, sy, sz)
        drawWithModelMatrix(mesh, model, r, g, b, a, emissiveR, emissiveG, emissiveB)
    }

    fun drawWithModelMatrix(
        mesh: GlMesh,
        modelMatrix: FloatArray,
        r: Float, g: Float, b: Float, a: Float = 1f,
        emissiveR: Float = 0f, emissiveG: Float = 0f, emissiveB: Float = 0f
    ) {
        Matrix.multiplyMM(mvp, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shaders.uModelMatrix, 1, false, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(shaders.uMvpMatrix, 1, false, mvp, 0)
        GLES30.glUniform4f(shaders.uColor, r, g, b, a)
        GLES30.glUniform3f(shaders.uEmissive, emissiveR, emissiveG, emissiveB)
        mesh.draw()
    }

    fun drawMirrorTexture(modelMatrix: FloatArray, textureId: Int) {
        Matrix.multiplyMM(mvp, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUseProgram(shaders.mirrorProgram)
        GLES30.glUniformMatrix4fv(shaders.mUvpMatrix, 1, false, mvp, 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(shaders.mUTexture, 0)
        mirrorQuad.draw()
        GLES30.glUseProgram(shaders.sceneProgram)
    }
}
