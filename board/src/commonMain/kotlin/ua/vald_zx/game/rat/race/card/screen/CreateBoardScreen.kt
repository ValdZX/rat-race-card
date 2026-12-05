package ua.vald_zx.game.rat.race.card.screen

import androidx.compose.runtime.*
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import io.github.aakira.napier.Napier
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.di.RaceRatConnection
import ua.vald_zx.game.rat.race.card.screen.board.InitPlayerScreen
import ua.vald_zx.game.rat.race.card.screen.board.cards.decks
import ua.vald_zx.game.rat.race.card.screen.design.DesignCreateBoard
import kotlin.time.Duration.Companion.seconds

class CreateBoardScreen : Screen {
    @Composable
    override fun Content() {
        val connection = koinInject<RaceRatConnection>()
        val navigator = LocalNavigator.currentOrThrow
        val coroutineScope = rememberCoroutineScope()
        var isCreating by remember { mutableStateOf(false) }

        DesignCreateBoard(
            isLoading = isCreating,
            onBack = { navigator.pop() },
            onCreate = { name, loanLimit, businessLimit, transportBonus, outerCircle, victory, generation, inflation, difficulty ->
                coroutineScope.launch {
                    isCreating = true
                    try {
                        val board = withTimeout(20.seconds) {
                            connection.service().createBoard(
                                name = name,
                                loanLimit = loanLimit,
                                businessLimit = businessLimit,
                                decks = decks.map { (type, map) -> type to map.size }.toMap(),
                                outerCircleConditions = outerCircle,
                                victoryConditions = victory,
                                transportMovementBonusEnabled = transportBonus,
                                generation = generation,
                                inflation = inflation,
                                difficulty = difficulty,
                            )
                        }
                        navigator.replace(InitPlayerScreen(board))
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Throwable) {
                        Napier.e("Creating board failed", error)
                        navigator.replace(LoadOnlineScreen())
                    } finally {
                        isCreating = false
                    }
                }
            },
        )
    }
}
