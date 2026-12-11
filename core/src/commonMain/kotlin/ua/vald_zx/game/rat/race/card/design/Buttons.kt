package ua.vald_zx.game.rat.race.card.design

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.playUiTap

enum class DesignButtonKind { Filled, Tonal, Brass, Text }

private const val PRESSED_SCALE = 0.96f
private const val HOVERED_SCALE = 1.02f

@Composable
fun Modifier.pressScale(interaction: MutableInteractionSource, enabled: Boolean = true): Modifier {
    val pressed by interaction.collectIsPressedAsState()
    val hovered by interaction.collectIsHoveredAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            pressed -> PRESSED_SCALE
            hovered -> HOVERED_SCALE
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 900f),
        label = "PressScale",
    )
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

@Composable
fun DesignButton(
    text: String,
    modifier: Modifier = Modifier,
    kind: DesignButtonKind = DesignButtonKind.Filled,
    enabled: Boolean = true,
    disabledReason: String? = null,
    height: Dp = 50.dp,
    fontSize: TextUnit = 15.sp,
    padding: Dp = 22.dp,
    onClick: () -> Unit,
) {
    val onButtonClick: () -> Unit = {
        playUiTap()
        onClick()
    }

    if (!enabled && disabledReason != null) {
        Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            ButtonSurface(Modifier.fillMaxWidth(), text, kind, enabled, height, fontSize, padding, onButtonClick)
            Text(
                text = disabledReason,
                style = Design.type.micro,
                color = Design.scaffold.onSurfaceMuted,
                modifier = Modifier.padding(top = 6.dp),
                textAlign = TextAlign.Center,
            )
        }
    } else {
        ButtonSurface(modifier, text, kind, enabled, height, fontSize, padding, onButtonClick)
    }
}

@Composable
private fun ButtonSurface(
    modifier: Modifier,
    text: String,
    kind: DesignButtonKind,
    enabled: Boolean,
    height: Dp,
    fontSize: TextUnit,
    padding: Dp,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    val shape: Shape = DesignShapes.full
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .pressScale(interaction, enabled)
            .glowFor(kind, colors, enabled, shape)
            .clip(shape)
            .fillFor(kind, colors, enabled)
            .borderFor(kind, colors, enabled, shape)
            .height(height)
            .clickableSingle(enabled = enabled, interactionSource = interaction, onClick = onClick)
            .padding(horizontal = padding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = Design.type.subtitle,
            color = contentColorFor(kind, colors, enabled),
            textAlign = TextAlign.Center,
            maxLines = 2,
            fontSize = fontSize,
            lineHeight = fontSize * 1.33f,
        )
    }
}

@Composable
fun DesignIconButton(
    icon: ImageVector,
    contentDescription: String,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp,
    tint: Color = Color.Unspecified,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = modifier
            .size(size)
            .pressScale(interaction)
            .clip(DesignShapes.full)
            .background(colors.surfaceSheen)
            .hairline(colors, DesignShapes.full)
            .clickableSingle(interactionSource = interaction, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint.takeOrElse { colors.scaffold.onSurface },
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

private fun Modifier.glowFor(
    kind: DesignButtonKind,
    colors: DesignColors,
    enabled: Boolean,
    shape: Shape,
): Modifier = when {
    !enabled -> this
    kind == DesignButtonKind.Filled -> glow(colors.scaffold.accent, shape)
    kind == DesignButtonKind.Brass -> glow(colors.scaffold.brass, shape)
    else -> this
}

private fun Modifier.fillFor(
    kind: DesignButtonKind,
    colors: DesignColors,
    enabled: Boolean,
): Modifier {
    if (!enabled) {
        return when (kind) {
            DesignButtonKind.Text -> this
            else -> background(colors.inertSurface)
        }
    }
    return when (kind) {
        DesignButtonKind.Filled -> background(colors.accentBrush)
        DesignButtonKind.Brass -> background(
            Brush.horizontalGradient(listOf(colors.scaffold.brass, lerp(colors.scaffold.brass, colors.scaffold.accentAlt, 0.22f)))
        )
        DesignButtonKind.Tonal -> background(colors.surfaceSheen)
        DesignButtonKind.Text -> this
    }
}

private val DesignColors.inertSurface: Color
    get() = if (isDark) scaffold.surface3 else scaffold.surface4

private fun Modifier.borderFor(
    kind: DesignButtonKind,
    colors: DesignColors,
    enabled: Boolean,
    shape: Shape,
): Modifier = when {
    enabled && kind == DesignButtonKind.Tonal -> hairline(colors, shape)
    !enabled && kind != DesignButtonKind.Text -> border(1.dp, colors.scaffold.outline, shape)
    else -> this
}

private fun contentColorFor(
    kind: DesignButtonKind,
    colors: DesignColors,
    enabled: Boolean,
): Color = when {
    !enabled -> colors.scaffold.onSurfaceMuted
    kind == DesignButtonKind.Filled -> colors.scaffold.onAccent
    kind == DesignButtonKind.Brass -> colors.scaffold.brassInk
    kind == DesignButtonKind.Text -> colors.scaffold.accent
    else -> colors.scaffold.onSurface
}
