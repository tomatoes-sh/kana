package app.kana.learn.ui.glass

/**
 * Ultra-light, glare-free AGSL top-edge optical sheen shader for ShaderBrush on API 33+.
 * Eliminates metallic chrome halos and magenta/pink prismatic rings on real Pixel API 37 hardware:
 * computes a single analytic rounded-rect mask with a restrained top meniscus highlight only.
 */
internal const val SPECULAR_LENS_RIM_AGSL: String = """
uniform float2 uSize;
uniform float uRadius;
uniform float uBezelWidth;
uniform float uDispersion;
uniform float uIsDark;
uniform float3 uTintColor;
uniform float uPressBoost;

float sdRoundedBox(float2 p, float2 b, float r) {
    float rr = min(r, min(b.x, b.y));
    float2 q = abs(p) - b + float2(rr);
    return min(max(q.x, q.y), 0.0) + length(max(q, float2(0.0))) - rr;
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(4.0));
    float2 p = fragCoord - halfSize;
    float d = sdRoundedBox(p, halfSize, uRadius);
    float edgeAA = smoothstep(0.8, -0.8, d);
    if (edgeAA <= 0.002) return half4(0.0);

    float normY = clamp((fragCoord.y) / max(uSize.y, 1.0), 0.0, 1.0);
    float topSheen = smoothstep(0.38, 0.0, normY) * (uIsDark > 0.5 ? 0.055 : 0.14);
    float pressGlow = clamp(uPressBoost, 0.0, 1.0) * (uIsDark > 0.5 ? 0.045 : 0.06);

    float alpha = clamp((topSheen + pressGlow) * edgeAA, 0.0, 0.18);
    float3 col = mix(float3(1.0), clamp(uTintColor * 0.25 + float3(0.75), 0.0, 1.0), 0.12);
    return half4(col * alpha, alpha);
}
"""
