package app.kana.learn.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect

internal fun isAgslSupportedRuntime(
    isInspectionMode: Boolean,
    reduceMotion: Boolean,
): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
    if (isInspectionMode || reduceMotion) return false
    val fp = Build.FINGERPRINT ?: ""
    val model = Build.MODEL ?: ""
    if (fp.equals("robolectric", ignoreCase = true) || model.contains("robolectric", ignoreCase = true)) {
        return false
    }
    return true
}

/**
 * Android 13+ (API 33+) AGSL Liquid Glass backdrop shader.
 * Implements continuous squircle SDF, convex bezel heightfield h(t) = (1 - (1 - t)^4)^(1/4),
 * Snell's Law RGB chromatic dispersion refraction, 8-tap Golden-Angle Vogel disk frost,
 * Beer-Lambert optical tinting, Schlick Fresnel wrap, and dual directional specular rim.
 */
internal const val BACKDROP_LIQUID_GLASS_AGSL: String = """
uniform shader content;
uniform float2 uSize;
uniform float uRadius;
uniform float uBezelWidth;
uniform float uRefract;
uniform float uDispersion;
uniform float uBlur;
uniform float uIsTinted;
uniform float uIsDark;
uniform float3 uTintColor;
uniform float uPressBoost;

float sdSquircleBox(float2 p, float2 b, float r) {
    float rr = min(r, min(b.x, b.y));
    float2 q = abs(p) - b + float2(rr);
    float pillFactor = smoothstep(0.55, 0.96, rr / max(min(b.x, b.y), 1.0));
    float expN = mix(2.65, 2.0, pillFactor);
    float2 m = max(q, float2(0.0));
    float cornerDist = pow(pow(m.x, expN) + pow(m.y, expN), 1.0 / expN);
    return min(max(q.x, q.y), 0.0) + cornerDist - rr;
}

float bezelHeight(float t) {
    float u = 1.0 - clamp(t, 0.0, 1.0);
    float u4 = u * u * u * u;
    return pow(max(1.0 - u4, 0.0001), 0.25);
}

float bezelSlope(float t) {
    float tc = clamp(t, 0.015, 0.999);
    float u = 1.0 - tc;
    float u3 = u * u * u;
    float u4 = u3 * u;
    float h = pow(max(1.0 - u4, 0.001), 0.25);
    return clamp(u3 / max(h * h * h, 0.055), 0.0, 4.2);
}

float3 snellRefract(float3 I, float3 N, float eta) {
    float cosi = dot(N, I);
    float k = 1.0 - eta * eta * (1.0 - cosi * cosi);
    if (k < 0.0) return float3(0.0, 0.0, -1.0);
    return eta * I - (eta * cosi + sqrt(k)) * N;
}

float3 sampleFrosted(float2 basePx, float blurPx) {
    float2 maxCoord = max(uSize - float2(1.0), float2(1.0));
    if (blurPx <= 0.1) {
        return content.eval(clamp(basePx, float2(0.0), maxCoord)).rgb;
    }
    const float GOLDEN_ANGLE = 2.39996323;
    float3 acc = float3(0.0);
    float wSum = 0.0;
    for (int i = 0; i < 8; i++) {
        float fi = float(i);
        float rad = sqrt((fi + 0.5) / 8.0) * blurPx;
        float ang = fi * GOLDEN_ANGLE;
        float2 off = float2(cos(ang), sin(ang)) * rad;
        float2 uv = clamp(basePx + off, float2(0.0), maxCoord);
        float w = 1.0 - 0.30 * (fi / 8.0);
        acc += content.eval(uv).rgb * w;
        wSum += w;
    }
    return acc / max(wSum, 0.001);
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(4.0));
    float2 p = fragCoord - halfSize;
    float d = sdSquircleBox(p, halfSize, uRadius);
    float edgeAA = smoothstep(1.0, -0.8, d);
    if (edgeAA <= 0.002) return half4(0.0);

    float eps = 0.75;
    float2 grad = float2(
        sdSquircleBox(p + float2(eps, 0.0), halfSize, uRadius) - sdSquircleBox(p - float2(eps, 0.0), halfSize, uRadius),
        sdSquircleBox(p + float2(0.0, eps), halfSize, uRadius) - sdSquircleBox(p - float2(0.0, eps), halfSize, uRadius)
    );
    float gLen = length(grad);
    float2 n2 = gLen > 0.0001 ? (grad / gLen) : float2(0.0, -1.0);

    float bw = clamp(uBezelWidth, 6.0, min(halfSize.x, halfSize.y) * 0.94);
    float distIn = max(-d, 0.0);
    float t = clamp(distIn / bw, 0.0, 1.0);
    float h = bezelHeight(t);
    float slope = bezelSlope(t);

    float2 normP = p / max(halfSize, float2(12.0));
    float2 domeTilt = normP * 0.095 * uRefract;
    float3 N = normalize(float3(n2 * (slope * 0.56 * uRefract) + domeTilt, 1.0));
    float3 V = float3(0.0, 0.0, 1.0);
    float3 I = -V;

    float iorG = 1.50;
    float dispDelta = 0.048 * uDispersion;
    float3 rayR = snellRefract(I, N, 1.0 / max(1.12, iorG - dispDelta));
    float3 rayG = snellRefract(I, N, 1.0 / iorG);
    float3 rayB = snellRefract(I, N, 1.0 / (iorG + dispDelta * 1.18));

    float thick = (12.0 + bw * 1.08) * (0.28 + 0.72 * h) * (0.65 + 0.45 * uRefract);
    float2 offR = (rayR.xy / max(0.24, -rayR.z)) * thick;
    float2 offG = (rayG.xy / max(0.24, -rayG.z)) * thick;
    float2 offB = (rayB.xy / max(0.24, -rayB.z)) * thick;

    float localBlur = uBlur * mix(0.25, 1.0, smoothstep(0.05, 0.72, t));
    float3 refracted = float3(
        sampleFrosted(fragCoord + offR, localBlur).r,
        sampleFrosted(fragCoord + offG, localBlur).g,
        sampleFrosted(fragCoord + offB, localBlur).b
    );

    float lum = dot(refracted, float3(0.2126, 0.7152, 0.0722));
    refracted = mix(float3(lum), refracted, 1.14);

    float3 glassBody;
    if (uIsTinted > 0.5) {
        float optPath = 0.90 + 0.65 * (1.0 - t);
        float3 absorb = float3(1.0) - uTintColor;
        float3 transmitted = refracted * exp(-absorb * (1.40 * optPath));
        float3 deepTint = uTintColor * (uIsDark > 0.5 ? 0.64 : 0.78);
        glassBody = mix(transmitted * 0.80, deepTint, 0.52) + uTintColor * (0.12 * (1.0 - t));
    } else {
        float3 clearVeil = uIsDark > 0.5 ? float3(0.11, 0.15, 0.25) : float3(0.99, 0.985, 0.975);
        glassBody = mix(refracted, clearVeil, uIsDark > 0.5 ? 0.34 : 0.30);
    }

    float ndotv = clamp(dot(N, V), 0.0, 1.0);
    float fresnel = 0.04 + 0.96 * pow(1.0 - ndotv, 2.8);
    float rimBand = pow(1.0 - t, 2.6);

    float3 H1 = normalize(normalize(float3(-0.60, -0.72, 0.55)) + V);
    float specKeySharp = pow(max(dot(N, H1), 0.0), 42.0);
    float specKeyBroad = pow(max(dot(N, H1), 0.0), 9.0);
    float3 H2 = normalize(normalize(float3(0.64, 0.68, 0.44)) + V);
    float specFill = pow(max(dot(N, H2), 0.0), 26.0);

    float topLeftDir = clamp(dot(n2, normalize(float2(-0.68, -0.73))) * 0.5 + 0.5, 0.0, 1.0);
    float botRightDir = clamp(dot(n2, normalize(float2(0.68, 0.73))) * 0.5 + 0.5, 0.0, 1.0);
    float rimSharp = smoothstep(2.5, 0.0, distIn);

    float3 rimLight = float3(1.0) * (rimSharp * (0.32 + 0.54 * topLeftDir) + rimBand * fresnel * (0.28 + 0.42 * topLeftDir));
    float3 coolRim = mix(float3(0.84, 0.93, 1.0), uTintColor * 0.55 + float3(0.65), 0.50) * (rimSharp * 0.38 * botRightDir + specFill * 0.48);
    float3 prismEdge = float3(smoothstep(0.15, 0.85, topLeftDir), 0.55, smoothstep(0.15, 0.85, botRightDir)) * rimBand * fresnel * 0.22 * uDispersion;
    float topMeniscus = smoothstep(0.45, -0.85, normP.y) * (uIsDark > 0.5 ? 0.08 : 0.14);

    float3 lit = glassBody
        + float3(1.0) * (specKeySharp * (0.72 + uPressBoost * 0.34) + specKeyBroad * 0.11)
        + rimLight * (0.58 + uPressBoost * 0.24)
        + coolRim + prismEdge + float3(1.0) * topMeniscus;

    float outerHairline = smoothstep(1.35, 0.0, abs(d)) * (uIsDark > 0.5 ? 0.18 : 0.12);
    lit = mix(lit, uIsDark > 0.5 ? float3(1.0) : float3(0.10, 0.14, 0.22), outerHairline * (1.0 - topLeftDir * 0.65));

    float outAlpha = clamp(edgeAA * (uIsDark > 0.5 ? 0.90 : 0.92), 0.0, 1.0);
    return half4(clamp(lit, 0.0, 1.0) * outAlpha, outAlpha);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun createBackdropLiquidGlassEffect(
    widthPx: Float,
    heightPx: Float,
    radiusPx: Float,
    bezelWidthPx: Float,
    refractStrength: Float,
    dispersion: Float,
    blurPx: Float,
    isTinted: Boolean,
    isDark: Boolean,
    tintColor: Color,
    pressBoost: Float,
): androidx.compose.ui.graphics.RenderEffect? = runCatching {
    val shader = RuntimeShader(BACKDROP_LIQUID_GLASS_AGSL)
    shader.setFloatUniform("uSize", widthPx.coerceAtLeast(8f), heightPx.coerceAtLeast(8f))
    shader.setFloatUniform("uRadius", radiusPx)
    shader.setFloatUniform("uBezelWidth", bezelWidthPx)
    shader.setFloatUniform("uRefract", refractStrength)
    shader.setFloatUniform("uDispersion", dispersion)
    shader.setFloatUniform("uBlur", blurPx)
    shader.setFloatUniform("uIsTinted", if (isTinted) 1f else 0f)
    shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
    shader.setFloatUniform("uTintColor", tintColor.red, tintColor.green, tintColor.blue)
    shader.setFloatUniform("uPressBoost", pressBoost)
    RenderEffect.createRuntimeShaderEffect(shader, "content").asComposeRenderEffect()
}.getOrNull()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun createSpecularRimBrush(
    widthPx: Float,
    heightPx: Float,
    radiusPx: Float,
    bezelWidthPx: Float,
    dispersion: Float,
    isDark: Boolean,
    tintColor: Color,
    pressBoost: Float,
): ShaderBrush? = runCatching {
    val shader = RuntimeShader(SPECULAR_LENS_RIM_AGSL)
    shader.setFloatUniform("uSize", widthPx.coerceAtLeast(8f), heightPx.coerceAtLeast(8f))
    shader.setFloatUniform("uRadius", radiusPx)
    shader.setFloatUniform("uBezelWidth", bezelWidthPx)
    shader.setFloatUniform("uDispersion", dispersion)
    shader.setFloatUniform("uIsDark", if (isDark) 1f else 0f)
    shader.setFloatUniform("uTintColor", tintColor.red, tintColor.green, tintColor.blue)
    shader.setFloatUniform("uPressBoost", pressBoost)
    ShaderBrush(shader)
}.getOrNull()
