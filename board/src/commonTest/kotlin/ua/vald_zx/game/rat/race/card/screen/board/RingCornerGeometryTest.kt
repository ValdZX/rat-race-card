package ua.vald_zx.game.rat.race.card.screen.board

import ua.vald_zx.game.rat.race.card.shared.TrackVisualHint
import ua.vald_zx.game.rat.race.card.shared.ringFor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * The composition of a ring is planned against [TrackVisualHint.cornerSlots] while the board is drawn by
 * [getLocationOnBoard], so the two have to name the same four seats.
 */
class RingCornerGeometryTest {

    @Test
    fun theCornerSlotsAreTheSeatsTheRendererTurnsOn() {
        eachRing { hint ->
            val (h, v) = hint.horizontalCells to hint.verticalCells
            val corners = hint.cornerSlots.map { getLocationOnBoard(it, h, v) }

            assertEquals(Location(Side.TOP, 0), corners[0], "ring ${h}x$v")
            assertEquals(Location(Side.TOP, h - 2), corners[1], "ring ${h}x$v")
            assertEquals(Location(Side.LEFT, v - 2), corners[2], "ring ${h}x$v")
            assertEquals(Location(Side.BOTTOM, 1), corners[3], "ring ${h}x$v")
        }
    }

    @Test
    fun theSidesBetweenCornersAddUpToTheWholeRing() {
        eachRing { hint ->
            val corners = hint.cornerSlots
            val sides = hint.betweenCorners

            assertEquals(corners.size, sides.size, "ring $hint")
            assertEquals(hint.slotCapacity, corners.size * 2 + sides.sum(), "ring $hint")
            assertTrue(sides.all { it >= 0 }, "ring $hint has a side of ${sides.min()} slots")
        }
    }

    @Test
    fun aRingAlwaysSeatsWhatItWasAskedFor() {
        (8..400).forEach { slots ->
            val hint = ringFor(slots)
            assertTrue(hint.slotCapacity >= slots, "ring for $slots slots seats only ${hint.slotCapacity}")
            assertTrue(
                hint.horizontalCells >= hint.verticalCells / 2,
                "ring for $slots slots is a strip: ${hint.horizontalCells}x${hint.verticalCells}",
            )
        }
    }

    private fun eachRing(check: (TrackVisualHint) -> Unit) {
        (8..400).forEach { slots -> check(ringFor(slots)) }
    }
}
