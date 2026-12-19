package app.kana.learn.ui.glass

/**
 * Overlay AGSL specular lens rim shader for ShaderBrush on API 33+.
 * Renders crisp Schlick Fresnel bevel lip, dual directional specular catchlights,
 * subtle RGB prismatic edge dispersion, and top meniscus glaze with transparent interior.
 */
internal const val SPECULAR_LENS_RIM_AGSL: String = """
uniform float2 uSize;
uniform float uRadius;
uniform float uBezelWidth;
uniform float uDispersion;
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

float bezelSlope(float t) {
    float tc = clamp(t, 0.015, 0.999);
    float u = 1.0 - tc;
    float u3 = u * u * u;
    float u4 = u3 * u;
    float h = pow(max(1.0 - u4, 0.001), 0.25);
    return clamp(u3 / max(h * h * h, 0.055), 0.0, 4.2);
}

half4 main(float2 fragCoord) {
    float2 halfSize = max(uSize * 0.5, float2(4.0));
    float2 p = fragCoord - halfSize;
    float d = sdSquircleBox(p, halfSize, uRadius);
    float edgeAA = smoothstep(0.9, -0.9, d);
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
    float slope = bezelSlope(t);

    float3 N = normalize(float3(n2 * (slope * 0.54), 1.0));
    float3 V = float3(0.0, 0.0, 1.0);
    float ndotv = clamp(dot(N, V), 0.0, 1.0);
    float fresnel = 0.04 + 0.96 * pow(1.0 - ndotv, 2.8);
    float rimBand = pow(1.0 - t, 2.6);

    float3 H1 = normalize(normalize(float3(-0.60, -0.72, 0.55)) + V);
    float specKey = pow(max(dot(N, H1), 0.0), 38.0);
    float3 H2 = normalize(normalize(float3(0.64, 0.68, 0.44)) + V);
    float specFill = pow(max(dot(N, H2), 0.0), 24.0);

    float topLeftDir = clamp(dot(n2, normalize(float2(-0.68, -0.73))) * 0.5 + 0.5, 0.0, 1.0);
    float botRightDir = clamp(dot(n2, normalize(float2(0.68, 0.73))) * 0.5 + 0.5, 0.0, 1.0);
    float rimSharp = smoothstep(2.4, 0.0, distIn);

    float2 normP = p / max(halfSize, float2(12.0));
    float topMeniscus = smoothstep(0.35, -0.90, normP.y) * (uIsDark > 0.5 ? 0.10 : 0.18);

    float whiteStrength = rimSharp * (0.28 + 0.52 * topLeftDir)
        + rimBand * fresnel * (0.24 + 0.34 * topLeftDir)
        + specKey * (0.64 + uPressBoost * 0.32)
        + topMeniscus;

    float3 prism = float3(
        smoothstep(0.15, 0.85, topLeftDir),
        0.52,
        smoothstep(0.15, 0.85, botRightDir)
    ) * rimBand * fresnel * 0.24 * uDispersion;

    float3 cool = mix(float3(0.84, 0.93, 1.0), uTintColor * 0.50 + float3(0.62), 0.50) *
        (rimSharp * 0.32 * botRightDir + specFill * 0.38);

    float3 color = clamp(float3(whiteStrength) + prism + cool, 0.0, 1.0);
    float alpha = clamp((whiteStrength * 0.72 + (rimSharp + rimBand * fresnel) * 0.28) * edgeAA, 0.0, 0.82);
    return half4(color * alpha, alpha);
}
"""
