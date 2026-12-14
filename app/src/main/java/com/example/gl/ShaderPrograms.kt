package com.example.gl

import android.opengl.GLES30

class ShaderPrograms {
    val sceneProgram: Int
    val mirrorProgram: Int

    // Scene uniforms
    val uMvpMatrix: Int
    val uModelMatrix: Int
    val uColor: Int
    val uEmissive: Int
    val uLightDir: Int
    val uLightColor: Int
    val uAmbientColor: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uCameraPos: Int
    val uHeadlightPos: Int
    val uHeadlightDir: Int
    val uHeadlightOn: Int
    val uWetRoad: Int

    // Mirror uniforms
    val mUvpMatrix: Int
    val mUTexture: Int

    init {
        sceneProgram = compileProgram(SCENE_VERT, SCENE_FRAG)
        uMvpMatrix = GLES30.glGetUniformLocation(sceneProgram, "uMvpMatrix")
        uModelMatrix = GLES30.glGetUniformLocation(sceneProgram, "uModelMatrix")
        uColor = GLES30.glGetUniformLocation(sceneProgram, "uColor")
        uEmissive = GLES30.glGetUniformLocation(sceneProgram, "uEmissive")
        uLightDir = GLES30.glGetUniformLocation(sceneProgram, "uLightDir")
        uLightColor = GLES30.glGetUniformLocation(sceneProgram, "uLightColor")
        uAmbientColor = GLES30.glGetUniformLocation(sceneProgram, "uAmbientColor")
        uFogColor = GLES30.glGetUniformLocation(sceneProgram, "uFogColor")
        uFogDensity = GLES30.glGetUniformLocation(sceneProgram, "uFogDensity")
        uCameraPos = GLES30.glGetUniformLocation(sceneProgram, "uCameraPos")
        uHeadlightPos = GLES30.glGetUniformLocation(sceneProgram, "uHeadlightPos")
        uHeadlightDir = GLES30.glGetUniformLocation(sceneProgram, "uHeadlightDir")
        uHeadlightOn = GLES30.glGetUniformLocation(sceneProgram, "uHeadlightOn")
        uWetRoad = GLES30.glGetUniformLocation(sceneProgram, "uWetRoad")

        mirrorProgram = compileProgram(MIRROR_VERT, MIRROR_FRAG)
        mUvpMatrix = GLES30.glGetUniformLocation(mirrorProgram, "uMvpMatrix")
        mUTexture = GLES30.glGetUniformLocation(mirrorProgram, "uTexture")
    }

    private fun compileProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        return shader
    }

    companion object {
        private const val SCENE_VERT = """#version 300 es
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec3 aNormal;

            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;

            out vec3 vWorldPos;
            out vec3 vNormal;

            void main() {
                vec4 wp = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = wp.xyz;
                vNormal = normalize(mat3(uModelMatrix) * aNormal);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val SCENE_FRAG = """#version 300 es
            precision mediump float;

            in vec3 vWorldPos;
            in vec3 vNormal;

            uniform vec4 uColor;
            uniform vec3 uEmissive;
            uniform vec3 uLightDir;
            uniform vec3 uLightColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uCameraPos;
            uniform vec3 uHeadlightPos;
            uniform vec3 uHeadlightDir;
            uniform float uHeadlightOn;
            uniform float uWetRoad;

            out vec4 fragColor;

            void main() {
                vec3 N = normalize(vNormal);
                vec3 L = normalize(uLightDir);
                float ndotl = max(dot(N, L), 0.0);

                vec3 viewDir = normalize(uCameraPos - vWorldPos);
                vec3 halfDir = normalize(L + viewDir);
                float specPower = mix(18.0, 56.0, uWetRoad);
                float specStrength = mix(0.14, 0.55, uWetRoad);
                float spec = pow(max(dot(N, halfDir), 0.0), specPower) * specStrength;

                vec3 lit = uColor.rgb * (uAmbientColor + uLightColor * ndotl) + uLightColor * spec;

                // Headlight cone illumination
                if (uHeadlightOn > 0.5) {
                    vec3 toFrag = vWorldPos - uHeadlightPos;
                    float dist = length(toFrag);
                    if (dist < 42.0 && dist > 0.2) {
                        vec3 dirToFrag = toFrag / dist;
                        float spot = dot(dirToFrag, normalize(uHeadlightDir));
                        float cone = smoothstep(0.74, 0.94, spot);
                        float atten = clamp(1.0 - dist / 42.0, 0.0, 1.0);
                        lit += uColor.rgb * vec3(1.05, 1.02, 0.88) * cone * atten * 1.45;
                    }
                }

                lit += uEmissive;

                float camDist = length(uCameraPos - vWorldPos);
                float fogFactor = exp(-pow(camDist * uFogDensity, 1.5));
                fogFactor = clamp(fogFactor, 0.0, 1.0);
                vec3 finalRgb = mix(uFogColor, lit, fogFactor);

                fragColor = vec4(finalRgb, uColor.a);
            }
        """

        private const val MIRROR_VERT = """#version 300 es
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec2 aTexCoord;

            uniform mat4 uMvpMatrix;
            out vec2 vTexCoord;

            void main() {
                // Mirror horizontally (1.0 - x) like a real rear-view mirror
                vTexCoord = vec2(1.0 - aTexCoord.x, aTexCoord.y);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val MIRROR_FRAG = """#version 300 es
            precision mediump float;
            in vec2 vTexCoord;
            uniform sampler2D uTexture;
            out vec4 fragColor;

            void main() {
                vec4 tex = texture(uTexture, vTexCoord);
                fragColor = vec4(tex.rgb * 0.94, 1.0);
            }
        """
    }
}
