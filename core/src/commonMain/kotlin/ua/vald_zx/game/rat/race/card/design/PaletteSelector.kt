package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.AppDataStorageBean
import ua.vald_zx.game.rat.race.card.appKStore
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.currentDesignPalette
import ua.vald_zx.game.rat.race.card.playUiTap
import ua.vald_zx.game.rat.race.card.updateDesignPalette
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.design_palette
import ua.vald_zx.game.rat.race.card.resources.palette_amber_gold
import ua.vald_zx.game.rat.race.card.resources.palette_cyber_neon
import ua.vald_zx.game.rat.race.card.resources.palette_emerald
import ua.vald_zx.game.rat.race.card.resources.palette_royal_navy
import ua.vald_zx.game.rat.race.card.resources.palette_ruby_velvet

@Composable
fun DesignPaletteSelector(modifier: Modifier = Modifier) {
    val coroutineScope = rememberCoroutineScope()
    val selected = currentDesignPalette.value
    val colors = Design.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.design_palette),
            style = Design.type.body,
            color = colors.scaffold.onSurface,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DesignPalette.entries.forEach { palette ->
                val isSelected = palette == selected
                val swatch = palette.scaffold(colors.isDark)
                Row(
                    modifier = Modifier
                        .clip(DesignShapes.full)
                        .background(
                            if (isSelected) colors.scaffold.accent.copy(alpha = if (colors.isDark) 0.18f else 0.12f)
                            else colors.scaffold.surface3
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) colors.scaffold.accent else colors.scaffold.outline,
                            shape = DesignShapes.full,
                        )
                        .clickableSingle {
                            updateDesignPalette(palette)
                            playUiTap()
                            coroutineScope.launch {
                                appKStore.update { stored ->
                                    (stored ?: AppDataStorageBean("", null)).copy(designPalette = palette.id)
                                }
                            }
                        }
                        .padding(start = 6.dp, end = 14.dp, top = 6.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(DesignShapes.full)
                            .background(Brush.linearGradient(listOf(swatch.accent, swatch.accentAlt)))
                    )
                    Text(
                        text = palette.localizedName(),
                        style = Design.type.label,
                        color = if (isSelected) colors.scaffold.accent else colors.scaffold.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
fun DesignPaletteCycleButton(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
) {
    val coroutineScope = rememberCoroutineScope()
    val colors = Design.colors
    Box(
        modifier = modifier
            .size(size)
            .clip(DesignShapes.full)
            .background(colors.surfaceSheen)
            .hairline(colors, DesignShapes.full)
            .clickableSingle {
                val next = currentDesignPalette.value.next()
                updateDesignPalette(next)
                playUiTap()
                coroutineScope.launch {
                    appKStore.update { stored ->
                        (stored ?: AppDataStorageBean("", null)).copy(designPalette = next.id)
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = Icons.Rounded.Palette,
            contentDescription = stringResource(Res.string.design_palette),
            tint = colors.scaffold.accent,
            modifier = Modifier.size(size * 0.52f),
        )
    }
}

@Composable
private fun DesignPalette.localizedName(): String = when (this) {
    DesignPalette.EMERALD -> stringResource(Res.string.palette_emerald)
    DesignPalette.ROYAL_NAVY -> stringResource(Res.string.palette_royal_navy)
    DesignPalette.AMBER_GOLD -> stringResource(Res.string.palette_amber_gold)
    DesignPalette.CYBER_NEON -> stringResource(Res.string.palette_cyber_neon)
    DesignPalette.RUBY_VELVET -> stringResource(Res.string.palette_ruby_velvet)
}
