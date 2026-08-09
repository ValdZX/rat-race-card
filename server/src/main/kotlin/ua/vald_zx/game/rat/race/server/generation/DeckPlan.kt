package ua.vald_zx.game.rat.race.server.generation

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

private fun List<Long>.ascending(): List<Long> {
    var previous = Long.MIN_VALUE
    return map { value ->
        val next = if (value > previous) value else previous + 1
        previous = next
        next
    }
}

private const val JITTER = 0.6
