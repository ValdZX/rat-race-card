package ua.vald_zx.game.rat.race.server

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.yield
import kotlinx.datetime.LocalDateTime
import org.junit.Assume.assumeTrue
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.Event
import ua.vald_zx.game.rat.race.card.shared.Player
import ua.vald_zx.game.rat.race.card.shared.PlayerAttributes
import ua.vald_zx.game.rat.race.server.data.Storage
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class ForceDeleteBoardTest {

    @BeforeTest
    fun keepWritesAwayFromARealDatabase() {
        assumeTrue(
            "a real MONGODB_URI in the environment would receive this test's writes",
            System.getenv("MONGODB_URI") == null,
        )
        System.setProperty("MONGODB_URI", UNREACHABLE_DATABASE)
    }

    @Test
    fun forceDeleteRemovesActiveBoardAndLogsOutConnectedPlayers() = runBlocking {
        val boardId = "force-delete-board-test"
        val playerId = "force-delete-player-test"
        val player = Player(
            id = playerId,
            boardId = boardId,
            attrs = PlayerAttributes(color = 0),
            cash = 2_000,
            isInactive = false,
        )
        val board = Board(
            id = boardId,
            name = "Active board",
            loanLimit = 10_000,
            businessLimit = 3,
            createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
            cards = emptyMap(),
            playerIds = setOf(playerId),
            activePlayerId = playerId,
        )
        Storage.updateBoard(board.copy(playerIds = emptySet()))
        Storage.updatePlayer(player)
        Storage.updateBoard(board)

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val playerSession = RaceRatServiceImpl(
                uuidStateProvider = MutableStateFlow(playerId),
                scope = scope,
                fixedPlayerId = playerId,
                initialBoardId = boardId,
            )
            val adminSession = RaceRatServiceImpl(
                uuidStateProvider = MutableStateFlow("admin-client"),
                scope = scope,
            )

            assertFailsWith<IllegalStateException> {
                adminSession.deleteBoard(boardId)
            }

            val deletedEvent = async {
                playerSession.eventsObserve().filterIsInstance<Event.BoardDeleted>().first()
            }
            yield()

            withTimeout(5.seconds) {
                adminSession.forceDeleteBoard(boardId)
            }

            assertEquals(Event.BoardDeleted, withTimeout(5.seconds) { deletedEvent.await() })
            assertTrue(Storage.observeBoards().first().none { it.id == boardId })
        } finally {
            scope.cancel()
        }
    }

    private companion object {
        const val UNREACHABLE_DATABASE = "mongodb://127.0.0.1:1/test?serverSelectionTimeoutMS=100"
    }
}
