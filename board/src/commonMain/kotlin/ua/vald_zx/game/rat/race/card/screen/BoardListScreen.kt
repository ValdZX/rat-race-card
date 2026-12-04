package ua.vald_zx.game.rat.race.card.screen

import androidx.compose.runtime.*
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeout
import kotlin.time.Duration.Companion.seconds
import io.github.aakira.napier.Napier
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject
import ua.vald_zx.game.rat.race.card.AppRoute
import ua.vald_zx.game.rat.race.card.RoutedScreen
import ua.vald_zx.game.rat.race.card.appKStore
import ua.vald_zx.game.rat.race.card.clientVersion
import ua.vald_zx.game.rat.race.card.design.DesignMessageDialog
import ua.vald_zx.game.rat.race.card.di.RaceRatConnection
import ua.vald_zx.game.rat.race.card.screen.design.DesignBoardList
import ua.vald_zx.game.rat.race.card.screen.design.DesignNewBoardDialog
import ua.vald_zx.game.rat.race.card.resources.*
import ua.vald_zx.game.rat.race.card.screen.board.BoardScreen
import ua.vald_zx.game.rat.race.card.screen.board.InitPlayerScreen
import ua.vald_zx.game.rat.race.card.screen.board.cards.decks
import ua.vald_zx.game.rat.race.card.shared.BoardId
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.InflationSettings
import ua.vald_zx.game.rat.race.card.shared.OuterCircleConditions
import ua.vald_zx.game.rat.race.card.shared.VictoryConditions
import ua.vald_zx.game.rat.race.card.screen.rules.RulesScreen

class BoardListScreen : Screen, RoutedScreen {

    override val appRoute: AppRoute get() = AppRoute.Online

    @Composable
    override fun Content() {
        val connection = koinInject<RaceRatConnection>()
        val navigator = LocalNavigator.currentOrThrow
        var boardList by remember { mutableStateOf(emptyList<BoardId>()) }
        var isProgressVisible by remember { mutableStateOf(true) }
        var newBoardDialog by remember { mutableStateOf(false) }
        var boardToDelete by remember { mutableStateOf<BoardId?>(null) }
        val coroutineScope = rememberCoroutineScope()
        LaunchedEffect(Unit) {
            try {
                val service = connection.service()
                boardList = withTimeout(20.seconds) { service.getBoards() }
                isProgressVisible = false
                service.observeBoards().collect {
                    boardList = it
                }
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Throwable) {
                Napier.e("Loading boards failed", error)
                navigator.replace(LoadOnlineScreen())
            }
        }
        val openBoard: (BoardId) -> Unit = { board ->
            coroutineScope.launch {
                isProgressVisible = true
                try {
                    val helloUuid = appKStore.get()?.clientUuid.orEmpty()
                    val instance = withTimeout(20.seconds) {
                        connection.service().hello(helloUuid, board.id, clientVersion.label)
                    }
                    val instBoard = instance.board
                    val player = instance.player
                    if (player == null) {
                        navigator.push(InitPlayerScreen(instBoard))
                    } else {
                        navigator.push(BoardScreen(instBoard, player))
                    }
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Throwable) {
                    Napier.e("Opening board failed", error)
                    navigator.replace(LoadOnlineScreen())
                } finally {
                    isProgressVisible = false
                }
            }
        }
        val createBoard: (String, Long, Long, Boolean, OuterCircleConditions, VictoryConditions, BoardGeneration, InflationSettings, GameDifficulty) -> Unit =
            { name, loanLimit, businessLimit, transportBonus, outerCircle, victory, generation, inflation, difficulty ->
                coroutineScope.launch {
                    isProgressVisible = true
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
                        navigator.push(InitPlayerScreen(board))
                    } catch (cancellation: CancellationException) {
                        throw cancellation
                    } catch (error: Throwable) {
                        Napier.e("Creating board failed", error)
                        navigator.replace(LoadOnlineScreen())
                    } finally {
                        isProgressVisible = false
                    }
                }
            }
        val cloneBoard: (BoardId) -> Unit = { board ->
            coroutineScope.launch {
                isProgressVisible = true
                try {
                    val cloned = withTimeout(20.seconds) {
                        connection.service().cloneBoard(board.id, "${board.name} #2")
                    }
                    navigator.push(InitPlayerScreen(cloned))
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Throwable) {
                    Napier.e("Cloning board failed", error)
                    navigator.replace(LoadOnlineScreen())
                } finally {
                    isProgressVisible = false
                }
            }
        }
        DesignBoardList(
            boards = boardList,
            isLoading = isProgressVisible,
            onBack = { navigator.pop() },
            onCreate = { newBoardDialog = true },
            onOpen = openBoard,
            onDelete = { boardToDelete = it },
            onClone = cloneBoard,
            onRules = { navigator.push(RulesScreen()) },
        )
        boardToDelete?.let { board ->
            val dismissDelete = { boardToDelete = null }
            val confirmDelete: () -> Unit = {
                boardToDelete = null
                coroutineScope.launch {
                    isProgressVisible = true
                    runCatching { connection.service().deleteBoard(board.id) }
                        .onFailure { error -> Napier.e("Deleting board failed", error) }
                    isProgressVisible = false
                }
            }
            DesignMessageDialog(
                title = stringResource(Res.string.delete_table),
                message = stringResource(Res.string.delete_table_confirmation, board.name),
                confirmLabel = stringResource(Res.string.delete),
                onConfirm = confirmDelete,
                dismissLabel = stringResource(Res.string.cancel),
                onDismissAction = dismissDelete,
                onDismissRequest = dismissDelete,
            )
        }
        if (newBoardDialog) {
            DesignNewBoardDialog(onDismiss = { newBoardDialog = false }, onCreate = createBoard)
        }
    }
}
