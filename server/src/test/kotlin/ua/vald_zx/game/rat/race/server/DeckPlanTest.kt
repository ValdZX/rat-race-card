package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.server.generation.BoardGenerator
import ua.vald_zx.game.rat.race.server.generation.DeckLayout
import ua.vald_zx.game.rat.race.server.generation.distinctGeometricLadder
import ua.vald_zx.game.rat.race.server.generation.geometricLadder
import ua.vald_zx.game.rat.race.server.generation.quota
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DeckPlanTest {

    @Test
    fun aQuotaSpendsEveryCardInTheDeck() {
        listOf(7, 12, 24, 40, 138).forEach { size ->
            val counts = quota(mapOf("a" to 30, "b" to 25, "c" to 5, "d" to 1), size)

            assertEquals(size, counts.values.sum(), "квота для $size карток не витрачає колоду")
        }
    }

    @Test
    fun everyRequiredKindGetsAtLeastOneCard() {
        val counts = quota(mapOf("common" to 900, "rare" to 1, "rarer" to 1), size = 24)

        assertEquals(setOf("common", "rare", "rarer"), counts.keys)
        assertTrue(counts.values.all { it >= 1 })
    }

    @Test
    fun aDeckSmallerThanTheKindListFillsTheHeaviestKindsFirst() {
        val counts = quota(mapOf("a" to 50, "b" to 30, "c" to 20, "d" to 10), size = 2)

        assertEquals(2, counts.values.sum())
        assertEquals(setOf("a", "b"), counts.keys)
    }

    @Test
    fun theShareOfEachKindFollowsItsWeight() {
        val counts = quota(mapOf("half" to 50, "third" to 30, "rest" to 20), size = 100)

        assertTrue(abs(counts.getValue("half") - 50) <= 2, counts.toString())
        assertTrue(abs(counts.getValue("third") - 30) <= 2, counts.toString())
        assertTrue(abs(counts.getValue("rest") - 20) <= 2, counts.toString())
    }

    @Test
    fun aLadderNeverLeavesItsBand() {
        val ladder = geometricLadder(lowest = 1_400, highest = 4_200, steps = 40)

        assertEquals(40, ladder.size)
        assertTrue(ladder.all { it in 1_400..4_200 }, ladder.toString())
        assertEquals(ladder.sorted(), ladder, "драбина має зростати")
    }

    @Test
    fun aLadderReachesBothEndsOfItsBand() {
        val ladder = geometricLadder(lowest = 1_000, highest = 100_000, steps = 6)

        assertEquals(1_000, ladder.first())
        assertEquals(100_000, ladder.last())
    }

    @Test
    fun aGeometricLadderPutsMoreCardsInTheCheapHalf() {
        val ladder = geometricLadder(lowest = 100, highest = 100_000, steps = 20)
        val middle = (100L + 100_000) / 2

        assertTrue(ladder.count { it < middle } > ladder.count { it >= middle }, ladder.toString())
    }

    @Test
    fun aStoredBandAlwaysOffersDistinctChoices() {
        val ladder = distinctGeometricLadder(lowest = 3, highest = 4, steps = 4)

        assertEquals(4, ladder.distinct().size, ladder.toString())
        assertEquals(ladder.sorted(), ladder)
    }

    @Test
    fun theSameSeedRebuildsTheSameLayout() {
        val counts = mapOf("a" to 5, "b" to 3)

        val first = DeckLayout(counts, seed = 7)
        val second = DeckLayout(counts, seed = 7)
        val other = DeckLayout(counts, seed = 8)

        val ids = (1..8).toList()
        assertEquals(ids.map(first::kindOf), ids.map(second::kindOf))
        assertEquals(ids.map(first::slotOf), ids.map(second::slotOf))
        assertTrue(ids.map(first::kindOf) != ids.map(other::kindOf) || ids.map(first::slotOf) != ids.map(other::slotOf))
    }

    @Test
    fun everyKindUsesEachOfItsSlotsExactlyOnce() {
        val counts = mapOf("a" to 5, "b" to 3)
        val layout = DeckLayout(counts, seed = 11)

        counts.forEach { (kind, count) ->
            val slots = (1..8).filter { layout.kindOf(it) == kind }.map(layout::slotOf)
            assertEquals((0 until count).toList(), slots.sorted(), "слоти $kind не покривають ${0 until count}")
        }
    }

    @Test
    fun aSmallChanceDeckStillHoldsEveryKind() {
        val kinds = BoardGenerator(world(), testBalance())
            .generate(mapOf(BoardCardType.Chance to 12))
            .getValue(BoardCardType.Chance)
            .values
            .map { it::class }
            .toSet()

        assertEquals(7, kinds.size, "у колоді з 12 випадків бракує видів: $kinds")
    }

    @Test
    fun theCheapestBusinessAlwaysAppearsNoMatterTheDeckSize() {
        val balance = testBalance()
        listOf(8, 24, 40).forEach { size ->
            val prices = BoardGenerator(world(), balance)
                .generate(mapOf(BoardCardType.SmallBusiness to size))
                .getValue(BoardCardType.SmallBusiness)
                .values
                .filterIsInstance<BoardCard.SmallBusiness>()
                .map { it.price }

            assertEquals(balance.smallBusinessPrices.min(), prices.min(), "колода з $size карток без дешевого входу")
            assertEquals(balance.smallBusinessPrices.max(), prices.max(), "колода з $size карток без верхівки")
        }
    }

    @Test
    fun aDearerBusinessEarnsASmallerShareOfItself() {
        val businesses = BoardGenerator(world(), testBalance())
            .generate(mapOf(BoardCardType.MediumBusiness to 24))
            .getValue(BoardCardType.MediumBusiness)
            .values
            .filterIsInstance<BoardCard.MediumBusiness>()
            .sortedBy { it.price }

        val cheapestReturn = businesses.first().profit * 100 / businesses.first().price
        val dearestReturn = businesses.last().profit * 100 / businesses.last().price
        assertTrue(
            cheapestReturn >= dearestReturn,
            "дешевий бізнес має бути ефективнішим: $cheapestReturn проти $dearestReturn",
        )
        assertTrue(businesses.first().profit < businesses.last().profit, "дорожчий бізнес має давати більше грошей")
    }

    private fun world(seed: Long = 42) = BoardGeneration(
        enabled = true,
        theme = "космічна колонія",
        locality = "Марс",
        epoch = "2140",
        seed = seed,
    )
}
