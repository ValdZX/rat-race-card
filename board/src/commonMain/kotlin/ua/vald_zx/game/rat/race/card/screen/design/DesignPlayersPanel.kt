package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.bottomSheet.LocalBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.formatAmount
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.logic.PlayerMessage
import ua.vald_zx.game.rat.race.card.playUiTap
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resource.images.Rat
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.board.DebugScreen
import ua.vald_zx.game.rat.race.card.screen.board.LocalBoardPlayers
import ua.vald_zx.game.rat.race.card.screen.board.P2pTradeScreen
import ua.vald_zx.game.rat.race.card.screen.board.SendMessageDialog
import ua.vald_zx.game.rat.race.card.screen.board.SendMoneyScreen
import ua.vald_zx.game.rat.race.card.screen.board.boardLayersOf
import ua.vald_zx.game.rat.race.card.screen.board.railInactiveTrackEnabled
import ua.vald_zx.game.rat.race.card.screen.board.viewedTrackOverride
import ua.vald_zx.game.rat.race.card.shared.CoreTrackIds
import ua.vald_zx.game.rat.race.card.shared.Player
import ua.vald_zx.game.rat.race.card.shared.cashFlow
import ua.vald_zx.game.rat.race.card.shared.hasSellableAssets
import ua.vald_zx.game.rat.race.card.shared.isBot
import ua.vald_zx.game.rat.race.card.shared.status
import ua.vald_zx.game.rat.race.card.shared.total

internal const val playersPanelButtonTag = "players-panel-button"
internal const val playersPanelTag = "players-panel"
internal const val railToggleButtonTag = "rail-toggle-button"

@Composable
fun BoxScope.BoardPlayersOverlay(vm: BoardViewModel) {
    val state by vm.uiState.collectAsState()
    val allPlayers by LocalBoardPlayers.current.collectAsState()
    val messageLog by vm.playerMessageLog.collectAsState()
    val bottomSheetNavigator = LocalBottomSheetNavigator.current
    var expanded by remember { mutableStateOf(false) }
    var messageDialog by remember { mutableStateOf(false) }

    if (messageDialog) {
        SendMessageDialog(
            onDismiss = { messageDialog = false },
            onSend = {
                vm.sendMessage(it)
                messageDialog = false
            },
        )
    }

    if (expanded) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { expanded = false },
                ),
        )
    }

    Row(
        modifier = Modifier
            .align(Alignment.TopEnd)
            .statusBarsPadding()
            .padding(top = 6.dp, end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val tracks = remember(state.board.tracks, state.board.trackDefinitions, state.board.generatedPlaces) {
            boardLayersOf(state.board).order.entries.sortedBy { it.value }.map { it.key }
        }
        val playerTrack = state.player.location.trackId
        if (state.currentPlayerIsActive && debugToolsUnlock.unlocked) {
            DebugToolsButton(
                onClick = {
                    playUiTap()
                    bottomSheetNavigator.show(DebugScreen(vm))
                },
            )
        }
        if (railInactiveTrackEnabled.value && tracks.size > 1) {
            RingSwitcher(
                tracks = tracks,
                viewed = viewedTrackOverride.value ?: playerTrack,
                playerTrack = playerTrack,
                playerColor = Color(state.player.attrs.color),
                onSelect = { track -> viewedTrackOverride.value = track.takeIf { it != playerTrack } },
            )
        }
        RailToggleButton(
            railMode = railInactiveTrackEnabled.value,
            onClick = {
                playUiTap()
                railInactiveTrackEnabled.value = !railInactiveTrackEnabled.value
            },
        )
        PlayersToggleButton(
            count = allPlayers.size,
            expanded = expanded,
            onClick = {
                playUiTap()
                expanded = !expanded
            },
        )
    }

    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn() + slideInVertically { -it / 6 },
        exit = fadeOut() + slideOutVertically { -it / 6 },
        modifier = Modifier
            .align(Alignment.TopEnd)
            .statusBarsPadding()
            .padding(top = 54.dp, end = 12.dp, start = 12.dp, bottom = 16.dp),
    ) {
        DesignPlayersPanel(
            players = allPlayers,
            currentPlayerId = state.player.id,
            activePlayerId = state.board.activePlayerId,
            canTradeAssets = state.player.hasSellableAssets(),
            messageLog = messageLog,
            onClose = { expanded = false },
            onSendMoney = { target ->
                expanded = false
                bottomSheetNavigator.show(
                    SendMoneyScreen(
                        vm = vm,
                        playerId = target.id,
                        playerName = target.card.name,
                    )
                )
            },
            onTrade = { target ->
                expanded = false
                bottomSheetNavigator.show(
                    P2pTradeScreen(
                        vm = vm,
                        buyerId = target.id,
                        buyerName = target.card.name,
                    )
                )
            },
            onSendMessage = {
                expanded = false
                messageDialog = true
            },
        )
    }
}

@Composable
private fun DebugToolsButton(
    onClick: () -> Unit,
) {
    val colors = Design.colors
    Box(
        modifier = Modifier
            .levelSheet(colors, DesignShapes.md)
            .clip(DesignShapes.md)
            .background(colors.scaffold.surface1)
            .border(1.dp, colors.scaffold.brass, DesignShapes.md)
            .clickableSingle(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(Res.string.debug_tools),
            style = Design.type.label,
            color = colors.scaffold.brass,
        )
    }
}

@Composable
internal fun RailToggleButton(
    railMode: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    val description = stringResource(Res.string.toggle_outer_rail)
    val outerColor = if (railMode) colors.scaffold.onAccent else colors.scaffold.onSurfaceMuted
    val innerColor = if (railMode) colors.scaffold.onAccent else colors.scaffold.accent
    Box(
        modifier = modifier
            .testTag(railToggleButtonTag)
            .semantics { contentDescription = description }
            .levelSheet(colors, DesignShapes.md)
            .clip(DesignShapes.md)
            .background(if (railMode) colors.scaffold.accent else colors.scaffold.surface1)
            .border(
                width = 1.dp,
                color = if (railMode) colors.scaffold.accent else colors.scaffold.outlineStrong,
                shape = DesignShapes.md,
            )
            .clickableSingle(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.size(18.dp)) {
            val stroke = 1.6.dp.toPx()
            val radius = CornerRadius(2.5.dp.toPx())
            drawRoundRect(
                color = outerColor,
                topLeft = Offset(stroke / 2, stroke / 2),
                size = Size(size.width - stroke, size.height - stroke),
                cornerRadius = radius,
                style = Stroke(
                    width = stroke,
                    pathEffect = if (railMode) {
                        PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 2.dp.toPx()))
                    } else {
                        null
                    },
                ),
            )
            val inset = 4.5.dp.toPx()
            drawRoundRect(
                color = innerColor,
                topLeft = Offset(inset, inset),
                size = Size(size.width - inset * 2, size.height - inset * 2),
                cornerRadius = CornerRadius(1.5.dp.toPx()),
                style = Stroke(width = stroke),
            )
        }
    }
}

@Composable
internal fun PlayersToggleButton(
    count: Int,
    expanded: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val colors = Design.colors
    Row(
        modifier = modifier
            .testTag(playersPanelButtonTag)
            .levelSheet(colors, DesignShapes.md)
            .clip(DesignShapes.md)
            .background(if (expanded) colors.scaffold.accent else colors.scaffold.surface1)
            .border(
                width = 1.dp,
                color = if (expanded) colors.scaffold.accent else colors.scaffold.outlineStrong,
                shape = DesignShapes.md,
            )
            .clickableSingle(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Icon(
            imageVector = Images.Rat,
            contentDescription = stringResource(Res.string.players_panel_title),
            tint = if (expanded) colors.scaffold.onAccent else colors.scaffold.accent,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = count.toString(),
            style = Design.type.label,
            color = if (expanded) colors.scaffold.onAccent else colors.scaffold.onSurface,
        )
    }
}

@Composable
internal fun DesignPlayersPanel(
    players: List<Player>,
    currentPlayerId: String,
    activePlayerId: String,
    canTradeAssets: Boolean,
    messageLog: Map<String, List<PlayerMessage>>,
    onClose: () -> Unit,
    onSendMoney: (Player) -> Unit,
    onTrade: (Player) -> Unit,
    onSendMessage: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = Design.colors
    Column(
        modifier = modifier
            .widthIn(min = 280.dp, max = 360.dp)
            .heightIn(max = 520.dp)
            .testTag(playersPanelTag)
            .levelSheet(colors, DesignShapes.lg)
            .clip(DesignShapes.lg)
            .background(colors.scaffold.surface1)
            .border(1.dp, colors.scaffold.outlineStrong, DesignShapes.lg)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.players_panel_title),
                    style = Design.type.subtitle,
                    color = colors.scaffold.onSurface,
                )
                Box(
                    modifier = Modifier
                        .clip(DesignShapes.full)
                        .background(colors.scaffold.surface3)
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                ) {
                    Text(
                        text = players.size.toString(),
                        style = Design.type.micro,
                        color = colors.scaffold.onSurfaceMuted,
                    )
                }
            }
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(DesignShapes.sm)
                    .background(colors.surfaceSheen)
                    .hairline(colors, DesignShapes.sm)
                    .clickableSingle(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(Res.string.close),
                    tint = colors.scaffold.onSurfaceMuted,
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            players.forEach { target ->
                val isCurrent = target.id == currentPlayerId
                val isActive = target.id == activePlayerId
                PlayerPanelRow(
                    player = target,
                    isCurrentPlayer = isCurrent,
                    isActivePlayer = isActive,
                    lastMessage = messageLog[target.id]?.lastOrNull(),
                    onSendMoney = if (isCurrent) null else ({ onSendMoney(target) }),
                    onTrade = if (isCurrent || !canTradeAssets) null else ({ onTrade(target) }),
                    onSendMessage = onSendMessage,
                )
            }
        }
    }
}

@Composable
private fun PlayerPanelRow(
    player: Player,
    isCurrentPlayer: Boolean,
    isActivePlayer: Boolean,
    lastMessage: PlayerMessage?,
    onSendMoney: (() -> Unit)?,
    onTrade: (() -> Unit)?,
    onSendMessage: () -> Unit,
) {
    val colors = Design.colors
    val isOuter = player.location.trackId == CoreTrackIds.Outer
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(DesignShapes.md)
            .background(colors.scaffold.surface2)
            .border(
                width = if (isActivePlayer) 1.5.dp else 1.dp,
                color = if (isActivePlayer) colors.scaffold.accent else colors.scaffold.outline,
                shape = DesignShapes.md,
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(DesignShapes.full)
                        .background(Color(player.attrs.color))
                        .border(1.5.dp, colors.scaffold.onSurface, DesignShapes.full),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = if (isCurrentPlayer) {
                                "${player.card.name} (${stringResource(Res.string.you)})"
                            } else {
                                player.card.name
                            },
                            style = Design.type.label,
                            color = colors.scaffold.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (player.isBot) {
                            Box(
                                modifier = Modifier
                                    .clip(DesignShapes.sm)
                                    .background(colors.scaffold.surface3)
                                    .padding(horizontal = 5.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = stringResource(Res.string.player_bot_badge),
                                    style = Design.type.micro,
                                    color = colors.scaffold.onSurfaceMuted,
                                )
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = player.statusLabel(),
                            style = Design.type.micro,
                            color = player.status().tierColor(),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "·",
                            style = Design.type.micro,
                            color = colors.scaffold.onSurfaceMuted,
                        )
                        Text(
                            text = stringResource(
                                if (isOuter) Res.string.player_track_outer else Res.string.player_track_inner
                            ),
                            style = Design.type.micro,
                            color = if (isOuter) colors.scaffold.brass else colors.scaffold.onSurfaceMuted,
                            maxLines = 1,
                        )
                    }
                }
            }
            if (isActivePlayer) {
                Box(
                    modifier = Modifier
                        .clip(DesignShapes.sm)
                        .background(colors.scaffold.accent.copy(alpha = 0.16f))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = stringResource(Res.string.player_turn_now),
                        style = Design.type.micro,
                        color = colors.scaffold.accent,
                        maxLines = 1,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PanelStat(
                label = stringResource(Res.string.total_assets),
                amount = player.total(),
                color = colors.scaffold.brass,
                modifier = Modifier.weight(1f),
            )
            PanelStat(
                label = stringResource(Res.string.cash_flow),
                amount = player.cashFlow(),
                color = if (player.cashFlow() >= 0) {
                    Design.semantic.positive.edge
                } else {
                    Design.semantic.negative.edge
                },
                modifier = Modifier.weight(1f),
            )
            PanelStat(
                label = stringResource(Res.string.cash),
                amount = player.cash,
                color = colors.scaffold.onSurface,
                modifier = Modifier.weight(1f),
            )
        }

        if (lastMessage != null) {
            Text(
                text = lastMessage.text,
                style = Design.type.micro,
                color = colors.scaffold.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(DesignShapes.sm)
                    .background(colors.scaffold.surface3)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (onSendMoney != null) {
                DesignButton(
                    text = stringResource(Res.string.send),
                    kind = DesignButtonKind.Filled,
                    height = 34.dp,
                    padding = 8.dp,
                    fontSize = Design.type.micro.fontSize,
                    modifier = Modifier.weight(1f),
                    onClick = onSendMoney,
                )
            }
            if (onTrade != null) {
                DesignButton(
                    text = stringResource(Res.string.p2p_trade),
                    kind = DesignButtonKind.Tonal,
                    height = 34.dp,
                    padding = 8.dp,
                    fontSize = Design.type.micro.fontSize,
                    modifier = Modifier.weight(1f),
                    onClick = onTrade,
                )
            }
            DesignButton(
                text = stringResource(Res.string.send_message),
                kind = DesignButtonKind.Tonal,
                height = 34.dp,
                padding = 8.dp,
                fontSize = Design.type.micro.fontSize,
                modifier = Modifier.weight(1f),
                onClick = onSendMessage,
            )
        }
    }
}

@Composable
private fun PanelStat(
    label: String,
    amount: Long,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Text(
            text = label,
            style = Design.type.micro,
            color = Design.scaffold.onSurfaceMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = amount.formatAmount(),
            style = Design.type.label,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
