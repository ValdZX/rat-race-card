package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.format
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.components.clickableSingle
import ua.vald_zx.game.rat.race.card.components.optionalModifier
import ua.vald_zx.game.rat.race.card.components.NavigationBackButton
import ua.vald_zx.game.rat.race.card.dateFullDotsFormat
import ua.vald_zx.game.rat.race.card.design.*
import ua.vald_zx.game.rat.race.card.resource.Images
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.shared.BoardId
import ua.vald_zx.game.rat.race.card.shared.expectedMinutes

@Composable
fun DesignBoardList(
    boards: List<BoardId>,
    isLoading: Boolean,
    onBack: () -> Unit,
    onCreate: () -> Unit,
    onOpen: (BoardId) -> Unit,
    onDelete: (BoardId) -> Unit = {},
    onClone: (BoardId) -> Unit = {},
    onRules: () -> Unit = {},
    deleteSecret: SecretUnlock? = null,
) {
    val colors = Design.colors
    val forceDeleteUnlocked = deleteSecret?.unlocked == true
    Box(
        modifier = Modifier
            .fillMaxSize()
            .auroraBackdrop(colors)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .widthIn(max = BOARD_LIST_MAX_WIDTH)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                NavigationBackButton(onClick = onBack)
                Text(
                    text = stringResource(Res.string.online_game),
                    style = Design.type.title,
                    color = if (forceDeleteUnlocked) colors.semantic.negative.edge else colors.scaffold.onSurface,
                    modifier = Modifier
                        .padding(start = 12.dp)
                        .weight(1f)
                        .optionalModifier(deleteSecret != null) {
                            pointerInput(deleteSecret) {
                                detectTapGestures(
                                    onTap = { deleteSecret?.tap() },
                                    onLongPress = {
                                        val secret = deleteSecret ?: return@detectTapGestures
                                        if (secret.unlocked) secret.lock() else secret.longPress()
                                    },
                                )
                            }
                        },
                )
                DesignButton(
                    text = stringResource(Res.string.rules),
                    kind = DesignButtonKind.Text,
                    height = 40.dp,
                    padding = 12.dp,
                    onClick = onRules,
                )
            }

            DesignButton(
                text = stringResource(Res.string.new_table),
                enabled = !isLoading,
                modifier = Modifier.widthIn(max = READABLE_WIDTH).fillMaxWidth(),
                height = 52.dp,
                onClick = onCreate,
            )

            if (boards.isEmpty() && !isLoading) {
                Text(
                    text = stringResource(Res.string.no_tables_yet),
                    style = Design.type.body,
                    color = colors.scaffold.onSurfaceMuted,
                    modifier = Modifier.padding(top = 8.dp),
                )
            }

            LazyVerticalGrid(
                columns = GridCells.Adaptive(BOARD_CARD_MIN_WIDTH),
                modifier = Modifier.fillMaxWidth().weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(boards) { board ->
                    BoardRow(
                        board = board,
                        forceDelete = forceDeleteUnlocked,
                        onOpen = { onOpen(board) },
                        onDelete = { onDelete(board) },
                        onClone = { onClone(board) },
                    )
                }
            }
        }
        if (isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.Center),
                color = colors.scaffold.accent,
            )
        }
    }
}

@Composable
private fun BoardRow(
    board: BoardId,
    forceDelete: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
    onClone: () -> Unit,
) {
    val colors = Design.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .levelCard(colors, DesignShapes.lg)
            .clip(DesignShapes.lg)
            .background(colors.surfaceSheen)
            .hairline(colors, DesignShapes.lg)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(4.dp)
                .height(36.dp)
                .clip(DesignShapes.xs)
                .background(Design.semantic.business.edge)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .clickableSingle(onClick = onOpen)
                .padding(start = 12.dp),
        ) {
            Text(
                text = board.name,
                style = Design.type.subtitle,
                color = colors.scaffold.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = board.createDateTime.format(dateFullDotsFormat),
                style = Design.type.monoMeta,
                color = colors.scaffold.onSurfaceMuted,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = stringResource(Res.string.active_players_count, board.activePlayerCount),
                    style = Design.type.micro,
                    color = if (board.activePlayerCount > 0) {
                        Design.semantic.positive.edge
                    } else {
                        colors.scaffold.onSurfaceMuted
                    },
                )
                Text(
                    text = stringResource(Res.string.inactive_players_count, board.inactivePlayerCount),
                    style = Design.type.micro,
                    color = colors.scaffold.onSurfaceMuted,
                )
            }
            Text(
                text = board.paceLine(),
                style = Design.type.micro,
                color = colors.scaffold.onSurfaceMuted,
            )
        }
        val showDelete = board.canDelete || forceDelete
        if (board.canClone || showDelete) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (board.canClone) {
                    DesignButton(
                        text = stringResource(Res.string.clone_table),
                        kind = DesignButtonKind.Text,
                        height = 36.dp,
                        padding = 10.dp,
                        onClick = onClone,
                    )
                }
                if (showDelete) {
                    DesignButton(
                        text = stringResource(Res.string.delete_table),
                        kind = DesignButtonKind.Text,
                        height = 36.dp,
                        padding = 10.dp,
                        onClick = onDelete,
                    )
                }
            }
        }
    }
}

/** Difficulty is always known; the measured length only after the world has been generated. */
@Composable
private fun BoardId.paceLine(): String {
    val players = activePlayerCount.coerceAtLeast(PREDICTED_PLAYERS)
    val length = if (paceEstimate.isKnown) {
        paceEstimate.minutesFor(players).asTableTime()
    } else {
        difficulty.expectedMinutes(players).asTableTime()
    }
    return "${difficulty.title()} · ${stringResource(Res.string.pace_for_players, length, players)}"
}

private const val PREDICTED_PLAYERS = 3

private val BOARD_LIST_MAX_WIDTH = 1040.dp
private val BOARD_CARD_MIN_WIDTH = 340.dp
