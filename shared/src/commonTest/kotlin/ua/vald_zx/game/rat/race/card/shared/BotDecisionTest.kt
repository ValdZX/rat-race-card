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
    fun botsAdvertiseProfitableAuctionsForDeclinedAssets() {
        val board = board()
        val bizCard = BoardCard.SmallBusiness("Cafe", "", price = 5_000, profit = 500)
        val expenseCard = BoardCard.Expenses("Fine", "500", 500, PayerType.ALL)

        val conservativeAuction = BotProfile.CONSERVATIVE.auctionToAdvertise(board, bizCard) as Auction.BusinessAuction
        val speculatorAuction = BotProfile.SPECULATOR.auctionToAdvertise(board, bizCard) as Auction.BusinessAuction

        assertEquals(5_500, conservativeAuction.firstBid)
        assertEquals(5_750, speculatorAuction.firstBid)
        assertEquals(null, BotProfile.CONSERVATIVE.auctionToAdvertise(board, expenseCard))
    }

    @Test
    fun botsBidCompetitivelyOnAuctionsWithoutOutbiddingThemselves() {
        val cafe = Business(BusinessType.SMALL, "Cafe", price = 5_000, profit = 500)
        val auction = Auction.BusinessAuction(cafe, firstBid = 5_200)
        val board = board(playerIds = setOf("human", "bot-1")).copy(activePlayerId = "human", auction = auction)
        val bot = botPlayer(id = "bot-1", cash = 10_000, living = 500, profile = BotProfile.CONSERVATIVE)

        val opening = BotProfile.CONSERVATIVE.decideAuctionBid(board, bot, auction, emptyList())
        assertEquals(BotAuctionBid(5_200, 1), opening)

        val alreadyWinning = BotProfile.CONSERVATIVE.decideAuctionBid(
            board,
            bot,
            auction,
            listOf(Bid("bot-1", 5_200, 1)),
        )
        assertEquals(null, alreadyWinning)

        val rivalBid = listOf(Bid("other", 5_400, 1))
        val conservativeRaise = BotProfile.CONSERVATIVE.decideAuctionBid(board, bot, auction, rivalBid)
        assertEquals(BotAuctionBid(5_670, 1), conservativeRaise)

        val tooHigh = listOf(Bid("other", 6_000, 1))
        assertEquals(null, BotProfile.CONSERVATIVE.decideAuctionBid(board, bot, auction, tooHigh))
        val speculatorRaise = BotProfile.SPECULATOR.decideAuctionBid(board, bot, auction, tooHigh)
        assertEquals(BotAuctionBid(6_300, 1), speculatorRaise)
    }

    @Test
    fun botsProactivelyProposeP2pTradesAndNeverOfferTheirJob() {
        val job = Business(BusinessType.WORK, "Engineer", price = 0, profit = 1_500)
        val land = Land(name = "Plot", area = 10, price = 2_000)
        val board = board(playerIds = setOf("bot-1", "human"))
        val richHuman = botPlayer(id = "human", cash = 10_000, profile = null)

        val jobOnlyBot = botPlayer(id = "bot-1", cash = 100, living = 500, profile = BotProfile.CONSERVATIVE)
            .copy(businesses = listOf(job))
        assertEquals(null, BotProfile.CONSERVATIVE.planP2pProposal(board, jobOnlyBot, listOf(richHuman)))

        val cashStrappedBot = botPlayer(
            id = "bot-1",
            cash = 200,
            living = 500,
            landList = listOf(land),
            profile = BotProfile.CONSERVATIVE,
        )
        val liquidityProposal = BotProfile.CONSERVATIVE.planP2pProposal(board, cashStrappedBot, listOf(richHuman))
        assertEquals("human", liquidityProposal?.buyerId)
        assertEquals(TradeAsset.LandAsset(land), liquidityProposal?.asset)
        assertEquals(1_900, liquidityProposal?.price)

        val speculatorBot = botPlayer(
            id = "bot-1",
            cash = 5_000,
            living = 500,
            landList = listOf(land),
            profile = BotProfile.SPECULATOR,
        )
        val markupProposal = BotProfile.SPECULATOR.planP2pProposal(board, speculatorBot, listOf(richHuman))
        assertEquals(2_240, markupProposal?.price)
    }

    @Test
    fun avalancheDebtRepaymentTargetsHighestRateFirst() {
        val board = board()
        val mortgage = Debt("m1", DebtKind.MORTGAGE, principal = 5_000, ratePercent = 5)
        val consumer = Debt("c1", DebtKind.CONSUMER, principal = 2_000, ratePercent = 18)
        val indebted = botPlayer(cash = 6_000, living = 500)
            .copy(loan = 7_000, debts = listOf(mortgage, consumer))

        val conservativeRepay = BotProfile.CONSERVATIVE.planDebtRepayment(board, indebted)
        assertEquals(BotDebtRepayment("c1", 2_000), conservativeRepay)

        val speculatorRepay = BotProfile.SPECULATOR.planDebtRepayment(board, indebted)
        assertEquals(BotDebtRepayment("c1", 2_000), speculatorRepay)

        val mortgageOnly = indebted.copy(loan = 5_000, debts = listOf(mortgage))
        assertEquals(BotDebtRepayment("m1", 4_500), BotProfile.CONSERVATIVE.planDebtRepayment(board, mortgageOnly))
        assertEquals(null, BotProfile.SPECULATOR.planDebtRepayment(board, mortgageOnly))
    }

    @Test
    fun botsDepositExcessCashInvestInFundsAndUseCorruptionAsSpeculator() {
        val board = board().copy(contentPackVersions = standardContentPackVersions())
        val wealthy = botPlayer(cash = 100_000, living = 500).copy(investmentPosition = 4, deputies = 1)

        assertTrue(BotProfile.CONSERVATIVE.depositAmount(wealthy) > BotProfile.SPECULATOR.depositAmount(wealthy))
        assertTrue(BotProfile.CONSERVATIVE.fundInvestmentAmount(wealthy) > BotProfile.SPECULATOR.fundInvestmentAmount(wealthy))
        assertEquals(0L, BotProfile.CONSERVATIVE.riskInvestmentStake(wealthy))
        assertTrue(BotProfile.SPECULATOR.riskInvestmentStake(wealthy) > 0L)

        assertFalse(BotProfile.CONSERVATIVE.shouldBuyDeputy(board, wealthy))
        assertTrue(BotProfile.SPECULATOR.shouldBuyDeputy(board, wealthy))

        val corruptBiz = BoardCard.Chance.CorruptBusiness("Deal", price = 10_000, profit = 2_000, oneTimeProfit = 0, deputies = 1)
        assertFalse(BotProfile.CONSERVATIVE.shouldBuyCorruptBusiness(board, wealthy, corruptBiz))
        assertTrue(BotProfile.SPECULATOR.shouldBuyCorruptBusiness(board, wealthy, corruptBiz))
    }

    @Test
    fun botsProactivelyProposePartnershipAndHaveDistinctChatLines() {
        val bigBiz = BoardCard.BigBusiness("Factory", "", price = 20_000, profit = 2_000)
        val link = CardLink(BoardCardType.BigBusiness, 1)
        val board = board(playerIds = setOf("bot-1", "human")).copy(
            activePlayerId = "bot-1",
            takenCard = link,
            generatedCards = mapOf(BoardCardType.BigBusiness to mapOf(1 to bigBiz)),
            contentPackVersions = standardContentPackVersions(),
        )
        val ownerBot = botPlayer(id = "bot-1", cash = 12_000, living = 500, profile = BotProfile.CONSERVATIVE)
        val richHuman = botPlayer(id = "human", cash = 15_000, living = 500, profile = null)

        val proposal = BotProfile.CONSERVATIVE.planPartnershipProposal(board, ownerBot, listOf(richHuman))
        assertEquals(BotPartnershipProposal(partnerId = "human", sharePercent = 50), proposal)

        BotChatEvent.entries.forEach { event ->
            assertTrue(BotProfile.CONSERVATIVE.chatLine(event, 0).isNotBlank())
            assertTrue(BotProfile.SPECULATOR.chatLine(event, 1).isNotBlank())
        }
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
