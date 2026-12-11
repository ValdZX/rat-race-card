package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.splitDecimal
import ua.vald_zx.game.rat.race.card.formatAmount

@Composable
fun ValueField(
    label: String,
    amount: Long,
    modifier: Modifier = Modifier,
    tone: SemanticTone? = null,
    signed: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val colors = Design.colors
    val type = Design.type
    val marker = tone?.edge ?: colors.scaffold.outlineStrong
    val numberColor = tone?.edge ?: colors.scaffold.onSurface
    Row(
        modifier = modifier
            .height(68.dp)
            .clip(DesignShapes.lg)
            .background(colors.surfaceSheen)
            .background(
                Brush.horizontalGradient(
                    listOf(marker.copy(alpha = if (colors.isDark) 0.10f else 0.07f), Color.Transparent)
                )
            )
            .hairline(colors, DesignShapes.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    Modifier
                        .size(6.dp)
                        .clip(DesignShapes.full)
                        .background(marker)
                )
                Text(
                    text = label,
                    style = type.label,
                    color = colors.scaffold.onSurfaceMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = amount.formatSigned(signed),
                style = type.amountMd,
                color = numberColor,
                maxLines = 1,
                softWrap = false,
            )
        }
        if (trailing != null) {
            Box(Modifier.padding(end = 12.dp)) { trailing() }
        }
    }
}

fun Long.formatSigned(signed: Boolean = true, withCurrency: Boolean = true): String {
    val magnitude = if (this < 0) -this else this
    val amount = if (withCurrency) magnitude.formatAmount() else magnitude.splitDecimal()
    val body = if (this < 0) "−$amount" else amount
    return if (signed && this > 0) "+$body" else body
}

@Composable
fun DesignSectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = Design.type.label,
        color = Design.scaffold.onSurfaceMuted,
        modifier = modifier.padding(top = 8.dp, bottom = 4.dp),
    )
}

@Composable
fun BrassToken(
    label: String,
    amount: Long,
    modifier: Modifier = Modifier,
) {
    val colors = Design.colors
    Row(
        modifier = modifier
            .height(24.dp)
            .glow(colors.scaffold.brass, DesignShapes.full, strength = 0.6f)
            .clip(DesignShapes.full)
            .background(colors.scaffold.brass)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(label, style = Design.type.micro, color = colors.scaffold.brassInk)
        Text("+${amount.formatAmount()}", style = Design.type.monoMeta, color = colors.scaffold.brassInk)
    }
}

@Composable
fun DesignChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    repeatable: Boolean = false,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    val shape = DesignShapes.full
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction)
            .clip(shape)
            .background(
                if (selected) colors.scaffold.accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
                else colors.scaffold.surface3
            )
            .border(
                width = 1.dp,
                color = if (selected) colors.scaffold.accent else colors.scaffold.outline,
                shape = shape,
            )
            .then(
                if (repeatable) Modifier.clickable(interactionSource = interaction, indication = null, onClick = onClick)
                else Modifier.clickableSingle(interactionSource = interaction, onClick = onClick)
            )
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = Design.type.label,
            color = if (selected) colors.scaffold.accent else colors.scaffold.onSurface,
            maxLines = 1,
        )
    }
}

@Composable
fun DesignFormError(
    message: String,
    modifier: Modifier = Modifier,
) {
    val tone = Design.semantic.negative
    Box(
        modifier = modifier
            .clip(DesignShapes.sm)
            .background(tone.edge.copy(alpha = 0.12f))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = message,
            style = Design.type.label,
            color = tone.edge,
        )
    }
}
