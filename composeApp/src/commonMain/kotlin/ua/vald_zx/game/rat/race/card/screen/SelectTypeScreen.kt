package ua.vald_zx.game.rat.race.card.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.AppDataStorageBean
import ua.vald_zx.game.rat.race.card.appKStore
import ua.vald_zx.game.rat.race.card.applyAppLanguage
import ua.vald_zx.game.rat.race.card.clientVersion
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.currentAppLanguage
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardAction
import ua.vald_zx.game.rat.race.card.logic.RatRace2CardStore
import ua.vald_zx.game.rat.race.card.raceRate2KStore
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.Deposit
import ua.vald_zx.game.rat.race.card.resource.images.Dice
import ua.vald_zx.game.rat.race.card.resource.images.IcDarkMode
import ua.vald_zx.game.rat.race.card.resource.images.IcLightMode
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.second.PersonCard2Screen
import ua.vald_zx.game.rat.race.card.screen.second.RaceRate2Screen
import ua.vald_zx.game.rat.race.card.theme.LocalThemeIsDark

class SelectTypeScreen : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val raceRate2store = koinInject<RatRace2CardStore>()
        val coroutineScope = rememberCoroutineScope()
        var offlineReady by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            val savedState = runCatching { raceRate2KStore.get() }.getOrNull()
            if (savedState != null) {
                raceRate2store.dispatch(RatRace2CardAction.LoadState(savedState))
            }
            offlineReady = true
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .auroraBackdrop(Design.colors),
            contentAlignment = Alignment.Center
        ) {
            DesignIconDrift(Modifier.matchParentSize())
            Column(
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(24.dp)
                    .widthIn(max = 440.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(bottom = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                var isDark by LocalThemeIsDark.current
                val language = currentAppLanguage
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DesignIconButton(
                            icon = if (isDark) Images.IcLightMode else Images.IcDarkMode,
                            contentDescription = stringResource(Res.string.dark_theme),
                            size = 40.dp,
                            onClick = {
                                isDark = !isDark
                                coroutineScope.launch {
                                    appKStore.update { stored ->
                                        (stored ?: AppDataStorageBean("", null)).copy(theme = isDark)
                                    }
                                }
                            },
                        )
                        DesignPaletteCycleButton(size = 40.dp)
                    }
                    DesignLanguagePicker(
                        selected = language,
                        onSelect = { selected ->
                            if (selected != language) {
                                coroutineScope.launch { applyAppLanguage(selected) }
                            }
                        },
                    )
                }
                AppHeader()
                ModeCard(
                    icon = Images.Deposit,
                    tone = Design.semantic.cash,
                    title = stringResource(Res.string.offline_mode),
                    subtitle = stringResource(Res.string.offline_mode_desc),
                    enabled = offlineReady,
                    loading = !offlineReady
                ) {
                    coroutineScope.launch {
                        val state = raceRate2store.observeState().value
                        runCatching { appKStore.get() }.onSuccess {
                            if (state.playerCard.profession.isNotEmpty()) {
                                navigator.push(RaceRate2Screen())
                            } else {
                                navigator.push(PersonCard2Screen())
                            }
                        }.onFailure {
                            navigator.push(PersonCard2Screen())
                        }
                    }
                }
                ModeCard(
                    icon = Images.Dice,
                    tone = Design.semantic.family,
                    title = stringResource(Res.string.online_mode),
                    subtitle = stringResource(Res.string.online_mode_desc),
                    enabled = true,
                    loading = false
                ) {
                    navigator.push(LoadOnlineScreen())
                }
                if (clientVersion.version != "unknown" && clientVersion.details.isNotBlank()) {
                    Text(
                        text = clientVersion.details,
                        style = Design.type.monoMeta,
                        color = Design.colors.scaffold.onSurfaceMuted,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun AppHeader() {
    val colors = Design.colors
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size(184.dp)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                colors.scaffold.accent.copy(alpha = 0.26f),
                                colors.scaffold.accentAlt.copy(alpha = 0.08f),
                                colors.scaffold.background.copy(alpha = 0f),
                            )
                        ),
                        CircleShape,
                    )
            )
            Box(
                modifier = Modifier
                    .glow(colors.scaffold.accent, CircleShape)
                    .clip(CircleShape)
                    .background(colors.accentBrush)
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceSheen)
                    .padding(16.dp),
            ) {
                Image(
                    painter = painterResource(Res.drawable.logo),
                    contentDescription = null,
                    modifier = Modifier.size(96.dp)
                )
            }
        }
        Text(
            text = stringResource(Res.string.app_name),
            style = Design.type.display,
            color = colors.scaffold.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(Res.string.select_mode_title),
            style = Design.type.body,
            color = colors.scaffold.onSurfaceMuted,
        )
    }
}

@Composable
private fun ModeCard(
    icon: ImageVector,
    tone: SemanticTone,
    title: String,
    subtitle: String,
    enabled: Boolean,
    loading: Boolean,
    onClick: () -> Unit
) {
    val colors = Design.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction, enabled)
            .levelCard(colors, DesignShapes.xl)
            .clip(DesignShapes.xl)
            .background(colors.surfaceSheen)
            .background(
                Brush.horizontalGradient(
                    listOf(tone.edge.copy(alpha = if (colors.isDark) 0.14f else 0.08f), Color.Transparent)
                )
            )
            .hairline(colors, DesignShapes.xl)
            .clickableSingle(enabled = enabled, interactionSource = interaction, onClick = onClick)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .glow(tone.edge, DesignShapes.md, strength = 0.7f)
                .clip(DesignShapes.md)
                .background(Brush.linearGradient(listOf(tone.edge, tone.fill))),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(28.dp)
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Text(
                text = title,
                style = Design.type.subtitle,
                color = colors.scaffold.onSurface,
            )
            Text(
                text = subtitle,
                style = Design.type.body,
                color = colors.scaffold.onSurfaceMuted,
            )
        }
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(tone.edge.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = tone.edge,
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = tone.edge,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}
