package ua.vald_zx.game.rat.race.card.shared

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

class P2pTradeTest {

    @Test
    fun businessTradeTransfersOwnershipAndCash() {
        val cafe = Business(type = BusinessType.SMALL, name = "Cafe", price = 5_000, profit = 500)
        val seller = player("seller", cash = 1_000, businesses = listOf(cafe))
        val buyer = player("buyer", cash = 8_000)
        val offer = TradeOffer("t1", seller.id, buyer.id, TradeAsset.BusinessAsset(cafe), price = 6_000)

        val settlement = board().settleTrade(seller, buyer, offer)

        assertTrue(settlement.seller.businesses.isEmpty())
        assertEquals(listOf(cafe), settlement.buyer.businesses)
        assertEquals(7_000, settlement.seller.cash)
        assertEquals(2_000, settlement.buyer.cash)
    }

    @Test
    fun businessTradeRespectsBuyerBusinessLimit() {
        val cafe = Business(type = BusinessType.SMALL, name = "Cafe", price = 5_000, profit = 500)
        val existing = Business(type = BusinessType.SMALL, name = "Shop", price = 4_000, profit = 400)
        val seller = player("seller", businesses = listOf(cafe))
        val buyer = player("buyer", cash = 10_000, businesses = listOf(existing))
        val offer = TradeOffer("t2", seller.id, buyer.id, TradeAsset.BusinessAsset(cafe), price = 5_000)

        val validation = board(businessLimit = 1).validateTradeAcceptance(seller, buyer, offer)
        assertIs<TradeValidation.Invalid>(validation)
        assertFailsWith<IllegalStateException> {
            board(businessLimit = 1).settleTrade(seller, buyer, offer)
        }
    }

    @Test
    fun landAndEstateTradesTransferAssets() {
        val land = Land(name = "Plot", area = 10, price = 2_000)
        val estate = Estate(name = "Flat", price = 15_000)
        val seller = player("seller", cash = 0, landList = listOf(land), estateList = listOf(estate))
        val buyer = player("buyer", cash = 20_000)

        val afterLand = board().settleTrade(
            seller,
            buyer,
            TradeOffer("t3", seller.id, buyer.id, TradeAsset.LandAsset(land), price = 3_000),
        )
        assertTrue(afterLand.seller.landList.isEmpty())
        assertEquals(listOf(land), afterLand.buyer.landList)
        assertEquals(3_000, afterLand.seller.cash)
        assertEquals(17_000, afterLand.buyer.cash)

        val afterEstate = board().settleTrade(
            afterLand.seller,
            afterLand.buyer,
            TradeOffer("t4", seller.id, buyer.id, TradeAsset.EstateAsset(estate), price = 16_000),
        )
        assertTrue(afterEstate.seller.estateList.isEmpty())
        assertEquals(listOf(estate), afterEstate.buyer.estateList)
        assertEquals(19_000, afterEstate.seller.cash)
        assertEquals(1_000, afterEstate.buyer.cash)
    }

    @Test
    fun sharesTradeSpansMultipleLotsAndUpdatesBuyerUnitPrice() {
        val seller = player(
            id = "seller",
            cash = 0,
            sharesList = listOf(
                Shares(SharesType.IT, count = 4, buyPrice = 100),
                Shares(SharesType.IT, count = 6, buyPrice = 120),
                Shares(SharesType.AGRO, count = 5, buyPrice = 50),
            ),
        )
        val buyer = player("buyer", cash = 5_000)
        val offer = TradeOffer(
            id = "t5",
            sellerId = seller.id,
            buyerId = buyer.id,
            asset = TradeAsset.SharesAsset(Shares(SharesType.IT, count = 7, buyPrice = 100)),
            price = 1_400,
        )

        val settlement = board().settleTrade(seller, buyer, offer)

        assertEquals(3, settlement.seller.sharesList.filter { it.type == SharesType.IT }.sumOf { it.count })
        assertEquals(5, settlement.seller.sharesList.filter { it.type == SharesType.AGRO }.sumOf { it.count })
        assertEquals(listOf(Shares(SharesType.IT, count = 7, buyPrice = 200)), settlement.buyer.sharesList)
        assertEquals(1_400, settlement.seller.cash)
        assertEquals(3_600, settlement.buyer.cash)
    }

    @Test
    fun invalidProposalsAndInsufficientBuyerCashAreRejected() {
        val land = Land(name = "Plot", area = 5, price = 500)
        val seller = player("seller", landList = listOf(land))
        val buyer = player("buyer", cash = 100)
        val board = board()

        assertIs<TradeValidation.Invalid>(
            board.validateTradeProposal(seller, seller.id, TradeAsset.LandAsset(land), 500)
        )
        assertIs<TradeValidation.Invalid>(
            board.validateTradeProposal(seller, buyer.id, TradeAsset.LandAsset(land), 0)
        )
        assertIs<TradeValidation.Invalid>(
            board.validateTradeProposal(buyer, seller.id, TradeAsset.LandAsset(land), 500)
        )
        assertIs<TradeValidation.Invalid>(
            board.validateTradeAcceptance(
                seller,
                buyer,
                TradeOffer("t6", seller.id, buyer.id, TradeAsset.LandAsset(land), price = 500),
            )
        )
    }

    @Test
    fun playerCannotSellOwnJob() {
        val job = Business(type = BusinessType.WORK, name = "Engineer", price = 0, profit = 1_500)
        val seller = player("seller", businesses = listOf(job))
        val buyer = player("buyer", cash = 10_000)
        val offer = TradeOffer("t-job", seller.id, buyer.id, TradeAsset.BusinessAsset(job), price = 1_000)

        assertTrue(!seller.hasSellableAssets())
        assertIs<TradeValidation.Invalid>(
            board().validateTradeProposal(seller, buyer.id, TradeAsset.BusinessAsset(job), price = 1_000)
        )
        assertFailsWith<IllegalStateException> {
            board().settleTrade(seller, buyer, offer)
        }
    }

    @Test
    fun tradeOffersSurviveBoardSerialization() {
        val offer = TradeOffer(
            id = "offer-1",
            sellerId = "seller",
            buyerId = "buyer",
            asset = TradeAsset.SharesAsset(Shares(SharesType.IT, count = 3, buyPrice = 100)),
            price = 450,
            createdAtEpochMs = 1_700_000_000_000L,
        )
        val encoded = Json.encodeToString(Board.serializer(), board().copy(tradeOffers = listOf(offer)))
        val decoded = Json.decodeFromString(Board.serializer(), encoded)

        assertEquals(listOf(offer), decoded.tradeOffers)
    }

    private fun board(businessLimit: Long = 3) = Board(
        id = "board",
        name = "Board",
        loanLimit = 10_000,
        businessLimit = businessLimit,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        playerIds = setOf("seller", "buyer"),
    )

    private fun player(
        id: String,
        cash: Long = 0,
        businesses: List<Business> = emptyList(),
        landList: List<Land> = emptyList(),
        estateList: List<Estate> = emptyList(),
        sharesList: List<Shares> = emptyList(),
    ) = Player(
        id = id,
        boardId = "board",
        attrs = PlayerAttributes(color = 0),
        cash = cash,
        businesses = businesses,
        landList = landList,
        estateList = estateList,
        sharesList = sharesList,
    )
}
