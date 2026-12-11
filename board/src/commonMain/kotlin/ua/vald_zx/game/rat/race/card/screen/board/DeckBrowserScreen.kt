package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import ua.vald_zx.game.rat.race.card.components.DesignBottomSheetNavigator
import org.jetbrains.compose.resources.stringResource
import ua.vald_zx.game.rat.race.card.design.auroraBackdrop
import ua.vald_zx.game.rat.race.card.components.NavigationBackButton
import ua.vald_zx.game.rat.race.card.design.Design
import ua.vald_zx.game.rat.race.card.logic.BoardViewModel
import ua.vald_zx.game.rat.race.card.resources.Res
import ua.vald_zx.game.rat.race.card.resources.debug_decks
import ua.vald_zx.game.rat.race.card.resources.debug_empty_deck
import ua.vald_zx.game.rat.race.card.screen.board.cards.decks
import ua.vald_zx.game.rat.race.card.screen.board.deck.front.BoardCardFront
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.CardLink

class DeckBrowserScreen(private val vm: BoardViewModel) : Screen {

    @OptIn(ExperimentalMaterialApi::class)
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.current
        val state by vm.uiState.collectAsState()
        var selectedType by remember { mutableStateOf(BoardCardType.Chance) }
        val cardIds = state.board.deckCardIds(selectedType)

        DesignBottomSheetNavigator {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .auroraBackdrop(Design.colors)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                NavigationBackButton(onClick = { navigator?.pop() })
                Text(
                    text = stringResource(Res.string.debug_decks),
                    style = Design.type.title,
                    color = Design.scaffold.onSurface,
                )
            }
            FlowRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Design.scaffold.surface1)
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                BoardCardType.entries.forEach { type ->
                    FilterChip(
                        selected = type == selectedType,
                        onClick = { selectedType = type },
                        colors = debugChipColors(),
                        label = {
                            Text(
                                text = "${type.localizedName()} · ${state.board.deckCardIds(type).size}",
                                style = Design.type.label,
                            )
                        },
                    )
                }
            }
            if (cardIds.isEmpty()) {
                Text(
                    text = stringResource(Res.string.debug_empty_deck),
                    style = Design.type.body,
                    color = Design.scaffold.onSurfaceMuted,
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                )
                return@Column
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                items(cardIds, key = { "${selectedType.name}-$it" }) { id ->
                    DeckCard(selectedType, id, vm)
                }
            }
        }
        }
    }
}

@Composable
private fun DeckCard(type: BoardCardType, id: Int, vm: BoardViewModel) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "#$id",
            style = Design.type.monoMeta,
            color = Design.scaffold.onSurfaceMuted,
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            BoardCardFront(CardLink(type, id), DpSize(maxWidth, 260.dp), vm)
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .pointerInput(type, id) { detectTapGestures { } },
            )
        }
    }
}

private fun Board.deckCardIds(type: BoardCardType): List<Int> =
    (generatedCards[type]?.keys ?: decks[type]?.keys).orEmpty().sorted()
