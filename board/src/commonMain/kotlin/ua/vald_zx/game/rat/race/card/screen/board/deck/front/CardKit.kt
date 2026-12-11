package ua.vald_zx.game.rat.race.card.screen.board.deck.front

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.screen.design.LocalCardTone

@Immutable
data class CardScale(val unitDp: Dp, val unitTS: TextUnit) {
    val padding: Dp get() = unitDp * 12
    val gap: Dp get() = unitDp * 8
}

@Immutable
data class CardFigure(
    val label: String,
    val value: String,
    val accent: Boolean = false,
)

@Composable
fun BoxWithConstraintsScope.rememberCardScale(): CardScale {
    val cardWidth = max(maxWidth, 100.dp)
    val unitTS = with(LocalDensity.current) { (cardWidth.toPx() / CARD_UNITS).toSp() }
    return CardScale(cardWidth / CARD_UNITS, unitTS)
}

@Composable
fun CardLayout(scale: CardScale, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(scale.padding),
        verticalArrangement = Arrangement.spacedBy(scale.gap),
        content = content,
    )
}

@Composable
fun CardHeader(
    title: String,
    scale: CardScale,
    stamp: (@Composable () -> Unit)? = null,
    caption: (@Composable () -> Unit)? = null,
) {
    Row(verticalAlignment = Alignment.Top) {
        Column(
            modifier = Modifier.weight(1f).padding(end = scale.gap, top = scale.unitDp * 2),
            verticalArrangement = Arrangement.spacedBy(scale.unitDp * 2),
        ) {
            if (title.isNotBlank()) {
                Text(
                    text = title,
                    color = Design.scaffold.onSurface,
                    fontSize = scale.unitTS * 16,
                    lineHeight = scale.unitTS * 20,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = Design.type.title.letterSpacing,
                )
            }
            caption?.invoke()
        }
        stamp?.invoke()
    }
}

@Composable
fun CardDescription(text: String, scale: CardScale, compact: Boolean = false, modifier: Modifier = Modifier) {
    if (text.isBlank()) return
    Text(
        text = text,
        modifier = modifier,
        color = Design.scaffold.onSurface.copy(alpha = 0.86f),
        fontSize = scale.unitTS * (if (compact) 11f else 12.5f),
        lineHeight = scale.unitTS * (if (compact) 15f else 17.5f),
    )
}

@Composable
fun CardNote(text: String, scale: CardScale, modifier: Modifier = Modifier) {
    if (text.isBlank()) return
    Text(
        text = text,
        modifier = modifier.fillMaxWidth(),
        color = Design.scaffold.onSurfaceMuted,
        textAlign = TextAlign.Center,
        fontSize = scale.unitTS * 11,
        lineHeight = scale.unitTS * 15,
    )
}

@Composable
fun CardFigures(figures: List<CardFigure>, scale: CardScale, modifier: Modifier = Modifier) {
    if (figures.isEmpty()) return
    val tone = LocalCardTone.current
    val colors = Design.colors
    val shape = RoundedCornerShape(scale.unitDp * 12)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tone.edge.copy(alpha = if (colors.isDark) 0.12f else 0.08f))
            .border(1.dp, tone.edge.copy(alpha = 0.22f), shape)
            .height(IntrinsicSize.Min)
            .padding(vertical = scale.unitDp * 8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        figures.forEachIndexed { index, figure ->
            if (index > 0) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .width(1.dp)
                        .background(tone.edge.copy(alpha = 0.2f))
                )
            }
            Column(
                modifier = Modifier.weight(1f).padding(horizontal = scale.unitDp * 6),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(scale.unitDp * 2),
            ) {
                BasicText(
                    text = figure.label.trimEnd(':').uppercase(),
                    style = Design.type.micro.copy(
                        color = colors.scaffold.onSurfaceMuted,
                        fontSize = scale.unitTS * 8.5f,
                        lineHeight = scale.unitTS * 11,
                        letterSpacing = Design.type.micro.letterSpacing * 2,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = scale.unitTS * 6, maxFontSize = scale.unitTS * 8.5f),
                )
                BasicText(
                    text = figure.value,
                    style = Design.type.amountMd.copy(
                        color = if (figure.accent) tone.edge else colors.scaffold.onSurface,
                        fontSize = scale.unitTS * 16,
                        lineHeight = scale.unitTS * 20,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = scale.unitTS * 9, maxFontSize = scale.unitTS * 16),
                )
            }
        }
    }
}

@Composable
fun CardActions(scale: CardScale, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = scale.unitDp * 2),
        horizontalArrangement = Arrangement.spacedBy(scale.gap, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun CardChip(text: String, scale: CardScale, color: Color = LocalCardTone.current.edge) {
    Text(
        text = text,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.16f))
            .padding(horizontal = scale.unitDp * 8, vertical = scale.unitDp * 2),
        color = color,
        fontSize = scale.unitTS * 10,
        lineHeight = scale.unitTS * 13,
        fontWeight = FontWeight.Bold,
    )
}

private const val CARD_UNITS = 300f

@Composable
fun CardCallout(text: String, scale: CardScale) {
    val tone = LocalCardTone.current
    val shape = RoundedCornerShape(scale.unitDp * 12)
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(tone.edge.copy(alpha = if (Design.colors.isDark) 0.12f else 0.08f))
            .border(1.dp, tone.edge.copy(alpha = 0.22f), shape)
            .padding(horizontal = scale.unitDp * 10, vertical = scale.unitDp * 8),
        color = Design.scaffold.onSurface,
        textAlign = TextAlign.Center,
        fontSize = scale.unitTS * 12,
        lineHeight = scale.unitTS * 16,
        fontWeight = FontWeight.Bold,
    )
}
