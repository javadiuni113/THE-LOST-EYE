package com.example.game.graphics

import android.opengl.GLES30
import android.util.Log

class HorrorShaderProgram {
    var programId: Int = 0
        private set

    var uMvpMatrix: Int = -1
    var uModelMatrix: Int = -1
    var uCameraPos: Int = -1
    var uFlashPos: Int = -1
    var uFlashDir: Int = -1
    var uFlashIntensity: Int = -1
    var uSconce1Pos: Int = -1
    var uSconce2Pos: Int = -1
    var uSconceFlicker: Int = -1
    var uBrightness: Int = -1
    var uFogDensity: Int = -1
    var uSpecularEnabled: Int = -1
    var uTintColor: Int = -1
    var uEmissive: Int = -1
    var uMabelVision: Int = -1
    var uTexture: Int = -1

    fun compile(): Boolean {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        if (vs == 0 || fs == 0) return false

        programId = GLES30.glCreateProgram()
        GLES30.glAttachShader(programId, vs)
        GLES30.glAttachShader(programId, fs)
        GLES30.glLinkProgram(programId)

        val status = IntArray(1)
        GLES30.glGetProgramiv(programId, GLES30.GL_LINK_STATUS, status, 0)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)

        if (status[0] == 0) {
            Log.e(TAG, "Program link error: ${GLES30.glGetProgramInfoLog(programId)}")
            GLES30.glDeleteProgram(programId)
            programId = 0
            return false
        }

        uMvpMatrix = GLES30.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrix = GLES30.glGetUniformLocation(programId, "uModelMatrix")
        uCameraPos = GLES30.glGetUniformLocation(programId, "uCameraPos")
        uFlashPos = GLES30.glGetUniformLocation(programId, "uFlashPos")
        uFlashDir = GLES30.glGetUniformLocation(programId, "uFlashDir")
        uFlashIntensity = GLES30.glGetUniformLocation(programId, "uFlashIntensity")
        uSconce1Pos = GLES30.glGetUniformLocation(programId, "uSconce1Pos")
        uSconce2Pos = GLES30.glGetUniformLocation(programId, "uSconce2Pos")
        uSconceFlicker = GLES30.glGetUniformLocation(programId, "uSconceFlicker")
        uBrightness = GLES30.glGetUniformLocation(programId, "uBrightness")
        uFogDensity = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uSpecularEnabled = GLES30.glGetUniformLocation(programId, "uSpecularEnabled")
        uTintColor = GLES30.glGetUniformLocation(programId, "uTintColor")
        uEmissive = GLES30.glGetUniformLocation(programId, "uEmissive")
        uMabelVision = GLES30.glGetUniformLocation(programId, "uMabelVision")
        uTexture = GLES30.glGetUniformLocation(programId, "uTexture")
        return true
    }

    fun release() {
        if (programId != 0) {
            GLES30.glDeleteProgram(programId)
            programId = 0
        }
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error ($type): ${GLES30.glGetShaderInfoLog(shader)}")
            GLES30.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    companion object {
        private const val TAG = "HorrorShaderProgram"

        private const val VERTEX_SHADER = """#version 300 es
precision highp float;

layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aTexCoord;

uniform mat4 uMvpMatrix;
uniform mat4 uModelMatrix;

out vec3 vWorldPos;
out vec3 vNormal;
out vec2 vTexCoord;

void main() {
    vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
    vWorldPos = worldPos.xyz;
    vNormal = normalize(mat3(uModelMatrix) * aNormal);
    vTexCoord = aTexCoord;
    gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
}
"""

        private const val FRAGMENT_SHADER = """#version 300 es
precision mediump float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec2 vTexCoord;

uniform sampler2D uTexture;
uniform vec3 uCameraPos;
uniform vec3 uFlashPos;
uniform vec3 uFlashDir;
uniform float uFlashIntensity;
uniform vec3 uSconce1Pos;
uniform vec3 uSconce2Pos;
uniform float uSconceFlicker;
uniform float uBrightness;
uniform float uFogDensity;
uniform float uSpecularEnabled;
uniform vec3 uTintColor;
uniform float uEmissive;
uniform float uMabelVision;

out vec4 fragColor;

vec3 calcPointLight(vec3 lightPos, vec3 lightColor, float rangeFactor, vec3 norm, vec3 viewDir) {
    vec3 toLight = lightPos - vWorldPos;
    float dist = length(toLight);
    vec3 dir = toLight / max(dist, 0.001);
    float diff = max(dot(norm, dir), 0.0);
    float atten = 1.0 / (1.0 + 0.35 * dist + rangeFactor * dist * dist);
    return lightColor * diff * atten;
}

void main() {
    vec4 texSample = texture(uTexture, vTexCoord);
    vec3 albedo = texSample.rgb * uTintColor;
    vec3 norm = normalize(vNormal);
    vec3 viewDir = normalize(uCameraPos - vWorldPos);

    // Subtle gothic moonlight ambient so silhouettes remain readable even at 0% battery
    vec3 ambientColor = mix(vec3(0.11, 0.12, 0.16), vec3(0.18, 0.14, 0.24), uMabelVision);
    vec3 lighting = ambientColor * uBrightness;

    // Warm antique bedroom candle + cold hallway lantern sconce
    lighting += calcPointLight(uSconce1Pos, vec3(0.95, 0.62, 0.32) * (0.68 * uSconceFlicker), 0.22, norm, viewDir);
    lighting += calcPointLight(uSconce2Pos, vec3(0.55, 0.65, 0.85) * 0.55, 0.16, norm, viewDir);

    // Dynamic Flashlight Spotlight Cone
    if (uFlashIntensity > 0.01) {
        vec3 toFlash = uFlashPos - vWorldPos;
        float dist = length(toFlash);
        vec3 lightDir = toFlash / max(dist, 0.001);
        float theta = dot(-lightDir, normalize(uFlashDir));
        float innerCut = 0.945; // ~19 deg
        float outerCut = 0.835; // ~33 deg
        float cone = clamp((theta - outerCut) / (innerCut - outerCut), 0.0, 1.0);
        float atten = 1.0 / (1.0 + 0.10 * dist + 0.038 * dist * dist);
        float diff = max(dot(norm, lightDir), 0.0);

        vec3 flashCol = vec3(1.0, 0.94, 0.80) * uFlashIntensity * cone * atten;
        lighting += flashCol * (diff * 1.45 + 0.12);

        if (uSpecularEnabled > 0.5 && diff > 0.0) {
            vec3 halfVec = normalize(lightDir + viewDir);
            float spec = pow(max(dot(norm, halfVec), 0.0), 24.0);
            lighting += flashCol * spec * 0.22;
        }
    }

    vec3 litColor = albedo * lighting + albedo * uEmissive;

    // Mabel Eye Vision atmospheric color shift
    if (uMabelVision > 0.01) {
        float luma = dot(litColor, vec3(0.299, 0.587, 0.114));
        vec3 eerieTint = vec3(luma * 0.88, luma * 0.82, luma * 1.05);
        litColor = mix(litColor, mix(eerieTint, litColor, 0.48), uMabelVision);
    }

    // Gothic Exponential Distance Fog
    float camDist = length(uCameraPos - vWorldPos);
    float fogFactor = exp(-pow(camDist * uFogDensity, 1.85));
    fogFactor = clamp(fogFactor, 0.0, 1.0);
    vec3 fogColor = mix(vec3(0.028, 0.025, 0.036), vec3(0.055, 0.022, 0.035), uMabelVision);

    vec3 finalRgb = mix(fogColor, litColor, fogFactor);
    fragColor = vec4(finalRgb, 1.0);
}
"""
    }
}
