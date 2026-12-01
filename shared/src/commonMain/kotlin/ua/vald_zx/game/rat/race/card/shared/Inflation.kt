package ua.vald_zx.game.rat.race.card.shared

import kotlinx.serialization.Serializable

@Serializable
data class InflationSettings(
    val enabled: Boolean = false,
    val periodRatePercent: Long = 0,
    val salaryIndexationPercent: Long = 50,
) {
    fun validate(): ValidationResult {
        val errors = buildList {
            if (periodRatePercent < 0) add("Inflation rate must not be negative")
            if (periodRatePercent > MAX_PERIOD_RATE_PERCENT) {
                add("Inflation rate must not exceed $MAX_PERIOD_RATE_PERCENT% per period")
            }
            if (salaryIndexationPercent !in 0..MAX_SALARY_INDEXATION_PERCENT) {
                add("Salary indexation must be between 0 and $MAX_SALARY_INDEXATION_PERCENT%")
            }
        }
        return if (errors.isEmpty()) ValidationResult.Valid else ValidationResult.Invalid(errors)
    }

    companion object {
        const val MAX_PERIOD_RATE_PERCENT = 50L
        const val MAX_SALARY_INDEXATION_PERCENT = 100L
    }
}

@Serializable
data class SectorDip(
    val pricePercent: Long,
    val remainingLaps: Int,
)

@Serializable
data class EconomyIndex(
    val period: Long = 0,
    val priceIndexPercent: Long = NEUTRAL_INDEX_PERCENT,
    val salaryIndexPercent: Long = NEUTRAL_INDEX_PERCENT,
    val sectorDips: Map<String, SectorDip> = emptyMap(),
) {
    val cumulativeInflationPercent: Long
        get() = priceIndexPercent - NEUTRAL_INDEX_PERCENT

    val salaryLagPercent: Long
        get() = priceIndexPercent - salaryIndexPercent

    fun sectorPricePercent(sector: String): Long =
        sectorDips[sector]?.pricePercent ?: NEUTRAL_INDEX_PERCENT
}

const val DEFAULT_CRASH_RECOVERY_LAPS = 2
private const val MIN_SECTOR_DIP_PERCENT = 20L

fun EconomyIndex.withSectorDip(
    sector: String,
    dropPercentage: Long,
    laps: Int = DEFAULT_CRASH_RECOVERY_LAPS,
): EconomyIndex {
    if (sector.isBlank() || dropPercentage <= 0 || laps <= 0) return this
    val pricePercent = (NEUTRAL_INDEX_PERCENT - dropPercentage)
        .coerceIn(MIN_SECTOR_DIP_PERCENT, NEUTRAL_INDEX_PERCENT - 1)
    val existing = sectorDips[sector]
    val merged = if (existing != null) {
        SectorDip(
            pricePercent = minOf(existing.pricePercent, pricePercent),
            remainingLaps = maxOf(existing.remainingLaps, laps),
        )
    } else {
        SectorDip(pricePercent = pricePercent, remainingLaps = laps)
    }
    return copy(sectorDips = sectorDips + (sector to merged))
}

fun EconomyIndex.tickSectorDips(): EconomyIndex {
    if (sectorDips.isEmpty()) return this
    val updated = buildMap {
        sectorDips.forEach { (sector, dip) ->
            val nextLaps = dip.remainingLaps - 1
            if (nextLaps > 0) put(sector, dip.copy(remainingLaps = nextLaps))
        }
    }
    return copy(sectorDips = updated)
}

fun EconomyIndex.advanced(settings: InflationSettings): EconomyIndex {
    val nextDips = tickSectorDips().sectorDips
    if (!settings.enabled || settings.periodRatePercent <= 0) {
        return if (nextDips == sectorDips) this else copy(sectorDips = nextDips)
    }
    val salaryRate = settings.periodRatePercent * settings.salaryIndexationPercent / 100
    return EconomyIndex(
        period = period + 1,
        priceIndexPercent = grow(priceIndexPercent, settings.periodRatePercent),
        salaryIndexPercent = grow(salaryIndexPercent, salaryRate),
        sectorDips = nextDips,
    )
}

fun EconomyIndex.indexPrice(amount: Long): Long = applyIndex(amount, priceIndexPercent)

private fun grow(indexPercent: Long, ratePercent: Long): Long {
    if (ratePercent <= 0) return indexPercent
    val grown = ((indexPercent / 100.0) * (100 + ratePercent)).toLong()
    return grown.coerceAtLeast(indexPercent + 1)
}

fun Config.withEconomyIndex(index: EconomyIndex): Config = copy(
    priceIndexPercent = index.priceIndexPercent,
    salaryIndexPercent = index.salaryIndexPercent,
)

data class EconomyLap(val board: Board, val completedPeriod: Boolean)

fun Board.registerStartLap(playerId: String, activePlayerIds: Set<String>): EconomyLap {
    if (!inflation.enabled && economy.sectorDips.isEmpty()) return EconomyLap(this, completedPeriod = false)
    val passed = economyLapPlayerIds + playerId
    val everyoneLapped = activePlayerIds.isNotEmpty() && passed.containsAll(activePlayerIds)
    if (!everyoneLapped) return EconomyLap(copy(economyLapPlayerIds = passed), completedPeriod = false)
    val advanced = advanceEconomy().copy(economyLapPlayerIds = emptySet())
    return EconomyLap(advanced, completedPeriod = advanced.economy != economy)
}

fun Board.advanceEconomy(): Board {
    val advanced = economy.advanced(inflation)
    if (advanced == economy) return this
    val rate = if (inflation.enabled) inflation.periodRatePercent else 0
    return copy(
        economy = advanced,
        loanLimit = raise(loanLimit, rate),
        outerCircleConditions = outerCircleConditions.copy(
            minimumCashFlow = raise(outerCircleConditions.minimumCashFlow, rate),
            minimumAccountBalance = raise(outerCircleConditions.minimumAccountBalance, rate),
        ),
        victoryConditions = victoryConditions.copy(
            minimumAccountBalance = raise(victoryConditions.minimumAccountBalance, rate),
        ),
    )
}

private fun raise(amount: Long, ratePercent: Long): Long {
    if (amount <= 0 || ratePercent <= 0) return amount
    return ((amount / 100.0) * (100 + ratePercent)).toLong()
}
