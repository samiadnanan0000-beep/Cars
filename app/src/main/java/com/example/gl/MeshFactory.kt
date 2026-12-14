package com.example.gl

import android.opengl.GLES30
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class GlMesh(
    vertices: FloatArray, // interleaved x,y,z, nx,ny,nz
    indices: ShortArray
) {
    val vao: Int
    val indexCount: Int = indices.size

    init {
        val vaoArr = IntArray(1)
        val vboArr = IntArray(1)
        val eboArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        GLES30.glGenBuffers(1, vboArr, 0)
        GLES30.glGenBuffers(1, eboArr, 0)
        vao = vaoArr[0]

        val vBuf = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vBuf.put(vertices).position(0)

        val iBuf = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        iBuf.put(indices).position(0)

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboArr[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, eboArr[0])
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, iBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 24, 0)

        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, 24, 12)

        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
    }
}

class TexturedQuadMesh {
    val vao: Int

    init {
        // x, y, z, u, v
        val verts = floatArrayOf(
            -0.5f, -0.5f, 0f, 0f, 0f,
             0.5f, -0.5f, 0f, 1f, 0f,
             0.5f,  0.5f, 0f, 1f, 1f,
            -0.5f,  0.5f, 0f, 0f, 1f
        )
        val idx = shortArrayOf(0, 1, 2, 0, 2, 3)

        val vaoArr = IntArray(1)
        val vboArr = IntArray(1)
        val eboArr = IntArray(1)
        GLES30.glGenVertexArrays(1, vaoArr, 0)
        GLES30.glGenBuffers(1, vboArr, 0)
        GLES30.glGenBuffers(1, eboArr, 0)
        vao = vaoArr[0]

        val vBuf = ByteBuffer.allocateDirect(verts.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        vBuf.put(verts).position(0)
        val iBuf = ByteBuffer.allocateDirect(idx.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer()
        iBuf.put(idx).position(0)

        GLES30.glBindVertexArray(vao)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboArr[0])
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, verts.size * 4, vBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, eboArr[0])
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, idx.size * 2, iBuf, GLES30.GL_STATIC_DRAW)

        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 20, 0)
        GLES30.glEnableVertexAttribArray(1)
        GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 20, 12)
        GLES30.glBindVertexArray(0)
    }

    fun draw() {
        GLES30.glBindVertexArray(vao)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, 6, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindVertexArray(0)
    }
}

object MeshFactory {

    fun createUnitCube(): GlMesh {
        val v = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f,  0.5f,  0f,  0f,  1f,
             0.5f, -0.5f,  0.5f,  0f,  0f,  1f,
             0.5f,  0.5f,  0.5f,  0f,  0f,  1f,
            -0.5f,  0.5f,  0.5f,  0f,  0f,  1f,
            // Back (-Z)
             0.5f, -0.5f, -0.5f,  0f,  0f, -1f,
            -0.5f, -0.5f, -0.5f,  0f,  0f, -1f,
            -0.5f,  0.5f, -0.5f,  0f,  0f, -1f,
             0.5f,  0.5f, -0.5f,  0f,  0f, -1f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f,  0f,  0f,
            -0.5f, -0.5f,  0.5f, -1f,  0f,  0f,
            -0.5f,  0.5f,  0.5f, -1f,  0f,  0f,
            -0.5f,  0.5f, -0.5f, -1f,  0f,  0f,
            // Right (+X)
             0.5f, -0.5f,  0.5f,  1f,  0f,  0f,
             0.5f, -0.5f, -0.5f,  1f,  0f,  0f,
             0.5f,  0.5f, -0.5f,  1f,  0f,  0f,
             0.5f,  0.5f,  0.5f,  1f,  0f,  0f,
            // Top (+Y)
            -0.5f,  0.5f,  0.5f,  0f,  1f,  0f,
             0.5f,  0.5f,  0.5f,  0f,  1f,  0f,
             0.5f,  0.5f, -0.5f,  0f,  1f,  0f,
            -0.5f,  0.5f, -0.5f,  0f,  1f,  0f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f,  0f, -1f,  0f,
             0.5f, -0.5f, -0.5f,  0f, -1f,  0f,
             0.5f, -0.5f,  0.5f,  0f, -1f,  0f,
            -0.5f, -0.5f,  0.5f,  0f, -1f,  0f
        )
        val idx = shortArrayOf(
            0, 1, 2, 0, 2, 3,
            4, 5, 6, 4, 6, 7,
            8, 9, 10, 8, 10, 11,
            12, 13, 14, 12, 14, 15,
            16, 17, 18, 16, 18, 19,
            20, 21, 22, 20, 22, 23
        )
        return GlMesh(v, idx)
    }

    fun createCylinder(segments: Int = 18, topScale: Float = 1.0f): GlMesh {
        val verts = mutableListOf<Float>()
        val idx = mutableListOf<Short>()

        // Side vertices
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * 2f * PI.toFloat()
            val c = cos(a)
            val s = sin(a)
            // bottom ring (y=-0.5, r=0.5)
            verts.addAll(listOf(c * 0.5f, -0.5f, s * 0.5f, c, 0f, s))
            // top ring (y=0.5, r=0.5*topScale)
            verts.addAll(listOf(c * 0.5f * topScale, 0.5f, s * 0.5f * topScale, c, 0f, s))
        }
        for (i in 0 until segments) {
            val b0 = (i * 2).toShort()
            val t0 = (i * 2 + 1).toShort()
            val b1 = ((i + 1) * 2).toShort()
            val t1 = ((i + 1) * 2 + 1).toShort()
            idx.addAll(listOf(b0, b1, t1, b0, t1, t0))
        }

        // Top cap
        val topCenterIdx = (verts.size / 6).toShort()
        verts.addAll(listOf(0f, 0.5f, 0f, 0f, 1f, 0f))
        val topStart = (verts.size / 6)
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * 2f * PI.toFloat()
            verts.addAll(listOf(cos(a) * 0.5f * topScale, 0.5f, sin(a) * 0.5f * topScale, 0f, 1f, 0f))
        }
        for (i in 0 until segments) {
            idx.addAll(listOf(topCenterIdx, (topStart + i + 1).toShort(), (topStart + i).toShort()))
        }

        // Bottom cap
        val botCenterIdx = (verts.size / 6).toShort()
        verts.addAll(listOf(0f, -0.5f, 0f, 0f, -1f, 0f))
        val botStart = (verts.size / 6)
        for (i in 0..segments) {
            val a = (i.toFloat() / segments) * 2f * PI.toFloat()
            verts.addAll(listOf(cos(a) * 0.5f, -0.5f, sin(a) * 0.5f, 0f, -1f, 0f))
        }
        for (i in 0 until segments) {
            idx.addAll(listOf(botCenterIdx, (botStart + i).toShort(), (botStart + i + 1).toShort()))
        }

        return GlMesh(verts.toFloatArray(), idx.toShortArray())
    }

    fun createTorusSteeringWheel(segments: Int = 24, majorR: Float = 0.165f, minorR: Float = 0.017f): GlMesh {
        val verts = mutableListOf<Float>()
        val idx = mutableListOf<Short>()
        val tubeSegs = 8
        for (i in 0..segments) {
            val u = (i.toFloat() / segments) * 2f * PI.toFloat()
            val cu = cos(u)
            val su = sin(u)
            for (j in 0..tubeSegs) {
                val v = (j.toFloat() / tubeSegs) * 2f * PI.toFloat()
                val cv = cos(v)
                val sv = sin(v)
                val r = majorR + minorR * cv
                val x = r * cu
                val y = r * su
                val z = minorR * sv
                verts.addAll(listOf(x, y, z, cv * cu, cv * su, sv))
            }
        }
        val stride = tubeSegs + 1
        for (i in 0 until segments) {
            for (j in 0 until tubeSegs) {
                val a = (i * stride + j).toShort()
                val b = ((i + 1) * stride + j).toShort()
                val c = ((i + 1) * stride + j + 1).toShort()
                val d = (i * stride + j + 1).toShort()
                idx.addAll(listOf(a, b, c, a, c, d))
            }
        }
        return GlMesh(verts.toFloatArray(), idx.toShortArray())
    }
}
