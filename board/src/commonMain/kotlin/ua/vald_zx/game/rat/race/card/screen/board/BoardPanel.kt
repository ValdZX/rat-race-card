package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraintsScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.screen.design.CellFocus
import ua.vald_zx.game.rat.race.card.screen.design.DesignBoardRoutes
import ua.vald_zx.game.rat.race.card.screen.design.TokenBubbleState
import ua.vald_zx.game.rat.race.card.shared.TrackId
import ua.vald_zx.game.rat.race.card.shared.activeDeckTypes

val railInactiveTrackEnabled = mutableStateOf(true)
val viewedTrackOverride = mutableStateOf<TrackId?>(null)

@Composable
fun BoxWithConstraintsScope.rememberBoardLayout(vm: BoardViewModel, isVertical: Boolean): BoardLayout? {
    val maxWidth = maxWidth
    val maxHeight = maxHeight
    val state = vm.uiState.collectAsState().value
    val board = state.board
    val playerTrackId = state.player.location.trackId
    val rollingMyTurn = board.diceRolling && state.currentPlayerIsActive
    LaunchedEffect(playerTrackId, rollingMyTurn) { viewedTrackOverride.value = null }
    val liveTrackId = if (railInactiveTrackEnabled.value) viewedTrackOverride.value ?: playerTrackId else null
    val layers = remember(board.tracks, board.trackDefinitions, board.generatedPlaces) { boardLayersOf(board) }
    val deckTypes = remember(board.contentPackVersions) { board.activeDeckTypes() }
    val target = remember(isVertical, maxWidth, maxHeight, layers, deckTypes, liveTrackId) {
        val contentSize = DpSize(maxWidth, maxHeight).boardContentSize()
        calculateBoardLayout(
            boardSize = contentSize,
            isVertical = isVertical,
            layers = layers,
            deckTypes = deckTypes,
            liveTrackId = liveTrackId,
        )
    } ?: return null
    return animateRingSwitch(target, switchKey = railInactiveTrackEnabled.value to liveTrackId)
}

private class RingTransition(var key: Any, var from: BoardLayout, var shown: BoardLayout)

@Composable
private fun animateRingSwitch(target: BoardLayout, switchKey: Any): BoardLayout {
    val transition = remember { RingTransition(switchKey, target, target) }
    val progress = remember(switchKey) { Animatable(if (transition.key == switchKey) 1f else 0f) }
    if (transition.key != switchKey) {
        transition.from = transition.shown
        transition.key = switchKey
    }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(RING_SWITCH_MILLIS, easing = FastOutSlowInEasing))
    }
    return lerpBoardLayout(transition.from, target, progress.value).also { transition.shown = it }
}

private const val RING_SWITCH_MILLIS = 650

internal fun DpSize.boardContentSize(): DpSize {
    if (width <= 0.dp || height <= 0.dp) return DpSize.Zero
    val padding = boardContentPadding(this)
    val availableWidth = (width - padding * 2).coerceAtLeast(0.dp)
    val availableHeight = (height - padding * 2).coerceAtLeast(0.dp)
    val scale = minOf(availableWidth / width, availableHeight / height).coerceIn(0f, 1f)
    return DpSize(width * scale, height * scale)
}

internal fun isCompactBoard(size: DpSize): Boolean = minOf(size.width, size.height) < COMPACT_BOARD_EDGE

internal fun boardFramePadding(size: DpSize): Dp = if (isCompactBoard(size)) 8.dp else 32.dp

private fun boardContentPadding(size: DpSize): Dp = if (isCompactBoard(size)) 4.dp else 12.dp

private val COMPACT_BOARD_EDGE = 480.dp

@Composable
fun BoxWithConstraintsScope.BoardPanel(
    vm: BoardViewModel,
    layout: BoardLayout,
    focus: CellFocus,
    bubble: TokenBubbleState,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        DesignBoardRoutes(layout = layout, vm = vm, focus = focus, bubble = bubble)
    }
}
