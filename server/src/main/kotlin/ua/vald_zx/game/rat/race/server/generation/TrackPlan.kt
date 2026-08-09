package ua.vald_zx.game.rat.race.server.generation

import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.BoardLayer
import ua.vald_zx.game.rat.race.card.shared.CoreTrackIds
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.TrackDefinition
import ua.vald_zx.game.rat.race.card.shared.dreamSlotId
import ua.vald_zx.game.rat.race.card.shared.ringFor
import ua.vald_zx.game.rat.race.card.shared.seedFor
import ua.vald_zx.game.rat.race.card.shared.slotDemand
import ua.vald_zx.game.rat.race.card.shared.toCellInstance
import kotlin.math.roundToInt
import kotlin.random.Random

internal data class PlannedTracks(
    val inner: TrackDefinition,
    val outer: TrackDefinition,
    val dreamCount: Int,
)

/**
 * Builds the cell composition of both rings from the world seed and the difficulty.
 *
 * The pace of a lap is decided here rather than in the economy: how often a salary comes round and how
 * many expense cells stand between two paydays is what a player actually feels.
 */
internal fun planTracks(world: BoardGeneration, difficulty: GameDifficulty): PlannedTracks {
    val profile = difficulty.trackProfile()
    val inner = ring(
        layer = BoardLayer.INNER,
        world = world,
        size = profile.innerCells.varied(world, "inner"),
        salaryShare = profile.salaryShare,
        weights = innerWeights(profile),
        required = INNER_REQUIRED,
    )
    val outer = ring(
        layer = BoardLayer.OUTER,
        world = world,
        size = profile.outerCells.varied(world, "outer"),
        salaryShare = profile.salaryShare,
        weights = outerWeights(profile),
        required = OUTER_REQUIRED,
    )
    return PlannedTracks(
        inner = inner.definition,
        outer = outer.definition,
        dreamCount = outer.places.count { it is PlaceType.Desire },
    )
}

private class PlannedRing(val definition: TrackDefinition, val places: List<PlaceType>)

private fun ring(
    layer: BoardLayer,
    world: BoardGeneration,
    size: Int,
    salaryShare: Double,
    weights: Map<PlaceType, Int>,
    required: Set<PlaceType>,
): PlannedRing {
    val salaries = (size * salaryShare).roundToInt().coerceIn(MIN_SALARY_CELLS, size / 4)
    val fillerCount = size - salaries - 1
    // Only the cells a board cannot work without are guaranteed a slot; setbacks ride on their weight,
    // otherwise every rare punishment would be forced onto the ring at least once.
    val filler = quota(weights, fillerCount, required)
        .flatMap { (place, count) -> List(count) { place } }
        .shuffled(Random(world.seedFor("track-filler", layer.level)))

    val places = MutableList<PlaceType?>(size) { null }
    places[0] = PlaceType.Start
    // Paydays are spread as evenly as the ring allows: bunched salaries would stall half a lap.
    repeat(salaries) { index ->
        val slot = ((index + 0.5) * size / salaries).roundToInt().coerceIn(1, size - 1)
        places[places.freeSlotFrom(slot)] = PlaceType.Salary
    }
    var next = 0
    places.indices.forEach { index ->
        if (places[index] == null) places[index] = filler.getOrElse(next++) { PlaceType.Chance }
    }

    val resolved = places.filterNotNull().withDreamIds()
    val cells = resolved.mapIndexed { index, place ->
        place.toCellInstance("${layer.name.lowercase()}-$index")
    }
    return PlannedRing(
        definition = TrackDefinition(
            id = layer.trackIdOf(),
            order = layer.level,
            cells = cells,
            visual = ringFor(cells.slotDemand()),
        ),
        places = resolved,
    )
}

private fun BoardLayer.trackIdOf() = when (this) {
    BoardLayer.INNER -> CoreTrackIds.Inner
    BoardLayer.OUTER -> CoreTrackIds.Outer
}

private fun MutableList<PlaceType?>.freeSlotFrom(start: Int): Int {
    repeat(size) { step ->
        val index = (start + step) % size
        if (index != 0 && this[index] == null) return index
    }
    return start
}

/** Dream cells carry the id of the dream they offer, so they are numbered once the ring is laid out. */
private fun List<PlaceType>.withDreamIds(): List<PlaceType> {
    var slot = 0
    return map { place -> if (place is PlaceType.Desire) PlaceType.Desire(dreamSlotId(slot++)) else place }
}

private fun Int.varied(world: BoardGeneration, salt: String): Int {
    val spread = (this * RING_VARIATION).roundToInt().coerceAtLeast(1)
    val offset = Random(world.seedFor("track-size-$salt", 0)).nextInt(-spread, spread + 1)
    return (this + offset).coerceAtLeast(MIN_RING_CELLS)
}

private fun innerWeights(profile: TrackProfile): Map<PlaceType, Int> = mapOf(
    PlaceType.Expenses to weight(18 * profile.expenses),
    PlaceType.Chance to weight(15.0),
    PlaceType.Store to weight(14.0),
    PlaceType.Business to weight(11 * profile.opportunity),
    PlaceType.Shopping to weight(8 * profile.opportunity),
    PlaceType.Love to weight(2.0),
    PlaceType.Bankruptcy to weight(1 * profile.setback),
    PlaceType.Rest to weight(1 * profile.setback),
    PlaceType.Child to weight(1.0),
    PlaceType.Divorce to weight(1 * profile.setback),
    PlaceType.Resignation to weight(1 * profile.setback),
)

private fun outerWeights(profile: TrackProfile): Map<PlaceType, Int> = mapOf(
    PlaceType.Desire("") to weight(22.0),
    PlaceType.Chance to weight(12.0),
    PlaceType.Shopping to weight(10.0),
    PlaceType.Store to weight(10.0),
    PlaceType.BigBusiness to weight(9 * profile.opportunity),
    PlaceType.Deputy to weight(4.0),
    PlaceType.Bankruptcy to weight(1 * profile.setback),
    PlaceType.TaxInspection to weight(1 * profile.setback),
)

private fun weight(value: Double): Int = value.roundToInt().coerceAtLeast(1)

private class TrackProfile(
    val innerCells: Int,
    val outerCells: Int,
    val salaryShare: Double,
    val expenses: Double,
    val opportunity: Double,
    val setback: Double,
)

private fun GameDifficulty.trackProfile(): TrackProfile = when (this) {
    GameDifficulty.FAST -> TrackProfile(
        innerCells = 56,
        outerCells = 52,
        salaryShare = 0.09,
        expenses = 0.6,
        opportunity = 1.3,
        setback = 1.0,
    )

    GameDifficulty.STANDARD -> TrackProfile(
        innerCells = 78,
        outerCells = 74,
        salaryShare = 0.07,
        expenses = 0.85,
        opportunity = 1.0,
        setback = 1.0,
    )

    GameDifficulty.HARDCORE -> TrackProfile(
        innerCells = 86,
        outerCells = 80,
        salaryShare = 0.06,
        expenses = 1.15,
        opportunity = 0.9,
        setback = 2.2,
    )
}

private val INNER_REQUIRED = setOf(
    PlaceType.Business,
    PlaceType.Shopping,
    PlaceType.Chance,
    PlaceType.Store,
    PlaceType.Expenses,
)

private val OUTER_REQUIRED = setOf(
    PlaceType.Desire(""),
    PlaceType.BigBusiness,
    PlaceType.Shopping,
    PlaceType.Chance,
    PlaceType.Store,
)

private const val MIN_SALARY_CELLS = 3
private const val MIN_RING_CELLS = 24
private const val RING_VARIATION = 0.08
