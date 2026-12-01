package ua.vald_zx.game.rat.race.card.shared

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MarketCrashTest {
    private val crash = BoardCard.EventStore.MarketCrash(
        description = "",
        sector = ShareSectors.TECH,
        sectorDropPercentage = 60,
        marketDropPercentage = 10,
    )

    @Test
    fun legacyTickersKeepStableSectors() {
        val board = board()

        assertEquals(ShareSectors.TECH, board.sectorOf(SharesType.IT))
        assertEquals(ShareSectors.AGRO, board.sectorOf(SharesType.AGRO))
        assertEquals(ShareSectors.ENERGY, board.sectorOf(SharesType.GC))
    }

    @Test
    fun generatedSectorWinsOverLegacyDefault() {
        val board = board().copy(
            generatedBalance = null,
        )

        assertEquals(ShareSectors.INDUSTRY, board.sectorOf("unknown_company"))
    }

    @Test
    fun struckSectorLosesMoreThanTheRestOfTheMarket() {
        val board = board()
        val holdings = listOf(
            Shares(SharesType.IT, count = 10, buyPrice = 100),
            Shares(SharesType.AGRO, count = 10, buyPrice = 100),
        )

        val outcome = board.applyMarketCrash(holdings, crash)

        assertEquals(40, outcome.shares.first { it.type == SharesType.IT }.buyPrice)
        assertEquals(90, outcome.shares.first { it.type == SharesType.AGRO }.buyPrice)
        assertEquals(600 + 100, outcome.lostValue)
    }

    @Test
    fun concentratedPortfolioLosesMoreThanADiversifiedOne() {
        val board = board()
        val concentrated = listOf(Shares(SharesType.IT, count = 20, buyPrice = 100))
        val diversified = listOf(
            Shares(SharesType.IT, count = 10, buyPrice = 100),
            Shares(SharesType.AGRO, count = 10, buyPrice = 100),
        )

        val concentratedLoss = board.applyMarketCrash(concentrated, crash).lostValue
        val diversifiedLoss = board.applyMarketCrash(diversified, crash).lostValue

        assertTrue(
            concentratedLoss > diversifiedLoss,
            "концентрований портфель має втратити більше: $concentratedLoss проти $diversifiedLoss",
        )
    }

    @Test
    fun emptyPortfolioIsUntouched() {
        val outcome = board().applyMarketCrash(emptyList(), crash)

        assertEquals(emptyList(), outcome.shares)
        assertEquals(0, outcome.lostValue)
    }

    @Test
    fun aFullWipeOutNeverTurnsIntoNegativeValue() {
        val total = crash.copy(sectorDropPercentage = 100, marketDropPercentage = 100)
        val outcome = board().applyMarketCrash(listOf(Shares(SharesType.IT, 5, 100)), total)

        assertEquals(0, outcome.shares.single().buyPrice)
        assertEquals(500, outcome.lostValue)
    }

    @Test
    fun crashedSectorDiscountsShareCardsAndRecoversAfterTwoLaps() {
        val techShare = BoardCard.Chance.Shares("IT", price = 100, maxCount = 10, sharesType = SharesType.IT)
        val agroShare = BoardCard.Chance.Shares("AGRO", price = 100, maxCount = 10, sharesType = SharesType.AGRO)
        val initial = board().copy(
            economy = EconomyIndex().withSectorDip(ShareSectors.TECH, dropPercentage = 60),
            generatedCards = mapOf(
                BoardCardType.Chance to mapOf(1 to techShare, 2 to agroShare),
            ),
        )

        val dippedTech = initial.cardOrNull(CardLink(BoardCardType.Chance, 1)) as BoardCard.Chance.Shares
        val unaffectedAgro = initial.cardOrNull(CardLink(BoardCardType.Chance, 2)) as BoardCard.Chance.Shares
        assertEquals(40, dippedTech.price)
        assertEquals(100, unaffectedAgro.price)

        val afterLap1 = initial.registerStartLap("p1", setOf("p1")).board
        assertEquals(1, afterLap1.economy.sectorDips.getValue(ShareSectors.TECH).remainingLaps)
        val stillDipped = afterLap1.cardOrNull(CardLink(BoardCardType.Chance, 1)) as BoardCard.Chance.Shares
        assertEquals(40, stillDipped.price)

        val afterLap2 = afterLap1.registerStartLap("p1", setOf("p1")).board
        assertTrue(afterLap2.economy.sectorDips.isEmpty())
        val recovered = afterLap2.cardOrNull(CardLink(BoardCardType.Chance, 1)) as BoardCard.Chance.Shares
        assertEquals(100, recovered.price)
    }

    private fun board() = Board(
        id = "board",
        name = "Board",
        loanLimit = 0,
        businessLimit = 0,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
    )
}
