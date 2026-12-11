package ua.vald_zx.game.rat.race.card.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.components.optionalModifier
import ua.vald_zx.game.rat.race.card.playUiTap

@Composable
fun DesignCard(
    modifier: Modifier = Modifier,
    tone: Color? = null,
    outline: Color? = null,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(10.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = Design.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .pressScale(interaction, onClick != null)
            .clip(DesignShapes.lg)
            .background(colors.surfaceSheen)
            .optionalModifier(tone != null) {
                background(Brush.horizontalGradient(listOf(tone!!.copy(alpha = colors.toneWash), Color.Transparent)))
            }
            .then(
                if (outline != null) Modifier.border(1.dp, outline, DesignShapes.lg)
                else Modifier.hairline(colors, DesignShapes.lg)
            )
            .optionalModifier(onClick != null) {
                clickableSingle(interactionSource = interaction) { onClick?.invoke() }
            }
            .padding(contentPadding),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

val DesignColors.toneWash: Float
    get() = if (isDark) 0.12f else 0.08f

@Composable
fun DesignMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    valueColor: Color = Design.scaffold.onSurface,
    valueStyle: TextStyle = Design.type.subtitle,
    caption: String? = null,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = Design.type.label,
            color = Design.scaffold.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = value,
            style = valueStyle,
            color = valueColor,
            maxLines = 1,
            softWrap = false,
        )
        if (caption != null) {
            Text(
                text = caption,
                style = Design.type.monoMeta,
                color = Design.scaffold.onSurfaceMuted,
                maxLines = 2,
            )
        }
    }
}

@Composable
fun DesignBadge(
    text: String,
    tone: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(DesignShapes.full)
            .background(tone.copy(alpha = 0.16f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(text = text, style = Design.type.micro, color = tone, maxLines = 1)
    }
}

@Composable
fun DesignEmptyState(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier,
) {
    val colors = Design.colors
    Column(
        modifier = modifier.fillMaxWidth().padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(DesignShapes.full)
                .background(colors.scaffold.accent.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = colors.scaffold.accent, modifier = Modifier.size(26.dp))
        }
        Text(
            text = text,
            style = Design.type.body,
            color = colors.scaffold.onSurfaceMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun DesignTabs(
    titles: List<String>,
    selected: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    val colors = Design.colors
    Row(
        modifier = modifier
            .horizontalScroll(rememberScrollState())
            .clip(DesignShapes.full)
            .background(colors.trackSurface)
            .border(1.dp, colors.scaffold.outline, DesignShapes.full)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        titles.forEachIndexed { index, title ->
            DesignTab(title = title, selected = index == selected, onClick = { onSelect(index) })
        }
    }
}

@Composable
private fun DesignTab(title: String, selected: Boolean, onClick: () -> Unit) {
    val colors = Design.colors
    val fill by animateColorAsState(
        targetValue = if (selected) colors.scaffold.surface2 else Color.Transparent,
        animationSpec = tween(180),
        label = "TabFill",
    )
    val ink by animateColorAsState(
        targetValue = if (selected) colors.scaffold.onSurface else colors.scaffold.onSurfaceMuted,
        animationSpec = tween(180),
        label = "TabInk",
    )
    Box(
        modifier = Modifier
            .optionalModifier(selected) { levelCard(colors, DesignShapes.full) }
            .clip(DesignShapes.full)
            .background(fill)
            .optionalModifier(selected) { hairline(colors, DesignShapes.full) }
            .clickableSingle {
                playUiTap()
                onClick()
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text = title, style = Design.type.label, color = ink, maxLines = 1)
    }
}

@Composable
fun DesignActionTile(
    icon: ImageVector,
    label: String,
    tone: Color,
    modifier: Modifier = Modifier,
    iconSize: Dp = 22.dp,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = modifier
            .heightIn(min = 96.dp)
            .pressScale(interaction)
            .clip(DesignShapes.lg)
            .background(colors.surfaceSheen)
            .background(Brush.verticalGradient(listOf(tone.copy(alpha = colors.toneWash), Color.Transparent)))
            .hairline(colors, DesignShapes.lg)
            .clickableSingle(interactionSource = interaction) {
                playUiTap()
                onClick()
            }
            .padding(horizontal = 8.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(DesignShapes.full)
                .background(tone.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tone, modifier = Modifier.size(iconSize))
        }
        Text(
            text = label,
            style = Design.type.label,
            color = colors.scaffold.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun DesignTileGrid(
    columns: Int,
    modifier: Modifier = Modifier,
    spacing: Dp = 8.dp,
    tiles: List<@Composable (Modifier) -> Unit>,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        tiles.chunked(columns).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(spacing),
            ) {
                row.forEach { tile -> tile(Modifier.weight(1f).fillMaxHeight()) }
                repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}
