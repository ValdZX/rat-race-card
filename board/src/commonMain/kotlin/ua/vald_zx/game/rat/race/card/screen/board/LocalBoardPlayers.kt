package ua.vald_zx.game.rat.race.card.screen.board

import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import ua.vald_zx.game.rat.race.card.shared.Player

/**
 * The board's roster, provided once per board screen from its own view model. Holding the flow
 * rather than the list keeps `collectAsState` at the leaves, so a roster change recomposes only
 * what reads it.
 */
val LocalBoardPlayers = staticCompositionLocalOf<StateFlow<List<Player>>> {
    MutableStateFlow(emptyList())
}
