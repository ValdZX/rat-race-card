package ua.vald_zx.game.rat.race.card.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.components.optionalModifier

@Composable
fun <T> DesignSegmented(
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    onSelect: (T) -> Unit,
) {
    val colors = Design.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(DesignShapes.full)
            .background(colors.trackSurface)
            .levelBed(colors, DesignShapes.full)
            .border(1.dp, colors.scaffold.outline, DesignShapes.full)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        options.forEach { option ->
            SegmentOption(
                label = label(option),
                selected = option == selected,
                modifier = Modifier.weight(1f),
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun SegmentOption(
    label: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    val selection by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(180),
        label = "SegmentSelection",
    )
    val ink by animateColorAsState(
        targetValue = if (selected) colors.scaffold.onAccent else colors.scaffold.onSurfaceMuted,
        animationSpec = tween(160),
        label = "SegmentInk",
    )
    Box(
        modifier = modifier
            .optionalModifier(selected) { glow(colors.scaffold.accent, DesignShapes.full, strength = 0.7f) }
            .clip(DesignShapes.full)
            .background(colors.accentBrush, alpha = selection)
            .clickableSingle(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = Design.type.label,
            color = ink,
            textAlign = TextAlign.Center,
        )
    }
}

val DesignColors.trackSurface: Color
    get() = if (isDark) scaffold.surface1 else scaffold.surface3
