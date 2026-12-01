package ua.vald_zx.game.rat.race.card.shared

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BotDecisionTest {

    @Test
    fun conservativeKeepsLargerReserveThanSpeculator() {
        val board = board()
        val bot = botPlayer(cash = 6_000, living = 1_000)

        assertFalse(BotProfile.CONSERVATIVE.shouldBuyBusiness(board, bot, price = 4_000, profit = 400))
        assertTrue(BotProfile.CONSERVATIVE.shouldBuyBusiness(board, bot, price = 3_000, profit = 300))
        assertTrue(BotProfile.SPECULATOR.shouldBuyBusiness(board, bot, price = 4_000, profit = 300))
    }

    @Test
    fun conservativeAvoidsRiskyOffersWhileSpeculatorEvaluatesStake() {
        val board = board()
        val offer = BoardCard.Chance.Scam("Startup", price = 1_000, promisedProfit = 3_000, successPercentage = 40, venture = true)
        val bot = botPlayer(cash = 5_000, living = 500)

        assertFalse(BotProfile.CONSERVATIVE.shouldInvestInOffer(board, bot, offer))
        assertTrue(BotProfile.SPECULATOR.shouldInvestInOffer(board, bot, offer))
    }

    @Test
    fun forcedShareSaleIsAlwaysAcceptedWhileVoluntaryWaitsForProfit() {
        val holding = Shares(SharesType.IT, count = 10, buyPrice = 100)

        assertTrue(BotProfile.CONSERVATIVE.shouldSellShares(holding, offerPrice = 50, forcedSale = true))
        assertFalse(BotProfile.CONSERVATIVE.shouldSellShares(holding, offerPrice = 110, forcedSale = false))
        assertTrue(BotProfile.CONSERVATIVE.shouldSellShares(holding, offerPrice = 135, forcedSale = false))
        assertFalse(BotProfile.SPECULATOR.shouldSellShares(holding, offerPrice = 135, forcedSale = false))
        assertTrue(BotProfile.SPECULATOR.shouldSellShares(holding, offerPrice = 155, forcedSale = false))
    }

    @Test
    fun botsEvaluateIncomingP2pTradesByFairPriceAndReserve() {
        val land = Land(name = "Plot", area = 10, price = 2_000)
        val seller = botPlayer(id = "human", cash = 0, landList = listOf(land), profile = null)
        val buyer = botPlayer(id = "bot-1", cash = 8_000, living = 500, profile = BotProfile.CONSERVATIVE)
        val board = board(playerIds = setOf("human", "bot-1"))

        val fairOffer = TradeOffer("t1", seller.id, buyer.id, TradeAsset.LandAsset(land), price = 1_800)
        val overpriced = TradeOffer("t2", seller.id, buyer.id, TradeAsset.LandAsset(land), price = 2_500)

        assertTrue(BotProfile.CONSERVATIVE.shouldAcceptTrade(board, seller, buyer, fairOffer))
        assertFalse(BotProfile.CONSERVATIVE.shouldAcceptTrade(board, seller, buyer, overpriced))
        assertTrue(BotProfile.SPECULATOR.shouldAcceptTrade(board, seller, buyer, fairOffer.copy(price = 2_200)))
    }

    @Test
    fun botProfileSurvivesPlayerSerialization() {
        val bot = botPlayer(profile = BotProfile.SPECULATOR)
        val encoded = Json.encodeToString(Player.serializer(), bot)
        val decoded = Json.decodeFromString(Player.serializer(), encoded)

        assertEquals(BotProfile.SPECULATOR, decoded.botProfile)
        assertTrue(decoded.isBot)
    }

    @Test
    fun botBuysTheDreamItStandsOnWhenItIsItsOwn() {
        val bot = botPlayer(cash = 5_000).copy(selectedDreamId = "dream-a")

        assertTrue(dreamBoard().botShouldBuyDreamHere(bot))
    }

    @Test
    fun botWalksPastSomeoneElsesDreamInsteadOfBuyingIt() {
        val bot = botPlayer(cash = 5_000).copy(selectedDreamId = "dream-b")

        assertFalse(dreamBoard().botShouldBuyDreamHere(bot))
    }

    @Test
    fun botDoesNotRetryADreamThatIsAlreadyTaken() {
        val bot = botPlayer(cash = 5_000).copy(selectedDreamId = "dream-a")
        val board = dreamBoard().copy(purchasedDreamIds = setOf("dream-a"))

        assertFalse(board.botShouldBuyDreamHere(bot))
        assertEquals(null, board.dreamForSaleTo(bot))
    }

    @Test
    fun botComparesItsCashWithTheInflatedPriceTheServerCharges() {
        val bot = botPlayer(cash = 5_000).copy(selectedDreamId = "dream-a")
        val inflated = dreamBoard().copy(economy = EconomyIndex(priceIndexPercent = 200))

        assertTrue(bot.cash >= DREAM_PRICE, "raw price alone would have looked affordable")
        assertFalse(inflated.botShouldBuyDreamHere(bot))
    }

    private fun dreamBoard() = Board(
        id = "board",
        name = "Board",
        loanLimit = 0,
        businessLimit = 3,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        playerIds = setOf("bot-1"),
        activePlayerId = "bot-1",
        dreams = listOf(
            Dream(id = "dream-a", name = "A", description = "", price = DREAM_PRICE),
            Dream(id = "dream-b", name = "B", description = "", price = DREAM_PRICE),
        ),
        tracks = listOf(
            TrackDefinition(
                id = CoreTrackIds.Inner,
                order = 0,
                cells = listOf(
                    PlaceType.Start.toCellInstance("c0"),
                    PlaceType.Desire("dream-a").toCellInstance("c1"),
                    PlaceType.Desire("dream-b").toCellInstance("c2"),
                    PlaceType.Salary.toCellInstance("c3"),
                ),
                visual = TrackVisualHint(4, 4),
            )
        ),
    )

    private fun board(playerIds: Set<String> = setOf("bot-1")) = Board(
        id = "board",
        name = "Board",
        loanLimit = 10_000,
        businessLimit = 3,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        playerIds = playerIds,
    )

    private fun botPlayer(
        id: String = "bot-1",
        cash: Long = 5_000,
        living: Long = 500,
        landList: List<Land> = emptyList(),
        profile: BotProfile? = BotProfile.CONSERVATIVE,
    ) = Player(
        id = id,
        boardId = "board",
        attrs = PlayerAttributes(color = 0),
        card = PlayerCard(name = "Bot", rent = living),
        cash = cash,
        landList = landList,
        botProfile = profile,
    )

    private companion object {
        const val DREAM_PRICE = 4_000L
    }
}
