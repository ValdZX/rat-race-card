package ua.vald_zx.game.rat.race.card.shared

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class IndexedCardPriceTest {

    @Test
    fun aNeutralEconomyLeavesEveryPriceAlone() {
        val card = BoardCard.Shopping(description = "Авто", price = 10_000, shopType = ShopType.AUTO, credit = "")

        assertEquals(card, card.withPriceIndex(EconomyIndex()))
    }

    @Test
    fun inflationRaisesWhatThePlayerPaysToday() {
        val index = EconomyIndex(period = 1, priceIndexPercent = 150, salaryIndexPercent = 125)

        val shopping = BoardCard.Shopping("Авто", 10_000, ShopType.AUTO, credit = "")
            .withPriceIndex(index)
        val business = BoardCard.SmallBusiness("Кіоск", "", price = 4_000, profit = 900)
            .withPriceIndex(index)
        val job = BoardCard.Chance.RandomJob("Підробіток", profit = 2_000).withPriceIndex(index)

        assertEquals(15_000, assertIs<BoardCard.Shopping>(shopping).price)
        assertEquals(6_000, assertIs<BoardCard.SmallBusiness>(business).price)
        assertEquals(
            900,
            assertIs<BoardCard.SmallBusiness>(business).profit,
            "регулярний дохід індексується у фінансовому знімку, а не в ціні картки",
        )
        assertEquals(3_000, assertIs<BoardCard.Chance.RandomJob>(job).profit)
    }

    @Test
    fun aDrawnCardCarriesTheBoardEconomy() {
        val link = CardLink(BoardCardType.Shopping, 1)
        val board = board(
            economy = EconomyIndex(period = 2, priceIndexPercent = 200, salaryIndexPercent = 150),
            cards = mapOf(
                BoardCardType.Shopping to mapOf(
                    1 to BoardCard.Shopping("Авто", 10_000, ShopType.AUTO, credit = ""),
                ),
            ),
        )

        val drawn = assertIs<BoardCard.Shopping>(board.cardOrNull(link))

        assertEquals(20_000, drawn.price)
    }

    @Test
    fun aNewPeriodAlsoLiftsTheCreditLimit() {
        val board = board().copy(
            loanLimit = 10_000,
            inflation = InflationSettings(enabled = true, periodRatePercent = 20),
        )

        assertEquals(12_000, board.advanceEconomy().loanLimit)
    }

    private fun board(
        economy: EconomyIndex = EconomyIndex(),
        cards: Map<BoardCardType, Map<Int, BoardCard>> = emptyMap(),
    ) = Board(
        id = "board",
        name = "Board",
        loanLimit = 100_000,
        businessLimit = 3,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        economy = economy,
        generatedCards = cards,
    )
}
