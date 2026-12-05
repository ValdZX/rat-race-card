package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import io.github.sudarshanmhasrup.localina.api.LocaleUpdater
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.di.RaceRatConnection
import ua.vald_zx.game.rat.race.card.resources.continue_generation
import ua.vald_zx.game.rat.race.card.AppDataStorageBean
import ua.vald_zx.game.rat.race.card.appKStore
import ua.vald_zx.game.rat.race.card.autoTakeCardEnabled
import ua.vald_zx.game.rat.race.card.clientVersion
import ua.vald_zx.game.rat.race.card.musicEnabled
import ua.vald_zx.game.rat.race.card.soundEnabled
import ua.vald_zx.game.rat.race.card.updateMusicEnabled
import ua.vald_zx.game.rat.race.card.components.ClosableBottomSheetContainer
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.design.DesignButton
import ua.vald_zx.game.rat.race.card.design.DesignButtonKind
import ua.vald_zx.game.rat.race.card.design.DesignMessageDialog
import ua.vald_zx.game.rat.race.card.design.DesignPaletteSelector
import ua.vald_zx.game.rat.race.card.design.DesignToggleRow
import ua.vald_zx.game.rat.race.card.design.SoundPackSelector
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.screen.board.LocalBoardPlayers
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.dark_theme
import ua.vald_zx.game.rat.race.card.resources.language
import ua.vald_zx.game.rat.race.card.resources.new_design
import ua.vald_zx.game.rat.race.card.resources.online_settings
import ua.vald_zx.game.rat.race.card.resources.player_token_color
import ua.vald_zx.game.rat.race.card.resources.auto_take_card
import ua.vald_zx.game.rat.race.card.resources.bot_add_conservative
import ua.vald_zx.game.rat.race.card.resources.bot_add_speculator
import ua.vald_zx.game.rat.race.card.resources.bot_remove
import ua.vald_zx.game.rat.race.card.resources.bots_section
import ua.vald_zx.game.rat.race.card.resources.cancel
import ua.vald_zx.game.rat.race.card.resources.music_background
import ua.vald_zx.game.rat.race.card.resources.rebirth_player
import ua.vald_zx.game.rat.race.card.resources.rebirth_player_confirm_body
import ua.vald_zx.game.rat.race.card.resources.rebirth_player_confirm_title
import ua.vald_zx.game.rat.race.card.resources.restart_game
import ua.vald_zx.game.rat.race.card.resources.restart_game_confirm_body
import ua.vald_zx.game.rat.race.card.resources.restart_game_confirm_title
import ua.vald_zx.game.rat.race.card.resources.sound
import ua.vald_zx.game.rat.race.card.resources.world_style_toggle
import ua.vald_zx.game.rat.race.card.resources.yes
import ua.vald_zx.game.rat.race.card.shared.BotProfile
import ua.vald_zx.game.rat.race.card.shared.isBot
import ua.vald_zx.game.rat.race.card.shared.pointerColors
import ua.vald_zx.game.rat.race.card.theme.LocalThemeIsDark

class OnlineSettingsScreen(private val vm: BoardViewModel) : Screen {
    @Composable
    override fun Content() {
        val state by vm.uiState.collectAsState()
        val allPlayers by LocalBoardPlayers.current.collectAsState()
        val coroutineScope = rememberCoroutineScope()
        var isDark by LocalThemeIsDark.current
        var selectedColor by remember(state.player.id) {
            mutableStateOf(state.player.attrs.color)
        }
        LaunchedEffect(state.player.attrs.color) {
            selectedColor = state.player.attrs.color
        }

        ClosableBottomSheetContainer {
            Text(
                text = stringResource(Res.string.online_settings),
                style = Design.type.title,
                color = Design.scaffold.onSurface,
            )

            DesignToggleRow(
                label = stringResource(Res.string.dark_theme),
                checked = isDark,
                onCheckedChange = { enabled ->
                    isDark = enabled
                    coroutineScope.launch {
                        appKStore.update { stored ->
                            (stored ?: AppDataStorageBean("", null)).copy(theme = enabled)
                        }
                    }
                },
            )

            DesignPaletteSelector()

            if (state.board.generatedBalance?.anchor?.style != null) {
                DesignToggleRow(
                    label = stringResource(Res.string.world_style_toggle),
                    checked = ua.vald_zx.game.rat.race.card.worldStyleEnabled.value,
                    onCheckedChange = { enabled ->
                        ua.vald_zx.game.rat.race.card.worldStyleEnabled.value = enabled
                        coroutineScope.launch {
                            appKStore.update { stored ->
                                (stored ?: AppDataStorageBean("", null)).copy(worldStyle = enabled)
                            }
                        }
                    },
                )
            }

            DesignToggleRow(
                label = stringResource(Res.string.sound),
                checked = soundEnabled.value,
                onCheckedChange = { enabled ->
                    soundEnabled.value = enabled
                    coroutineScope.launch {
                        appKStore.update { stored ->
                            (stored ?: AppDataStorageBean("", null)).copy(sound = enabled)
                        }
                    }
                },
            )

            DesignToggleRow(
                label = stringResource(Res.string.music_background),
                checked = musicEnabled.value,
                onCheckedChange = { enabled ->
                    updateMusicEnabled(enabled)
                    coroutineScope.launch {
                        appKStore.update { stored ->
                            (stored ?: AppDataStorageBean("", null)).copy(music = enabled)
                        }
                    }
                },
            )

            SoundPackSelector()

            DesignToggleRow(
                label = stringResource(Res.string.auto_take_card),
                checked = autoTakeCardEnabled.value,
                onCheckedChange = { enabled ->
                    autoTakeCardEnabled.value = enabled
                    coroutineScope.launch {
                        appKStore.update { stored ->
                            (stored ?: AppDataStorageBean("", null)).copy(autoTakeCard = enabled)
                        }
                    }
                },
            )

            val language = Locale.current.language
            SettingsRow(label = stringResource(Res.string.language)) {
                DesignButton(
                    text = if (language.startsWith("uk", ignoreCase = true)) "Українська" else "English",
                    kind = DesignButtonKind.Tonal,
                    height = 40.dp,
                    onClick = {
                        LocaleUpdater.updateLocale(
                            if (language.startsWith("uk", ignoreCase = true)) "en" else "uk"
                        )
                    },
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = Design.scaffold.outline,
            )
            Text(
                text = stringResource(Res.string.player_token_color),
                style = Design.type.subtitle,
                color = Design.scaffold.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
            val usedColors = allPlayers
                .filter { it.id != state.player.id }
                .map { it.attrs.color }
                .toSet()
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                pointerColors.forEach { color ->
                    RadioButton(
                        selected = selectedColor == color,
                        enabled = selectedColor == color || color !in usedColors,
                        onClick = {
                            selectedColor = color
                            vm.changePlayerColor(color)
                        },
                        colors = RadioButtonDefaults.colors(
                            selectedColor = Color(color),
                            unselectedColor = Color(color),
                            disabledSelectedColor = Color(color).copy(alpha = 0.5f),
                            disabledUnselectedColor = Color(color).copy(alpha = 0.25f),
                        ),
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = Design.scaffold.outline,
            )
            Text(
                text = stringResource(Res.string.bots_section),
                style = Design.type.subtitle,
                color = Design.scaffold.onSurface,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DesignButton(
                    text = stringResource(Res.string.bot_add_conservative),
                    kind = DesignButtonKind.Tonal,
                    height = 40.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { vm.addBot(BotProfile.CONSERVATIVE) },
                )
                DesignButton(
                    text = stringResource(Res.string.bot_add_speculator),
                    kind = DesignButtonKind.Tonal,
                    height = 40.dp,
                    modifier = Modifier.weight(1f),
                    onClick = { vm.addBot(BotProfile.SPECULATOR) },
                )
            }
            allPlayers.filter { it.isBot }.forEach { bot ->
                SettingsRow(label = bot.card.name) {
                    DesignButton(
                        text = stringResource(Res.string.bot_remove),
                        kind = DesignButtonKind.Text,
                        height = 36.dp,
                        onClick = { vm.removeBot(bot.id) },
                    )
                }
            }

            val generation = state.board.generationProgress
            if (state.board.generation.enabled && !generation.isReady && !generation.isRunning) {
                val connection = koinInject<RaceRatConnection>()
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    color = Design.scaffold.outline,
                )
                DesignButton(
                    text = stringResource(Res.string.continue_generation),
                    kind = DesignButtonKind.Tonal,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = {
                        coroutineScope.launch {
                            runCatching { connection.service().continueGeneration() }
                        }
                    },
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = Design.scaffold.outline,
            )
            var rebirthDialog by remember { mutableStateOf(false) }
            var restartDialog by remember { mutableStateOf(false) }
            val bottomSheetNavigator = LocalBottomSheetNavigator.current
            DesignButton(
                text = stringResource(Res.string.rebirth_player),
                kind = DesignButtonKind.Tonal,
                modifier = Modifier.fillMaxWidth(),
                onClick = { rebirthDialog = true },
            )
            DesignButton(
                text = stringResource(Res.string.restart_game),
                kind = DesignButtonKind.Brass,
                modifier = Modifier.fillMaxWidth(),
                onClick = { restartDialog = true },
            )
            if (rebirthDialog) {
                DesignMessageDialog(
                    title = stringResource(Res.string.rebirth_player_confirm_title),
                    message = stringResource(Res.string.rebirth_player_confirm_body),
                    onDismissRequest = { rebirthDialog = false },
                    confirmLabel = stringResource(Res.string.yes),
                    onConfirm = {
                        rebirthDialog = false
                        bottomSheetNavigator.hide()
                        vm.rebirth()
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = { rebirthDialog = false },
                )
            }
            if (restartDialog) {
                DesignMessageDialog(
                    title = stringResource(Res.string.restart_game_confirm_title),
                    message = stringResource(Res.string.restart_game_confirm_body),
                    onDismissRequest = { restartDialog = false },
                    confirmLabel = stringResource(Res.string.yes),
                    onConfirm = {
                        restartDialog = false
                        vm.restartBoard()
                        bottomSheetNavigator.hide()
                    },
                    dismissLabel = stringResource(Res.string.cancel),
                    onDismissAction = { restartDialog = false },
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = Design.scaffold.outline,
            )
            Text(
                text = clientVersion.details,
                style = Design.type.label,
                color = Design.scaffold.onSurfaceMuted,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun SettingsRow(
    label: String,
    content: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = Design.type.body,
            color = Design.scaffold.onSurface,
        )
        content()
    }
}
