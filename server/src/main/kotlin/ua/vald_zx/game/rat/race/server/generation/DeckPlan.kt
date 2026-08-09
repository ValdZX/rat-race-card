package ua.vald_zx.game.rat.race.server.generation

import kotlin.math.roundToInt
import ua.vald_zx.game.rat.race.card.shared.toPlaceType
import ua.vald_zx.game.rat.race.card.shared.expectedPace
import ua.vald_zx.game.rat.race.card.shared.TrackDefinition
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.random.Random

internal fun <T> quota(
    weights: Map<T, Int>,
    size: Int,
    required: Collection<T> = weights.keys,
): Map<T, Int> {
    if (size <= 0) return emptyMap()
    val positive = weights.filterValues { it > 0 }.ifEmpty { weights.mapValues { 1 } }
    if (positive.isEmpty()) return emptyMap()

    val byWeight = positive.entries.sortedByDescending { it.value }.map { it.key }
    val reserved = byWeight.filter { it in required }.take(size).toSet()
    val free = size - reserved.size

    val total = positive.values.sum().toDouble()
    val exact = positive.mapValues { (_, weight) -> free * weight / total }
    val floors = exact.mapValues { floor(it.value).toInt() }
    val leftovers = free - floors.values.sum()
    val bonus = exact.entries
        .sortedByDescending { it.value - floor(it.value) }
        .take(leftovers)
        .map { it.key }
        .toSet()

    return positive.keys
        .associateWith { kind ->
            (if (kind in reserved) 1 else 0) + floors.getValue(kind) + (if (kind in bonus) 1 else 0)
        }
        .filterValues { it > 0 }
}

/**
 * Equal-ratio steps between the ends, so a deck holds many cheap cards and a few dear ones.
 * Values never leave the band; repeats are allowed when there are more cards than whole numbers.
 */
internal fun geometricLadder(lowest: Long, highest: Long, steps: Int, random: Random? = null): List<Long> {
    if (steps <= 0) return emptyList()
    val low = lowest.coerceAtLeast(1)
    val high = highest.coerceAtLeast(low)
    if (steps == 1 || high == low) return List(steps) { low }
    val ratio = (high.toDouble() / low).pow(1.0 / (steps - 1))
    return List(steps) { index ->
        when (index) {
            0 -> low
            steps - 1 -> high
            else -> {
                val exact = low * ratio.pow(index)
                val spread = if (random == null) 0.0 else (random.nextDouble() - 0.5) * JITTER * (ratio - 1)
                (exact * (1 + spread)).roundToLong().nice().coerceIn(low, high)
            }
        }
    }
}

/** Equal steps: percentages read better on a straight scale. */
internal fun linearLadder(lowest: Long, highest: Long, steps: Int): List<Long> {
    if (steps <= 0) return emptyList()
    val low = lowest
    val high = highest.coerceAtLeast(low)
    if (steps == 1 || high == low) return List(steps) { low }
    return List(steps) { index -> low + (high - low) * index / (steps - 1) }
}

/** The band summary stored in the balance: every option has to be a distinct choice. */
internal fun distinctGeometricLadder(lowest: Long, highest: Long, steps: Int): List<Long> {
    if (steps <= 0) return emptyList()
    val low = lowest.coerceAtLeast(1)
    val high = maxOf(highest, low + steps - 1)
    return geometricLadder(low, high, steps).ascending()
}

internal fun distinctLinearLadder(lowest: Long, highest: Long, steps: Int): List<Long> {
    if (steps <= 0) return emptyList()
    val high = maxOf(highest, lowest + steps - 1)
    return linearLadder(lowest, high, steps).ascending()
}

internal fun List<Long>.spreadOver(steps: Int, seed: Long): List<Long> =
    geometricLadder(min(), max(), steps, Random(seed))

internal fun List<Long>.spreadLinearlyOver(steps: Int): List<Long> = linearLadder(min(), max(), steps)

internal class DeckLayout<K : Any>(private val counts: Map<K, Int>, seed: Long) {

    private val assignment: List<Pair<K, Int>> = counts
        .flatMap { (kind, count) -> (0 until count).map { slot -> kind to slot } }
        .shuffled(Random(seed))

    val size: Int = assignment.size

    fun kindOf(cardId: Int): K = at(cardId).first

    fun slotOf(cardId: Int): Int = at(cardId).second

    fun countOf(kind: K): Int = counts[kind] ?: 0

    private fun at(cardId: Int): Pair<K, Int> = assignment[(cardId - 1).mod(size.coerceAtLeast(1))]
}

/**
 * Two significant digits, always downwards: a floor stays inside its band and a ceiling never breaks it,
 * so the derived numbers still pass the band checks after rounding.
 */
internal fun Long.nice(): Long {
    if (this < 100) return coerceAtLeast(1)
    var unit = 1L
    var rest = this
    while (rest >= 100) {
        rest /= 10
        unit *= 10
    }
    return rest * unit
}

/**
 * The same two digits upwards, for a bound the derived value must clear rather than stay under:
 * a tier floor is defined as so many salaries, and rounding it down would put it below its own definition.
 */
internal fun Long.niceUp(): Long {
    if (this < 100) return coerceAtLeast(1)
    var unit = 1L
    var rest = this
    while (rest >= 100) {
        rest /= 10
        unit *= 10
    }
    return if (rest * unit == this) this else (rest + 1) * unit
}

private fun List<Long>.ascending(): List<Long> {
    var previous = Long.MIN_VALUE
    return map { value ->
        val next = if (value > previous) value else previous + 1
        previous = next
        next
    }
}

private const val JITTER = 0.6

/**
 * How many cards a deck needs. A deck is not a catalogue: what matters is that a table rarely sees the
 * same card twice, and every card past that costs a generation call and is never looked at.
 *
 * The demand is read off the board itself — how many cells of that kind a lap has, and how many laps
 * the mode is expected to take — so a hardcore ring full of expense cells gets a thicker expense deck
 * and a short fast ring gets a thin one.
 */
internal fun planDeckSizes(tracks: PlannedTracks, difficulty: GameDifficulty): Map<BoardCardType, Int> {
    val pace = difficulty.expectedPace
    val inner = RingDemand(tracks.inner, pace.innerTurns)
    val outer = RingDemand(tracks.outer, pace.outerTurns)
    val businessOffers = inner.draws(PlaceType.Business) + outer.draws(PlaceType.Business)
    val draws = mapOf(
        BoardCardType.SmallBusiness to businessOffers * SMALL_SHARE,
        BoardCardType.MediumBusiness to businessOffers * MEDIUM_SHARE,
        BoardCardType.BigBusiness to businessOffers * BIG_SHARE +
                inner.draws(PlaceType.BigBusiness) + outer.draws(PlaceType.BigBusiness),
        BoardCardType.Shopping to inner.draws(PlaceType.Shopping) + outer.draws(PlaceType.Shopping),
        BoardCardType.Expenses to inner.draws(PlaceType.Expenses) + outer.draws(PlaceType.Expenses),
        BoardCardType.Chance to inner.draws(PlaceType.Chance) + outer.draws(PlaceType.Chance),
        BoardCardType.EventStore to inner.draws(PlaceType.Store) + outer.draws(PlaceType.Store),
        BoardCardType.Deputy to inner.draws(PlaceType.Deputy) + outer.draws(PlaceType.Deputy),
    )
    return BoardCardType.entries.associateWith { type ->
        ((draws[type] ?: 0.0) * VARIETY).roundToInt().coerceIn(MIN_DECK, MAX_DECK)
    }
}

private class RingDemand(track: TrackDefinition, turns: Int) {
    private val places = track.cells.map { it.toPlaceType() }
    private val landings = turns.toDouble() * TABLE_PLAYERS

    fun draws(place: PlaceType): Double {
        if (places.isEmpty()) return 0.0
        return landings * places.count { it == place } / places.size
    }
}

/** A player climbs the ladder during the game, so a business cell offers each tier for part of it. */
private const val SMALL_SHARE = 0.45
private const val MEDIUM_SHARE = 0.35
private const val BIG_SHARE = 0.20
private const val TABLE_PLAYERS = 4
private const val VARIETY = 1.3
private const val MIN_DECK = 14
private const val MAX_DECK = 120
