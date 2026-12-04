package ua.vald_zx.game.rat.race.card.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.AppDataStorageBean
import ua.vald_zx.game.rat.race.card.appKStore
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.musicEnabled
import ua.vald_zx.game.rat.race.card.playUiTap
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.music_background
import ua.vald_zx.game.rat.race.card.resources.sound
import ua.vald_zx.game.rat.race.card.soundEnabled
import ua.vald_zx.game.rat.race.card.updateMusicEnabled

@Composable
fun AudioToggleButtons(
    modifier: Modifier = Modifier,
    buttonSize: Dp = 36.dp,
    spacing: Dp = 6.dp,
) {
    val coroutineScope = rememberCoroutineScope()
    val isMusicOn = musicEnabled.value
    val isSoundOn = soundEnabled.value

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AudioToggleIconButton(
            icon = if (isMusicOn) Icons.Rounded.MusicNote else Icons.Rounded.MusicOff,
            contentDescription = stringResource(Res.string.music_background),
            active = isMusicOn,
            size = buttonSize,
            onClick = {
                val next = !isMusicOn
                updateMusicEnabled(next)
                playUiTap()
                coroutineScope.launch {
                    appKStore.update { stored ->
                        (stored ?: AppDataStorageBean("", null)).copy(music = next)
                    }
                }
            },
        )
        AudioToggleIconButton(
            icon = if (isSoundOn) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
            contentDescription = stringResource(Res.string.sound),
            active = isSoundOn,
            size = buttonSize,
            onClick = {
                val next = !isSoundOn
                soundEnabled.value = next
                if (next) playUiTap()
                coroutineScope.launch {
                    appKStore.update { stored ->
                        (stored ?: AppDataStorageBean("", null)).copy(sound = next)
                    }
                }
            },
        )
    }
}

@Composable
private fun AudioToggleIconButton(
    icon: ImageVector,
    contentDescription: String,
    active: Boolean,
    size: Dp,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    Box(
        modifier = Modifier
            .size(size)
            .clip(DesignShapes.sm)
            .background(if (active) colors.scaffold.surface2 else colors.scaffold.surface3)
            .border(
                width = 1.dp,
                color = if (active) colors.scaffold.outlineStrong else colors.scaffold.outline,
                shape = DesignShapes.sm,
            )
            .clickableSingle(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) colors.scaffold.accent else colors.scaffold.onSurfaceMuted,
            modifier = Modifier.size(size * 0.56f),
        )
    }
}
