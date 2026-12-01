package ua.vald_zx.game.rat.race.server

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.datetime.LocalDateTime
import org.junit.Assume.assumeTrue
import ua.vald_zx.game.rat.race.card.shared.*
import ua.vald_zx.game.rat.race.server.data.Storage
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Duration.Companion.seconds

class TradeVictoryLockTest {

    @BeforeTest
    fun keepWritesAwayFromARealDatabase() {
        assumeTrue(
            "a real MONGODB_URI in the environment would receive this test's writes",
            System.getenv("MONGODB_URI") == null,
        )
        System.setProperty("MONGODB_URI", UNREACHABLE_DATABASE)
    }

    @Test
    fun sellerWhoReachesTheGoalThroughATradeWinsInsteadOfFreezingTheBoard() = runBlocking {
        val land = Land(name = "Field", area = 10, price = 4_000)
        val offer = TradeOffer(
            id = "offer",
            sellerId = SELLER,
            buyerId = BUYER,
            asset = TradeAsset.LandAsset(land),
            price = 5_000,
        )
        val board = Board(
                id = BOARD,
                name = "Trade lock",
                loanLimit = 10_000,
                businessLimit = 3,
                createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
                cards = emptyMap(),
                playerIds = setOf(SELLER, BUYER),
                tradeOffers = listOf(offer),
                objectives = listOf(
                    ObjectiveDefinition(
                        id = "rich",
                        trackId = CoreTrackIds.Inner,
                        conditions = listOf(ProgressCondition.MinimumBalance(5_000)),
                    )
                ),
            )
        Storage.updateBoard(board.copy(playerIds = emptySet()))
        Storage.updatePlayer(player(SELLER, cash = 1_000, landList = listOf(land)))
        Storage.updatePlayer(player(BUYER, cash = 10_000))
        Storage.updateBoard(board)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val buyerSession = RaceRatServiceImpl(
                uuidStateProvider = MutableStateFlow(BUYER),
                scope = scope,
                fixedPlayerId = BUYER,
                initialBoardId = BOARD,
            )

            withTimeout(5.seconds) { buyerSession.acceptTrade(offer.id) }

            val board = Storage.getBoard(BOARD)
            assertEquals(SELLER, board.winnerId)
            assertEquals(emptyList(), board.tradeOffers)
            assertEquals(6_000, Storage.getPlayer(SELLER).cash)
            assertEquals(5_000, Storage.getPlayer(BUYER).cash)
        } finally {
            scope.cancel()
        }
    }

    private fun player(id: String, cash: Long, landList: List<Land> = emptyList()) = Player(
        id = id,
        boardId = BOARD,
        attrs = PlayerAttributes(color = 0),
        cash = cash,
        landList = landList,
    )

    private companion object {
        const val BOARD = "trade-lock-board"
        const val SELLER = "trade-lock-seller"
        const val BUYER = "trade-lock-buyer"
        const val UNREACHABLE_DATABASE = "mongodb://127.0.0.1:9/?serverSelectionTimeoutMS=100&connectTimeoutMS=100"
    }
}
