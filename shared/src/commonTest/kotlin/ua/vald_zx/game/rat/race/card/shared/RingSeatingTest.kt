package ua.vald_zx.game.rat.race.card.shared

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Every cell of a ring takes a seat, and a big one takes two. Seat more than the ring holds and the last
 * cells are drawn over the first; seat fewer and the ring shows a hole, so both are checked as one sum.
 */
class RingSeatingTest {

    @Test
    fun aRingTooSmallForItsCellsIsReMeasured() {
        val cells = places(40).mapIndexed { index, place -> place.toCellInstance("c$index") }
        val cramped = TrackDefinition(
            id = CoreTrackIds.Inner,
            order = 0,
            cells = cells,
            visual = TrackVisualHint(4, 4),
        )

        val drawn = board(cramped).resolvedTracks().single { it.id == CoreTrackIds.Inner }

        assertTrue(
            drawn.cells.slotDemand() <= drawn.visual.slotCapacity,
            "${drawn.cells.slotDemand()} seats needed, ${drawn.visual.slotCapacity} available",
        )
    }

    /** A roomier ring is a layout someone chose, so it survives untouched even with seats to spare. */
    @Test
    fun aRingLargerThanItsCellsNeedIsKept() {
        val cells = places(20).mapIndexed { index, place -> place.toCellInstance("c$index") }
        val roomy = TrackVisualHint(30, 25)

        val drawn = board(TrackDefinition(CoreTrackIds.Inner, 0, cells = cells, visual = roomy))
            .resolvedTracks()
            .single { it.id == CoreTrackIds.Inner }

        assertEquals(roomy, drawn.visual)
    }

    @Test
    fun aRingThatAlreadyFitsIsLeftAlone() {
        val cells = places(30).mapIndexed { index, place -> place.toCellInstance("c$index") }
        val hint = ringFor(cells.slotDemand())
        val fitting = TrackDefinition(CoreTrackIds.Inner, 0, cells = cells, visual = hint)

        val drawn = board(fitting).resolvedTracks().single { it.id == CoreTrackIds.Inner }

        assertEquals(hint, drawn.visual)
    }

    @Test
    fun everyRingOfEveryBuiltInBoardSeatsItsCells() {
        val drawn = board().resolvedTracks()

        assertTrue(drawn.isNotEmpty())
        drawn.forEach { track ->
            val demand = track.cells.slotDemand()
            assertTrue(
                demand <= track.visual.slotCapacity,
                "${track.id.value}: $demand seats needed, ${track.visual.slotCapacity} available",
            )
        }
    }

    private fun places(count: Int): List<PlaceType> = List(count) { index ->
        if (index % 5 == 0) PlaceType.Salary else PlaceType.Chance
    }

    private fun board(vararg tracks: TrackDefinition) = Board(
        id = "b",
        name = "b",
        loanLimit = 0,
        businessLimit = 0,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        tracks = tracks.toList(),
    )
}
