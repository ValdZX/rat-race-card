package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.TrackDefinition
import ua.vald_zx.game.rat.race.card.shared.slotCost
import ua.vald_zx.game.rat.race.card.shared.slotDemand
import ua.vald_zx.game.rat.race.card.shared.toPlaceType
import ua.vald_zx.game.rat.race.server.generation.planTracks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A corner seat is drawn twice as large as an ordinary cell, so the composition and the geometry have to
 * agree on which slots are corners — otherwise the ring draws a small cell into a big seat.
 */
class TrackCornerTest {

    @Test
    fun everyCornerOfEveryGeneratedRingIsAPayday() {
        eachRing { name, track ->
            val bySlot = track.cellsBySlot()
            track.visual.cornerSlots.forEach { corner ->
                val place = bySlot[corner]
                assertEquals(PlaceType.Salary, place, "$name: slot $corner is $place, not a payday")
            }
        }
    }

    @Test
    fun noCellStraddlesACorner() {
        eachRing { name, track ->
            val bySlot = track.cellsBySlot()
            track.visual.cornerSlots.forEach { corner ->
                assertTrue(bySlot.containsKey(corner), "$name: no cell starts on corner slot $corner")
            }
        }
    }

    @Test
    fun everyRingFillsItsSeatingExactly() {
        eachRing { name, track ->
            val demand = track.cells.slotDemand()
            val capacity = track.visual.slotCapacity
            assertEquals(capacity, demand, "$name: $demand cells' worth of seats against a ring of $capacity")
        }
    }

    @Test
    fun noBigCellRunsIntoACorner() {
        eachRing { name, track ->
            val visual = track.visual
            var slot = 0
            track.cells.forEach { cell ->
                val place = cell.toPlaceType()
                if (place.slotCost > 1) {
                    assertTrue(
                        slot + 1 !in visual.cornerSlots && slot + 1 < visual.slotCapacity,
                        "$name: ${place.name} at slot $slot runs into the corner at ${slot + 1}",
                    )
                }
                slot += place.slotCost
            }
        }
    }

    @Test
    fun playersEnterTheRingOnItsStartCell() {
        eachRing { name, track ->
            assertEquals(
                PlaceType.Start,
                track.cells[ENTRY_CELL_INDEX].toPlaceType(),
                "$name: cell $ENTRY_CELL_INDEX is not Start",
            )
            assertEquals(1, track.cells.count { it.toPlaceType() == PlaceType.Start }, "$name: Start is not unique")
        }
    }

    private fun eachRing(check: (String, TrackDefinition) -> Unit) {
        (1L..25L).forEach { seed ->
            GameDifficulty.entries.forEach { difficulty ->
                val tracks = planTracks(BoardGeneration(enabled = true, theme = "тест", seed = seed), difficulty)
                check("$difficulty seed $seed inner", tracks.inner)
                check("$difficulty seed $seed outer", tracks.outer)
            }
        }
    }

    private fun TrackDefinition.cellsBySlot(): Map<Int, PlaceType> {
        var slot = 0
        return cells.associate { cell ->
            val place = cell.toPlaceType()
            val at = slot
            slot += place.slotCost
            at to place
        }
    }

    private companion object {
        const val ENTRY_CELL_INDEX = 1
    }
}
