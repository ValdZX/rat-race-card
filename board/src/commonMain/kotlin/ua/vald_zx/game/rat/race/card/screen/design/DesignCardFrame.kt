package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.shared.BoardCardType

val LocalCardTone = staticCompositionLocalOf { SemanticTone(Color.Gray, Color.Gray) }

@Composable
fun DesignCardFrame(
    type: BoardCardType,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = Design.colors
    val tone = type.tone()
    val shape = DesignShapes.lg
    Column(
        modifier = modifier
            .levelCard(colors, shape)
            .glow(tone.edge, shape, strength = CARD_GLOW)
            .clip(shape)
            .background(colors.scaffold.surface1)
            .background(colors.cardWash(tone))
            .border(1.dp, Brush.verticalGradient(listOf(tone.edge.copy(alpha = 0.8f), tone.edge.copy(alpha = 0.25f))), shape),
    ) {
        CardHeaderBand(type, tone)
        CompositionLocalProvider(
            LocalContentColor provides colors.scaffold.onSurface,
            LocalCardTone provides tone,
        ) {
            Box(modifier = Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun CardHeaderBand(type: BoardCardType, tone: SemanticTone) {
    val colors = Design.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.horizontalGradient(listOf(tone.fill, lerp(tone.fill, tone.edge, 0.55f))))
            .drawBehind {
                drawRect(
                    Brush.linearGradient(
                        listOf(Color.White.copy(alpha = 0.18f), Color.Transparent),
                        start = Offset.Zero,
                        end = Offset(size.width * 0.6f, size.height * 2f),
                    )
                )
            }
            .padding(start = 8.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(DesignShapes.full)
                .background(Color.Black.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = type.icon(),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.scaffold.onFill),
                modifier = Modifier.size(14.dp),
            )
        }
        Text(
            text = type.shortLabel().uppercase(),
            style = Design.type.micro.copy(letterSpacing = Design.type.micro.letterSpacing * 2.5f),
            color = colors.scaffold.onFill,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private fun DesignColors.cardWash(tone: SemanticTone): Brush = Brush.verticalGradient(
    0f to tone.edge.copy(alpha = if (isDark) 0.13f else 0.07f),
    0.55f to Color.Transparent,
)

private const val CARD_GLOW = 0.35f
