package com.example.game.graphics

import android.opengl.GLES30
import android.util.Log

class HorrorShaderProgram {
    var programId: Int = 0
        private set

    var uMvpMatrix: Int = -1
    var uModelMatrix: Int = -1
    var uUvScale: Int = -1
    var uCameraPos: Int = -1
    var uFlashPos: Int = -1
    var uFlashDir: Int = -1
    var uFlashIntensity: Int = -1
    var uLight1Pos: Int = -1
    var uLight1Color: Int = -1
    var uLight2Pos: Int = -1
    var uLight2Color: Int = -1
    var uLight3Pos: Int = -1
    var uLight3Color: Int = -1
    var uBrightness: Int = -1
    var uFogDensity: Int = -1
    var uSpecularEnabled: Int = -1
    var uRimStrength: Int = -1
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
        uUvScale = GLES30.glGetUniformLocation(programId, "uUvScale")
        uCameraPos = GLES30.glGetUniformLocation(programId, "uCameraPos")
        uFlashPos = GLES30.glGetUniformLocation(programId, "uFlashPos")
        uFlashDir = GLES30.glGetUniformLocation(programId, "uFlashDir")
        uFlashIntensity = GLES30.glGetUniformLocation(programId, "uFlashIntensity")
        uLight1Pos = GLES30.glGetUniformLocation(programId, "uLight1Pos")
        uLight1Color = GLES30.glGetUniformLocation(programId, "uLight1Color")
        uLight2Pos = GLES30.glGetUniformLocation(programId, "uLight2Pos")
        uLight2Color = GLES30.glGetUniformLocation(programId, "uLight2Color")
        uLight3Pos = GLES30.glGetUniformLocation(programId, "uLight3Pos")
        uLight3Color = GLES30.glGetUniformLocation(programId, "uLight3Color")
        uBrightness = GLES30.glGetUniformLocation(programId, "uBrightness")
        uFogDensity = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uSpecularEnabled = GLES30.glGetUniformLocation(programId, "uSpecularEnabled")
        uRimStrength = GLES30.glGetUniformLocation(programId, "uRimStrength")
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
uniform vec2 uUvScale;

out vec3 vWorldPos;
out vec3 vNormal;
out vec2 vTexCoord;

void main() {
    vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
    vWorldPos = worldPos.xyz;
    vNormal = normalize(mat3(uModelMatrix) * aNormal);
    vTexCoord = aTexCoord * uUvScale;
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
uniform vec3 uLight1Pos;
uniform vec3 uLight1Color;
uniform vec3 uLight2Pos;
uniform vec3 uLight2Color;
uniform vec3 uLight3Pos;
uniform vec3 uLight3Color;
uniform float uBrightness;
uniform float uFogDensity;
uniform float uSpecularEnabled;
uniform float uRimStrength;
uniform vec3 uTintColor;
uniform float uEmissive;
uniform float uMabelVision;

out vec4 fragColor;

vec3 calcPointLight(vec3 lightPos, vec3 lightColor, vec3 norm, vec3 viewDir) {
    vec3 toLight = lightPos - vWorldPos;
    float dist = length(toLight);
    vec3 dir = toLight / max(dist, 0.001);
    float diff = max(dot(norm, dir), 0.0);
    float atten = 1.0 / (1.0 + 0.22 * dist + 0.095 * dist * dist);
    vec3 res = lightColor * (diff * 0.92 + 0.08) * atten;
    if (uSpecularEnabled > 0.5 && diff > 0.0) {
        vec3 h = normalize(dir + viewDir);
        float spec = pow(max(dot(norm, h), 0.0), 28.0);
        res += lightColor * spec * atten * 0.25;
    }
    return res;
}

void main() {
    vec4 texSample = texture(uTexture, vTexCoord);
    vec3 albedo = texSample.rgb * uTintColor;
    vec3 norm = normalize(vNormal);
    vec3 viewDir = normalize(uCameraPos - vWorldPos);

    // Subtle gothic moonlight ambient
    vec3 ambientColor = mix(vec3(0.11, 0.12, 0.16), vec3(0.18, 0.14, 0.24), uMabelVision);
    vec3 lighting = ambientColor * uBrightness;

    // 3 closest dynamic manor lights (candles, chandeliers, reading lamps, basement bulbs)
    lighting += calcPointLight(uLight1Pos, uLight1Color, norm, viewDir);
    lighting += calcPointLight(uLight2Pos, uLight2Color, norm, viewDir);
    lighting += calcPointLight(uLight3Pos, uLight3Color, norm, viewDir);

    // Dynamic Flashlight Spotlight (intense hotspot + soft wide spill)
    if (uFlashIntensity > 0.01) {
        vec3 toFlash = uFlashPos - vWorldPos;
        float dist = length(toFlash);
        vec3 lightDir = toFlash / max(dist, 0.001);
        float theta = dot(-lightDir, normalize(uFlashDir));
        float hotspot = clamp((theta - 0.90) / (0.965 - 0.90), 0.0, 1.0);
        float spill = clamp((theta - 0.78) / (0.93 - 0.78), 0.0, 1.0) * 0.45;
        float cone = max(hotspot, spill);
        float atten = 1.0 / (1.0 + 0.08 * dist + 0.028 * dist * dist);
        float diff = max(dot(norm, lightDir), 0.0);

        vec3 flashCol = vec3(1.0, 0.94, 0.82) * uFlashIntensity * cone * atten;
        lighting += flashCol * (diff * 1.55 + 0.14);

        if (uSpecularEnabled > 0.5 && diff > 0.0) {
            vec3 halfVec = normalize(lightDir + viewDir);
            float spec = pow(max(dot(norm, halfVec), 0.0), 32.0);
            lighting += flashCol * spec * 0.30;
        }
    }

    // Cinematic Fresnel rim lighting for realistic 3D characters in darkness
    float fresnel = pow(1.0 - max(dot(norm, viewDir), 0.0), 2.8);
    vec3 rimCol = mix(vec3(0.42, 0.48, 0.62), vec3(0.85, 0.22, 0.32), uMabelVision) * fresnel * uRimStrength;

    vec3 litColor = albedo * lighting + albedo * uEmissive + rimCol;

    if (uMabelVision > 0.01) {
        float luma = dot(litColor, vec3(0.299, 0.587, 0.114));
        vec3 eerieTint = vec3(luma * 0.88, luma * 0.80, luma * 1.06);
        litColor = mix(litColor, mix(eerieTint, litColor, 0.46), uMabelVision);
    }

    // Atmospheric Gothic Distance Fog
    float camDist = length(uCameraPos - vWorldPos);
    float fogFactor = exp(-pow(camDist * uFogDensity, 1.8));
    fogFactor = clamp(fogFactor, 0.0, 1.0);
    vec3 fogColor = mix(vec3(0.026, 0.024, 0.036), vec3(0.055, 0.020, 0.034), uMabelVision);

    fragColor = vec4(mix(fogColor, litColor, fogFactor), 1.0);
}
"""
    }
}
