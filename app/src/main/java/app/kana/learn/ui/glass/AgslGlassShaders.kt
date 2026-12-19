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
    reduceTransparency: Boolean = false,
): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return false
    if (isInspectionMode || reduceMotion || reduceTransparency) return false
    val fp = Build.FINGERPRINT ?: ""
    val model = Build.MODEL ?: ""
    if (fp.equals("robolectric", ignoreCase = true) || model.contains("robolectric", ignoreCase = true)) {
        return false
    }
    return true
}

/**
 * GPU-light 120Hz-safe Android 13+ (API 33..37) AGSL frosted glass backdrop shader.
 * Uses a fast 5-tap micro-frost kernel (zero 24-tap RGB dispersion, zero metallic chrome glare)
 * blended cleanly into Apple iOS-26 smoked #1C1C1E (0.86 alpha) in Dark Mode or frosted
 * #FFFFFF (0.88 alpha) in Light Mode so real Pixel 7 Pro API 37 frames stay well under 8ms.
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

float sdRoundedBox(float2 p, float2 b, float r) {
    float rr = min(r, min(b.x, b.y));
    float2 q = abs(p) - b + float2(rr);
    return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - rr;
}

float3 sampleFrost5(float2 pos, float blurPx) {
    float2 maxC = max(uSize - float2(1.0), float2(1.0));
    float3 c = content.eval(clamp(pos, float2(0.0), maxC)).rgb * 0.40;
    if (blurPx <= 0.25) {
        return content.eval(clamp(pos, float2(0.0), maxC)).rgb;
    }
    float d = min(blurPx, 6.0);
    c += content.eval(clamp(pos + float2(d, d), float2(0.0), maxC)).rgb * 0.15;
    c += content.eval(clamp(pos + float2(-d, d), float2(0.0), maxC)).rgb * 0.15;
    c += content.eval(clamp(pos + float2(d, -d), float2(0.0), maxC)).rgb * 0.15;
    c += content.eval(clamp(pos + float2(-d, -d), float2(0.0), maxC)).rgb * 0.15;
    return c;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(4.0));
    float2 p = fragCoord - halfSize;
    float d = sdRoundedBox(p, halfSize, uRadius);
    float edgeAA = smoothstep(0.8, -0.8, d);
    if (edgeAA <= 0.002) return half4(0.0);

    float3 frosted = sampleFrost5(fragCoord, uBlur * 0.55);
    float3 targetFill;
    float baseAlpha;
    if (uIsTinted > 0.5) {
        targetFill = mix(frosted, uTintColor, 0.78);
        baseAlpha = uIsDark > 0.5 ? 0.86 : 0.88;
    } else if (uIsDark > 0.5) {
        // Smoked translucent Apple iOS-26 #1C1C1E at 0.86 alpha
        float3 smoked = float3(0.1098, 0.1098, 0.1176);
        targetFill = mix(frosted, smoked, 0.76);
        baseAlpha = 0.86;
    } else {
        // Frosted Apple iOS-26 #FFFFFF at 0.88 alpha
        targetFill = mix(frosted, float3(1.0, 1.0, 1.0), 0.78);
        baseAlpha = 0.88;
    }

    // Whisper-subtle top meniscus glaze (zero metallic chrome glare)
    float normY = clamp(fragCoord.y / max(uSize.y, 1.0), 0.0, 1.0);
    float topSheen = smoothstep(0.36, 0.0, normY) * (uIsDark > 0.5 ? 0.04 : 0.09);
    float pressLift = clamp(uPressBoost, 0.0, 1.0) * (uIsDark > 0.5 ? 0.04 : 0.03);
    float3 lit = clamp(targetFill + float3(topSheen + pressLift), 0.0, 1.0);

    float outAlpha = clamp(edgeAA * baseAlpha, 0.0, 1.0);
    return half4(lit * outAlpha, outAlpha);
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
