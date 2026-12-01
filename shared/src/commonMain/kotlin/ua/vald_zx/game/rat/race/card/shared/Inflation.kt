package ua.vald_zx.game.rat.race.card.shared

import kotlinx.serialization.Serializable

@Serializable
enum class MacroCyclePhase(
    val businessProfitPercent: Long,
    val assetPricePercent: Long,
    val loanRateDeltaPercent: Long,
) {
    BOOM(businessProfitPercent = 120, assetPricePercent = 110, loanRateDeltaPercent = -2),
    STAGNATION(businessProfitPercent = 100, assetPricePercent = 100, loanRateDeltaPercent = 0),
    RECESSION(businessProfitPercent = 85, assetPricePercent = 80, loanRateDeltaPercent = 3);

    fun next(): MacroCyclePhase = when (this) {
        BOOM -> STAGNATION
        STAGNATION -> RECESSION
        RECESSION -> BOOM
    }
}

@Serializable
data class GlobalEpochEvent(
    val headline: String = "",
    val boostedSector: String,
    val boostPercent: Long = 135,
    val depressedSector: String = "",
    val dipPercent: Long = 80,
    val remainingLaps: Int = DEFAULT_EPOCH_EVENT_LAPS,
)

@Serializable
data class InflationSettings(
    val enabled: Boolean = false,
    val periodRatePercent: Long = 0,
    val salaryIndexationPercent: Long = 50,
    val macroCyclesEnabled: Boolean = false,
    val epochEventsEnabled: Boolean = false,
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
    val macroCycle: MacroCyclePhase = MacroCyclePhase.STAGNATION,
    val activeEpochEvent: GlobalEpochEvent? = null,
) {
    val cumulativeInflationPercent: Long
        get() = priceIndexPercent - NEUTRAL_INDEX_PERCENT

    val salaryLagPercent: Long
        get() = priceIndexPercent - salaryIndexPercent

    fun sectorPricePercent(sector: String): Long {
        val dipFactor = sectorDips[sector]?.pricePercent ?: NEUTRAL_INDEX_PERCENT
        val epochFactor = when (sector) {
            activeEpochEvent?.boostedSector -> activeEpochEvent.boostPercent
            activeEpochEvent?.depressedSector -> activeEpochEvent.dipPercent
            else -> NEUTRAL_INDEX_PERCENT
        }
        return applyIndex(dipFactor, epochFactor).coerceAtLeast(MIN_SECTOR_DIP_PERCENT)
    }
}

const val DEFAULT_CRASH_RECOVERY_LAPS = 2
const val DEFAULT_EPOCH_EVENT_LAPS = 2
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

fun EconomyIndex.tickEpochEvent(): EconomyIndex {
    val current = activeEpochEvent ?: return this
    val nextLaps = current.remainingLaps - 1
    return copy(activeEpochEvent = if (nextLaps > 0) current.copy(remainingLaps = nextLaps) else null)
}

fun EconomyIndex.advanced(settings: InflationSettings): EconomyIndex {
    val nextDips = tickSectorDips().sectorDips
    val nextEpochEvent = tickEpochEvent().activeEpochEvent
    val nextMacro = if (settings.macroCyclesEnabled) macroCycle.next() else macroCycle
    val advancesInflation = settings.enabled && settings.periodRatePercent > 0
    val nextPeriod = if (advancesInflation || settings.macroCyclesEnabled || settings.epochEventsEnabled) {
        period + 1
    } else {
        period
    }
    if (!advancesInflation) {
        val updated = copy(
            period = nextPeriod,
            sectorDips = nextDips,
            macroCycle = nextMacro,
            activeEpochEvent = nextEpochEvent,
        )
        return if (updated == this) this else updated
    }
    val salaryRate = settings.periodRatePercent * settings.salaryIndexationPercent / 100
    return EconomyIndex(
        period = nextPeriod,
        priceIndexPercent = grow(priceIndexPercent, settings.periodRatePercent),
        salaryIndexPercent = grow(salaryIndexPercent, salaryRate),
        sectorDips = nextDips,
        macroCycle = nextMacro,
        activeEpochEvent = nextEpochEvent,
    )
}

fun EconomyIndex.indexPrice(amount: Long): Long = applyIndex(amount, priceIndexPercent)

fun EconomyIndex.indexAssetPrice(amount: Long): Long =
    applyIndex(indexPrice(amount), macroCycle.assetPricePercent)

private fun grow(indexPercent: Long, ratePercent: Long): Long {
    if (ratePercent <= 0) return indexPercent
    val grown = ((indexPercent / 100.0) * (100 + ratePercent)).toLong()
    return grown.coerceAtLeast(indexPercent + 1)
}

fun Config.withEconomyIndex(index: EconomyIndex): Config = copy(
    priceIndexPercent = index.priceIndexPercent,
    salaryIndexPercent = index.salaryIndexPercent,
    businessProfitIndexPercent = applyIndex(index.priceIndexPercent, index.macroCycle.businessProfitPercent),
)

data class EconomyLap(val board: Board, val completedPeriod: Boolean)

fun Board.registerStartLap(playerId: String, activePlayerIds: Set<String>): EconomyLap {
    val tracksLap = inflation.enabled ||
            inflation.macroCyclesEnabled ||
            inflation.epochEventsEnabled ||
            economy.sectorDips.isNotEmpty() ||
            economy.activeEpochEvent != null
    if (!tracksLap) return EconomyLap(this, completedPeriod = false)
    val passed = economyLapPlayerIds + playerId
    val everyoneLapped = activePlayerIds.isNotEmpty() && passed.containsAll(activePlayerIds)
    if (!everyoneLapped) return EconomyLap(copy(economyLapPlayerIds = passed), completedPeriod = false)
    val advanced = advanceEconomy().copy(economyLapPlayerIds = emptySet())
    return EconomyLap(advanced, completedPeriod = advanced.economy != economy)
}

fun Board.nextEpochEvent(period: Long): GlobalEpochEvent? {
    if (!inflation.epochEventsEnabled || period <= 0 || period % 2 != 0L) return null
    val sectors = generatedBalance?.shares
        ?.map { it.sector }
        ?.filter { it.isNotBlank() }
        ?.distinct()
        ?.takeIf { it.isNotEmpty() }
        ?: ShareSectors.all.toList()
    val seedOffset = ((generation.seed xor (period * 31L)) and Long.MAX_VALUE)
    val boosted = sectors[(seedOffset % sectors.size).toInt()]
    val otherSectors = sectors.filterNot { it == boosted }
    val depressed = if (otherSectors.isNotEmpty()) {
        otherSectors[((seedOffset / sectors.size) % otherSectors.size).toInt()]
    } else {
        ""
    }
    val bible = generatedBalance?.anchor?.worldBible.orEmpty().filter { it.isNotBlank() }
    val headline = if (bible.isNotEmpty()) {
        bible[((period / 2 - 1) % bible.size).toInt()]
    } else {
        ""
    }
    return GlobalEpochEvent(
        headline = headline,
        boostedSector = boosted,
        depressedSector = depressed,
    )
}

fun Board.advanceEconomy(): Board {
    val baseAdvanced = economy.advanced(inflation)
    val withEpoch = if (baseAdvanced.activeEpochEvent == null) {
        val triggered = nextEpochEvent(baseAdvanced.period)
        if (triggered != null) baseAdvanced.copy(activeEpochEvent = triggered) else baseAdvanced
    } else {
        baseAdvanced
    }
    if (withEpoch == economy) return this
    val rate = if (inflation.enabled) inflation.periodRatePercent else 0
    return copy(
        economy = withEpoch,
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
