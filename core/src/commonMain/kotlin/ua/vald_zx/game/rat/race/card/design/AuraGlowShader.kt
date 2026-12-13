package ua.vald_zx.game.rat.race.card.design

import androidx.compose.ui.graphics.Paint

internal const val AURA_GLOW_SKSL = """
uniform float2 uCardSize;
uniform float uCornerRadius;
uniform float uStackShift;
uniform float uSpread;
uniform float uTime;
uniform float uIsDark;

float sdRoundBox(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - halfSize + float2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float sdDeckStack(float2 p, float2 cardHalf, float r, float shift) {
    float h = shift * 0.5;
    float dFront = sdRoundBox(p - float2(-h, h), cardHalf, r);
    float dMid = sdRoundBox(p, cardHalf, r);
    float dBack = sdRoundBox(p - float2(h, -h), cardHalf, r);
    return min(dFront, min(dMid, dBack));
}

float3 auroraPalette(float t, float isDark) {
    float3 a = mix(float3(0.50, 0.42, 0.56), float3(0.58, 0.52, 0.64), isDark);
    float3 b = mix(float3(0.48, 0.42, 0.44), float3(0.42, 0.42, 0.36), isDark);
    float3 d = float3(0.02, 0.30, 0.58);
    return clamp(a + b * cos(6.2831853 * (t + d)), 0.0, 1.0);
}

half4 main(float2 fragCoord) {
    float2 totalSize = uCardSize + float2(uStackShift);
    float2 center = totalSize * 0.5 + float2(uSpread);
    float2 p = fragCoord - center;

    float d = sdDeckStack(p, uCardSize * 0.5, uCornerRadius, uStackShift);

    float spread = max(uSpread, 1.0);
    float t = clamp(d / spread, 0.0, 1.0);
    float edgeFade = 1.0 - smoothstep(0.52, 1.0, t);

    float angle = atan(p.y, p.x);
    float normAngle = angle / 6.2831853;
    float phase = uTime * 6.2831853;

    float orbitA = 0.5 + 0.5 * sin(angle * 2.0 - phase + d * 0.07);
    float orbitB = 0.5 + 0.5 * sin(angle * 3.0 + phase * 2.0 - d * 0.05);
    float wisp = 0.5 + 0.5 * sin(angle * 5.0 - phase * 2.0 + sin(angle * 2.0 + phase) * 1.1);
    float energy = 0.45 * orbitA + 0.35 * orbitB + 0.20 * wisp;

    float breath = 0.92 + 0.08 * sin(phase);
    float outside = max(d, 0.0);

    float rim = exp(-outside / (spread * 0.085));
    float core = exp(-outside / (spread * (0.19 + 0.07 * energy)));
    float auraWidth = mix(0.32, 0.42, uIsDark);
    float aura = exp(-outside / (spread * (auraWidth + 0.20 * energy))) * (0.55 + 0.60 * energy);
    float comet = pow(clamp(orbitA * 0.65 + orbitB * 0.35, 0.0, 1.0), 3.0)
        * exp(-outside / (spread * 0.25));

    float colorT = normAngle - uTime + 0.10 * sin(angle * 2.0 + phase) + t * 0.14;
    float3 baseColor = auroraPalette(colorT, uIsDark);
    float3 highlightTint = mix(float3(1.0, 0.96, 0.88), float3(1.0, 0.99, 0.96), uIsDark);
    float3 color = mix(baseColor, highlightTint, clamp(rim * mix(0.45, 0.68, uIsDark) + comet * 0.32, 0.0, 0.85));

    float alphaScale = mix(0.92, 1.0, uIsDark);
    float intensity = (rim * 0.72 + core * 0.62 + aura * 0.52 + comet * 0.55) * breath * edgeFade * alphaScale;
    float alpha = clamp(intensity, 0.0, 1.0);

    return half4(color * alpha, alpha);
}
"""

interface AuraGlowShader {
    fun buildPaint(
        cardWidth: Float,
        cardHeight: Float,
        cornerRadius: Float,
        stackShift: Float,
        spread: Float,
        time: Float,
        isDark: Boolean,
    ): Paint?
}

expect fun createAuraGlowShader(): AuraGlowShader
