package ua.vald_zx.game.rat.race.card.screen.board

import ua.vald_zx.game.rat.race.card.shared.CORNER_SLOTS
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.TrackVisualHint
import ua.vald_zx.game.rat.race.card.shared.ringFor
import ua.vald_zx.game.rat.race.card.shared.slotCost
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RingOccupancyTest {

    @Test
    fun aFilledRingTilesItsBandExactly() {
        eachRing { hint, places ->
            val claimed = mutableMapOf<Pair<Int, Int>, Int>()
            var slot = 0
            places.forEachIndexed { index, place ->
                squaresOf(place, slot, hint).forEach { square ->
                    val earlier = claimed.put(square, index)
                    assertTrue(earlier == null, "$hint: cells $earlier and $index both claim $square")
                }
                slot += place.slotCost
            }

            assertEquals(bandOf(hint), claimed.keys, "$hint: the band is not covered exactly")
        }
    }

    @Test
    fun everyCornerSquareBelongsToABigCell() {
        eachRing { hint, places ->
            val corners = setOf(
                0 to 0,
                hint.horizontalCells - 1 to 0,
                hint.horizontalCells - 1 to hint.verticalCells - 1,
                0 to hint.verticalCells - 1,
            )
            var slot = 0
            val bigSquares = places.flatMap { place ->
                val squares = if (place.slotCost > 1) squaresOf(place, slot, hint) else emptyList()
                slot += place.slotCost
                squares
            }.toSet()

            assertTrue(bigSquares.containsAll(corners), "$hint: a corner square is drawn by a small cell")
        }
    }

    /** The squares a cell covers, from the same rules the renderer lays it out with. */
    private fun squaresOf(place: PlaceType, slot: Int, hint: TrackVisualHint): List<Pair<Int, Int>> {
        val horizontal = hint.horizontalCells
        val vertical = hint.verticalCells
        val location = getLocationOnBoard(slot, horizontal, vertical)
        val big = place.slotCost > 1
        val (left, top) = when (location.side) {
            Side.TOP -> location.position to 0
            Side.LEFT -> horizontal - 2 to location.position
            Side.BOTTOM -> location.position - (if (big) 1 else 0) to vertical - 2
            Side.RIGHT -> 0 to location.position - (if (big) 1 else 0)
        }
        val width = if (big || !location.side.isHorizontal) 2 else 1
        val height = if (big || location.side.isHorizontal) 2 else 1
        return (0 until width).flatMap { x -> (0 until height).map { y -> left + x to top + y } }
    }

    /** Every square of a band two cells deep around a ring. */
    private fun bandOf(hint: TrackVisualHint): Set<Pair<Int, Int>> =
        (0 until hint.horizontalCells).flatMap { x ->
            (0 until hint.verticalCells).map { y -> x to y }
        }.filter { (x, y) ->
            x < 2 || y < 2 || x >= hint.horizontalCells - 2 || y >= hint.verticalCells - 2
        }.toSet()

    /** A valid seating: a big cell on each corner and the sides filled to the last slot. */
    private fun eachRing(check: (TrackVisualHint, List<PlaceType>) -> Unit) {
        (8..200).forEach { slots ->
            val hint = ringFor(slots)
            val places = mutableListOf<PlaceType>()
            hint.betweenCorners.forEach { budget ->
                places += PlaceType.Salary
                var free = budget
                while (free > 0) {
                    val big = free >= CORNER_SLOTS && free % 3 == 0
                    places += if (big) PlaceType.Child else PlaceType.Chance
                    free -= if (big) CORNER_SLOTS else 1
                }
            }
            check(hint, places)
        }
    }
}
