package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import dev.lennartegb.shadows.boxShadow

private fun Modifier.softShadow(
    color: Color,
    offsetY: Dp,
    blur: Dp,
    spread: Dp,
    shape: Shape,
): Modifier = boxShadow(
    blurRadius = blur,
    color = color,
    spreadRadius = spread,
    offset = DpOffset(0.dp, offsetY),
    shape = shape,
    clip = false,
)

fun Modifier.glow(color: Color, shape: Shape, strength: Float = 1f): Modifier = softShadow(
    color = color.copy(alpha = (color.alpha * GLOW_ALPHA * strength).coerceIn(0f, 1f)),
    offsetY = 6.dp,
    blur = 18.dp,
    spread = (-5).dp,
    shape = shape,
)

fun Modifier.levelBed(colors: DesignColors, shape: Shape): Modifier = boxShadow(
    blurRadius = 6.dp,
    color = colors.scaffold.shadow.copy(alpha = colors.scaffold.shadow.alpha * 0.5f),
    offset = DpOffset(0.dp, 1.dp),
    shape = shape,
    inset = true,
    clip = false,
)

fun Modifier.levelTile(edge: Color, shape: Shape): Modifier = boxShadow(
    blurRadius = 0.dp,
    color = edge.copy(alpha = TILE_CONTACT_ALPHA),
    offset = DpOffset(0.dp, 1.5.dp),
    shape = shape,
    clip = false,
)

fun Modifier.levelCard(colors: DesignColors, shape: Shape): Modifier =
    softShadow(colors.scaffold.shadow, offsetY = 10.dp, blur = 28.dp, spread = (-10).dp, shape = shape)

fun Modifier.levelAffordance(colors: DesignColors, shape: Shape): Modifier =
    glow(colors.scaffold.accent, shape)

fun Modifier.levelSheet(colors: DesignColors, shape: Shape): Modifier =
    softShadow(colors.scaffold.shadow, offsetY = (-8).dp, blur = 28.dp, spread = (-6).dp, shape = shape)

fun Modifier.hairline(colors: DesignColors, shape: Shape, width: Dp = 1.dp): Modifier =
    border(width, colors.hairlineBrush, shape)

val DesignColors.hairlineBrush: Brush
    get() = Brush.verticalGradient(
        listOf(
            if (isDark) Color.White.copy(alpha = 0.10f) else scaffold.outline,
            scaffold.outline,
        )
    )

val DesignColors.surfaceSheen: Brush
    get() = Brush.verticalGradient(
        listOf(
            if (isDark) scaffold.surface3 else scaffold.surface2,
            scaffold.surface2,
        )
    )

val DesignColors.accentBrush: Brush
    get() = Brush.horizontalGradient(listOf(scaffold.accent, scaffold.accentAlt))

fun Modifier.auroraBackdrop(colors: DesignColors): Modifier = this
    .background(colors.scaffold.background)
    .drawBehind {
        val strength = if (colors.isDark) 1f else 0.7f
        drawRect(
            Brush.radialGradient(
                colors = listOf(colors.scaffold.accent.copy(alpha = 0.16f * strength), Color.Transparent),
                center = Offset(size.width * 0.08f, size.height * 0.02f),
                radius = size.maxDimension * 0.62f,
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(colors.scaffold.accentAlt.copy(alpha = 0.13f * strength), Color.Transparent),
                center = Offset(size.width * 0.98f, size.height * 0.9f),
                radius = size.maxDimension * 0.58f,
            )
        )
        drawRect(
            Brush.radialGradient(
                colors = listOf(colors.scaffold.brass.copy(alpha = 0.05f * strength), Color.Transparent),
                center = Offset(size.width * 0.85f, size.height * 0.18f),
                radius = size.maxDimension * 0.35f,
            )
        )
    }

private const val GLOW_ALPHA = 0.42f
private const val TILE_CONTACT_ALPHA = 0.5f
