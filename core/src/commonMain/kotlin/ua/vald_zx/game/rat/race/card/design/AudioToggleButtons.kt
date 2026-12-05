package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.AppDataStorageBean
import ua.vald_zx.game.rat.race.card.SoundPack
import ua.vald_zx.game.rat.race.card.appKStore
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.currentSoundPack
import ua.vald_zx.game.rat.race.card.playUiTap
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.sound_pack
import ua.vald_zx.game.rat.race.card.resources.sound_pack_classic
import ua.vald_zx.game.rat.race.card.resources.sound_pack_modern
import ua.vald_zx.game.rat.race.card.resources.sound_pack_retro
import ua.vald_zx.game.rat.race.card.resources.sound_pack_soft
import ua.vald_zx.game.rat.race.card.resources.sound_pack_tech
import ua.vald_zx.game.rat.race.card.updateSoundPack

@Composable
fun SoundPackSelector(modifier: Modifier = Modifier) {
    val coroutineScope = rememberCoroutineScope()
    val selected = currentSoundPack.value
    val colors = Design.colors
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = stringResource(Res.string.sound_pack),
            style = Design.type.body,
            color = colors.scaffold.onSurface,
        )
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            SoundPack.entries.forEach { pack ->
                val isSelected = pack == selected
                Box(
                    modifier = Modifier
                        .clip(DesignShapes.sm)
                        .background(if (isSelected) colors.scaffold.accent else colors.scaffold.surface2)
                        .border(
                            width = 1.dp,
                            color = if (isSelected) colors.scaffold.accent else colors.scaffold.outline,
                            shape = DesignShapes.sm,
                        )
                        .clickableSingle {
                            updateSoundPack(pack, preview = true)
                            coroutineScope.launch {
                                appKStore.update { stored ->
                                    (stored ?: AppDataStorageBean("", null)).copy(soundPack = pack.id)
                                }
                            }
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = pack.localizedName(),
                        style = Design.type.label,
                        color = if (isSelected) colors.scaffold.onAccent else colors.scaffold.onSurface,
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundPack.localizedName(): String = when (this) {
    SoundPack.CLASSIC -> stringResource(Res.string.sound_pack_classic)
    SoundPack.SOFT -> stringResource(Res.string.sound_pack_soft)
    SoundPack.TECH -> stringResource(Res.string.sound_pack_tech)
    SoundPack.MODERN -> stringResource(Res.string.sound_pack_modern)
    SoundPack.RETRO -> stringResource(Res.string.sound_pack_retro)
}
