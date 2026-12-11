package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import ua.vald_zx.game.rat.race.card.components.Rotation
import ua.vald_zx.game.rat.race.card.components.optionalModifier
import ua.vald_zx.game.rat.race.card.components.rotateLayout
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.SemanticTone
import ua.vald_zx.game.rat.race.card.shared.BoardCardType

@Composable
fun DesignCardBack(card: BoardCardType, size: DpSize, isVertical: Boolean, modifier: Modifier) {
    val shortSide = min(size.width, size.height)
    Box(
        modifier = modifier
            .fillMaxSize()
            .cardBackSurface(card.tone(), cardCornerRadius(shortSide), inset = shortSide / 12, edgeWidth = shortSide / 40),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = card.icon(),
            contentDescription = null,
            colorFilter = ColorFilter.tint(Design.scaffold.onFill),
            modifier = Modifier.fillMaxSize().padding(shortSide / 6).alpha(EMBLEM_ALPHA),
        )
        BasicText(
            text = card.shortLabel().uppercase().replace(' ', '\n'),
            style = Design.type.cellLg.copy(
                color = Design.scaffold.onFill,
                textAlign = TextAlign.Center,
                letterSpacing = 0.6.sp,
                lineHeight = 1.05.em,
            ),
            autoSize = TextAutoSize.StepBased(minFontSize = 6.sp, maxFontSize = 20.sp),
            maxLines = 2,
            softWrap = false,
            modifier = Modifier
                .padding(shortSide / 7)
                .optionalModifier(isVertical) { rotateLayout(Rotation.ROT_90) },
        )
    }
}

internal fun cardCornerRadius(shortSide: Dp): Dp = shortSide * CARD_CORNER_FRACTION

internal fun Modifier.cardBackSurface(tone: SemanticTone, cornerRadius: Dp, inset: Dp, edgeWidth: Dp): Modifier {
    val shape = RoundedCornerShape(cornerRadius)
    return clip(shape)
        .drawWithCache {
            val body = Brush.linearGradient(
                listOf(lerp(tone.fill, tone.edge, 0.1f), tone.fill, lerp(tone.fill, Color.Black, 0.22f)),
                start = Offset.Zero,
                end = Offset(size.width, size.height),
            )
            val sheen = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                start = Offset.Zero,
                end = Offset(size.width * 0.55f, size.height * 0.55f),
            )
            val stripeGap = size.minDimension / STRIPES
            val stripeWidth = stripeGap * 0.28f
            val insetPx = inset.toPx()
            val frameRadius = (cornerRadius.toPx() - insetPx).coerceAtLeast(0f)
            val frameStroke = (size.minDimension / 60).coerceAtLeast(1f)
            onDrawBehind {
                drawRect(body)
                clipRect {
                    var x = -size.height
                    while (x < size.width) {
                        drawLine(
                            color = Color.White.copy(alpha = STRIPE_ALPHA),
                            start = Offset(x, size.height),
                            end = Offset(x + size.height, 0f),
                            strokeWidth = stripeWidth,
                        )
                        x += stripeGap
                    }
                }
                drawRect(sheen)
                drawRoundRect(
                    color = Color.White.copy(alpha = FRAME_ALPHA),
                    topLeft = Offset(insetPx, insetPx),
                    size = Size(size.width - insetPx * 2, size.height - insetPx * 2),
                    cornerRadius = CornerRadius(frameRadius),
                    style = Stroke(frameStroke),
                )
            }
        }
        .border(edgeWidth, tone.edge, shape)
}

private const val CARD_CORNER_FRACTION = 0.14f
private const val EMBLEM_ALPHA = 0.16f
private const val STRIPES = 7
private const val STRIPE_ALPHA = 0.05f
private const val FRAME_ALPHA = 0.32f
