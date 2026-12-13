package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.createAuraGlowShader
import kotlin.math.PI
import kotlin.math.sin

internal const val DECK_GLOW_SPREAD_FRACTION = 0.28f
private const val DeckGlowDurationMillis = 2800
private const val FallbackGlowLayers = 6

private val AuroraFallbackColors = listOf(
    Color(0xFFFFC940),
    Color(0xFFFF4D9E),
    Color(0xFF8B5CF6),
    Color(0xFF2CE6FF),
    Color(0xFFFFC940),
)

internal fun deckGlowBreath(phase: Float): Float =
    0.92f + 0.08f * sin(phase * 2.0 * PI).toFloat()

@Composable
internal fun BoxScope.DesignDeckGlow(
    cornerRadius: Dp,
    stackShift: Dp = 0.dp,
    modifier: Modifier = Modifier.matchParentSize(),
) {
    val isDark = Design.colors.isDark
    val shader = remember { createAuraGlowShader() }
    val transition = rememberInfiniteTransition(label = "DeckGlow")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(DeckGlowDurationMillis, easing = LinearEasing)),
        label = "DeckGlowPhase",
    )

    Box(
        modifier = modifier.drawBehind {
            val shiftPx = stackShift.toPx().coerceAtLeast(0f)
            val cardWidth = (size.width - shiftPx).coerceAtLeast(1f)
            val cardHeight = (size.height - shiftPx).coerceAtLeast(1f)
            val spread = minOf(cardWidth, cardHeight) * DECK_GLOW_SPREAD_FRACTION
            val cornerPx = cornerRadius.toPx()
            val paint = shader.buildPaint(
                cardWidth = cardWidth,
                cardHeight = cardHeight,
                cornerRadius = cornerPx,
                stackShift = shiftPx,
                spread = spread,
                time = phase,
                isDark = isDark,
            )
            if (paint != null) {
                translate(left = -spread, top = -spread) {
                    drawIntoCanvas { canvas ->
                        canvas.drawRect(
                            left = 0f,
                            top = 0f,
                            right = size.width + spread * 2f,
                            bottom = size.height + spread * 2f,
                            paint = paint,
                        )
                    }
                }
            } else {
                drawFallbackDeckGlow(cardWidth, cardHeight, cornerPx, shiftPx, spread, phase, isDark)
            }
        }
    )
}

private fun DrawScope.drawFallbackDeckGlow(
    cardWidth: Float,
    cardHeight: Float,
    cornerRadius: Float,
    stackShift: Float,
    spread: Float,
    phase: Float,
    isDark: Boolean,
) {
    val breath = deckGlowBreath(phase)
    val baseAlpha = if (isDark) 0.26f else 0.30f
    val center = Offset(size.width / 2f, size.height / 2f)
    val sweep = Brush.sweepGradient(colors = AuroraFallbackColors, center = center)
    for (step in FallbackGlowLayers downTo 1) {
        val fraction = step.toFloat() / FallbackGlowLayers
        val expand = spread * fraction
        val layerAlpha = baseAlpha * (1f - fraction * 0.78f) * breath
        drawRoundRect(
            brush = sweep,
            topLeft = Offset(-expand, stackShift - expand),
            size = Size(cardWidth + expand * 2f, cardHeight + expand * 2f),
            cornerRadius = CornerRadius(cornerRadius + expand),
            alpha = layerAlpha.coerceIn(0f, 1f),
        )
    }
    drawRoundRect(
        brush = sweep,
        topLeft = Offset(-1.5f, stackShift - 1.5f),
        size = Size(cardWidth + 3f, cardHeight + 3f),
        cornerRadius = CornerRadius(cornerRadius + 1.5f),
        alpha = 0.88f * breath,
        style = Stroke(width = (spread * 0.14f).coerceAtLeast(2f)),
    )
}
