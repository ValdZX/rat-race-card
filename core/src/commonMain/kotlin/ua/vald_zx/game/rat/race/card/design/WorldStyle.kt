package ua.vald_zx.game.rat.race.card.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import ua.vald_zx.game.rat.race.card.shared.GeneratedWorldStyle

internal fun parseHexColor(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    if (clean.length != 6) return null
    val rgb = clean.toLongOrNull(16) ?: return null
    return Color((0xFF000000L or rgb).toInt())
}

fun GeneratedWorldStyle.toScaffold(isDark: Boolean): ScaffoldColors? {
    val rawAccent = parseHexColor(accentHex) ?: return null
    val rawBrass = parseHexColor(brassHex) ?: return null
    val rawSurface = parseHexColor(surfaceHex) ?: return null

    return if (isDark) {
        val background = lerp(Color(0xFF08090B), rawSurface, 0.28f)
        val surface1 = lerp(Color(0xFF101216), rawSurface, 0.34f)
        val surface2 = lerp(Color(0xFF181B21), rawSurface, 0.38f)
        val surface3 = lerp(Color(0xFF21252E), rawSurface, 0.42f)
        val surface4 = lerp(Color(0xFF2D333E), rawSurface, 0.44f)
        val outline = lerp(Color(0xFF2E3440), rawSurface, 0.46f)
        val outlineStrong = lerp(Color(0xFF4C5566), rawSurface, 0.42f)
        val accent = if (rawAccent.luminance() < 0.28f) lerp(rawAccent, Color.White, 0.38f) else rawAccent
        val accentDim = lerp(accent, background, 0.32f)
        val brass = if (rawBrass.luminance() < 0.25f) lerp(rawBrass, Color.White, 0.35f) else rawBrass
        ScaffoldColors(
            background = background,
            surface1 = surface1,
            surface2 = surface2,
            surface3 = surface3,
            surface4 = surface4,
            outline = outline,
            outlineStrong = outlineStrong,
            onSurface = lerp(Color(0xFFF4F6FA), rawSurface, 0.06f),
            onSurfaceMuted = lerp(Color(0xFF9EA8B8), rawSurface, 0.16f),
            accent = accent,
            accentAlt = accent.rotateHue(AURORA_HUE_SHIFT),
            accentDim = accentDim,
            onAccent = if (accent.luminance() > 0.42f) Color(0xFF0B1016) else Color(0xFFFFFFFF),
            brass = brass,
            brassInk = if (brass.luminance() > 0.42f) Color(0xFF261A06) else Color(0xFFFFFFFF),
            onFill = Color(0xFFF5F7FA),
            shadow = Color(0xA6000000),
        )
    } else {
        val background = lerp(Color(0xFFF2F4F7), rawSurface, 0.08f)
        val surface1 = lerp(Color(0xFFF6F7F9), rawSurface, 0.06f)
        val surface2 = Color(0xFFFFFFFF)
        val surface3 = lerp(Color(0xFFEEF1F5), rawSurface, 0.08f)
        val surface4 = lerp(Color(0xFFE3E7ED), rawSurface, 0.12f)
        val outline = lerp(Color(0xFFDDE2E9), rawSurface, 0.14f)
        val outlineStrong = lerp(Color(0xFFB9C1CD), rawSurface, 0.2f)
        val accent = if (rawAccent.luminance() > 0.32f) lerp(rawAccent, Color(0xFF0A0D12), 0.38f) else rawAccent
        val accentDim = lerp(accent, Color.White, 0.18f)
        val brass = if (rawBrass.luminance() > 0.38f) lerp(rawBrass, Color(0xFF261A06), 0.35f) else rawBrass
        ScaffoldColors(
            background = background,
            surface1 = surface1,
            surface2 = surface2,
            surface3 = surface3,
            surface4 = surface4,
            outline = outline,
            outlineStrong = outlineStrong,
            onSurface = Color(0xFF10141A),
            onSurfaceMuted = lerp(Color(0xFF4F5866), rawSurface, 0.16f),
            accent = accent,
            accentAlt = accent.rotateHue(AURORA_HUE_SHIFT),
            accentDim = accentDim,
            onAccent = if (accent.luminance() > 0.45f) Color(0xFF0B1016) else Color(0xFFFFFFFF),
            brass = brass,
            brassInk = Color(0xFFFFFFFF),
            onFill = Color(0xFF14181F),
            shadow = Color(0x2E101824),
        )
    }
}

fun GeneratedWorldStyle.toDesignColors(base: DesignColors): DesignColors? {
    val worldScaffold = toScaffold(base.isDark) ?: return null
    return base.copy(scaffold = worldScaffold)
}

private const val AURORA_HUE_SHIFT = 38f

internal fun Color.rotateHue(degrees: Float): Color {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val delta = max - min
    val hue = when {
        delta == 0f -> 0f
        max == red -> 60f * (((green - blue) / delta) % 6f)
        max == green -> 60f * ((blue - red) / delta + 2f)
        else -> 60f * ((red - green) / delta + 4f)
    }
    val saturation = if (max == 0f) 0f else delta / max
    val shifted = ((hue + degrees) % 360f + 360f) % 360f
    return Color.hsv(shifted, saturation, max, alpha)
}
