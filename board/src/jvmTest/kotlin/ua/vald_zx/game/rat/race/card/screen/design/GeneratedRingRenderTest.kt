package ua.vald_zx.game.rat.race.card.screen.design

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlinx.datetime.LocalDateTime
import ua.vald_zx.game.rat.race.card.screen.board.boardLayersOf
import ua.vald_zx.game.rat.race.card.screen.board.calculateBoardLayout
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.BoardLayer
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.defaultTrackDefinition
import ua.vald_zx.game.rat.race.card.shared.ringFor
import ua.vald_zx.game.rat.race.card.shared.slotDemand
import ua.vald_zx.game.rat.race.card.shared.toCellInstance
import ua.vald_zx.game.rat.race.card.shared.trackId
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The generator is free to compose a ring of any length, so the renderer is checked against rings it
 * never saw rather than against the static board.
 */
class GeneratedRingRenderTest {

    @Test
    fun anyGeneratedRingIsDrawnWholeAndInOrder() {
        RING_SIZES.forEach { size ->
            val places = ringOf(size)
            val layout = calculateBoardLayout(
                boardSize = DpSize(900.dp, 620.dp),
                isVertical = false,
                layers = boardLayersOf(boardWith(places)),
            )
            requireNotNull(layout) { "кільце на $size клітинок не розклалось" }

            val drawn = layout.innerRoute.places.sortedBy { it.index }
            assertEquals(size, drawn.size, "кільце на $size клітинок намальоване не повністю")
            assertEquals(places, drawn.map { it.place.type }, "порядок кільця на $size клітинок поїхав")
        }
    }

    @Test
    fun aPortraitTableDrawsTheSameRing() {
        RING_SIZES.forEach { size ->
            val places = ringOf(size)
            val layout = calculateBoardLayout(
                boardSize = DpSize(520.dp, 900.dp),
                isVertical = true,
                layers = boardLayersOf(boardWith(places)),
            )
            requireNotNull(layout) { "вертикальне кільце на $size клітинок не розклалось" }
            assertEquals(size, layout.innerRoute.places.size, "вертикальне кільце на $size клітинок обрізане")
        }
    }

    @Test
    fun everyCellGetsItsOwnSpot() {
        RING_SIZES.forEach { size ->
            val layout = calculateBoardLayout(
                boardSize = DpSize(900.dp, 620.dp),
                isVertical = false,
                layers = boardLayersOf(boardWith(ringOf(size))),
            )
            requireNotNull(layout)
            val spots = layout.innerRoute.places.map { it.place.offset }
            assertEquals(spots.size, spots.distinct().size, "у кільці на $size клітинок дві клітинки в одному місці")
        }
    }

    @Test
    fun theRingAsksForAPerimeterThatSeatsIt() {
        RING_SIZES.forEach { size ->
            val cells = ringOf(size).mapIndexed { index, place -> place.toCellInstance("inner-$index") }
            val visual = ringFor(cells.slotDemand())
            assertTrue(
                cells.slotDemand() <= visual.slotCapacity,
                "периметр $visual не всадить $size клітинок",
            )
        }
    }

    private fun boardWith(places: List<PlaceType>): Board {
        val cells = places.mapIndexed { index, place -> place.toCellInstance("inner-$index") }
        val definition = BoardLayer.INNER.defaultTrackDefinition().copy(
            cells = cells,
            visual = ringFor(cells.slotDemand()),
        )
        return Board(
            id = "b",
            name = "b",
            loanLimit = 0,
            businessLimit = 0,
            createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
            cards = emptyMap(),
            tracks = listOf(definition),
        )
    }

    private fun ringOf(size: Int): List<PlaceType> {
        val random = Random(size.toLong())
        return List(size) { index ->
            if (index == 0) PlaceType.Start else FILLER[random.nextInt(FILLER.size)]
        }
    }

    private companion object {
        val RING_SIZES = listOf(28, 41, 56, 78, 96)
        val FILLER = listOf(
            PlaceType.Salary,
            PlaceType.Business,
            PlaceType.BigBusiness,
            PlaceType.Shopping,
            PlaceType.Chance,
            PlaceType.Store,
            PlaceType.Expenses,
            PlaceType.Desire("dream-1"),
        )
    }
}
