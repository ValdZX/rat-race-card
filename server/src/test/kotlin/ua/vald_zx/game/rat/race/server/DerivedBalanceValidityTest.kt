package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.server.generation.BIG_BUSINESS_MIN_UNITS
import ua.vald_zx.game.rat.race.server.generation.MAX_CRASH_DROP
import ua.vald_zx.game.rat.race.server.generation.MEDIUM_BUSINESS_MIN_UNITS
import ua.vald_zx.game.rat.race.server.generation.toBalance
import ua.vald_zx.game.rat.race.server.generation.validate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val MIN_CRASH_BAND_SPREAD = 14L
private const val MIN_SWEPT_MEDIAN = 300L
private const val MAX_SWEPT_MEDIAN = 70_000L
private const val MEDIAN_SWEEP_STEP = 251L

private fun salariesAround(median: Long): List<Long> {
    val step = (median / 10).coerceAtLeast(1)
    return (-6..6).map { offset -> median + offset * step }
}

class DerivedBalanceValidityTest {

    @Test
    fun everyDifficultyDerivesABalanceThatPassesValidation() {
        GameDifficulty.entries.forEach { difficulty ->
            runCatching { testAnchor().toBalance(difficulty).validate() }
                .onFailure { throw AssertionError("$difficulty: ${it.message}", it) }
        }
    }

    @Test
    fun everySalaryScaleDerivesABalanceThatPassesValidation() {
        val levels = listOf(EconomyDials.MIN, EconomyDials.NEUTRAL, EconomyDials.MAX)
        (MIN_SWEPT_MEDIAN..MAX_SWEPT_MEDIAN step MEDIAN_SWEEP_STEP).forEach { median ->
            GameDifficulty.entries.forEach { difficulty ->
                levels.forEach { level ->
                    val dials = EconomyDials(level, level, level, level, level)
                    val anchor = testAnchor(salaries = salariesAround(median), dials = dials)
                    runCatching { anchor.toBalance(difficulty).validate() }.onFailure {
                        throw AssertionError(
                            "$difficulty on median salary $median with every dial at $level: ${it.message}",
                            it,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun aTierFloorNeverRoundsBelowItsOwnDefinition() {
        (MIN_SWEPT_MEDIAN..MAX_SWEPT_MEDIAN step MEDIAN_SWEEP_STEP).forEach { median ->
            val balance = testAnchor(salaries = salariesAround(median)).toBalance(GameDifficulty.STANDARD)

            assertTrue(
                balance.mediumBusinessPrices.min() >= median * MEDIUM_BUSINESS_MIN_UNITS,
                "median $median: medium starts at ${balance.mediumBusinessPrices.min()}",
            )
            assertTrue(
                balance.bigBusinessPrices.min() >= median * BIG_BUSINESS_MIN_UNITS,
                "median $median: big starts at ${balance.bigBusinessPrices.min()}",
            )
        }
    }

    @Test
    fun theCrashBandKeepsItsSpreadInsteadOfPilingUpOnTheCap() {
        GameDifficulty.entries.forEach { difficulty ->
            (EconomyDials.MIN..EconomyDials.MAX).forEach { volatility ->
                val dials = neutralDials().copy(volatility = volatility)
                val band = testAnchor(dials = dials).toBalance(difficulty).crashSectorDropPercentages
                val where = "$difficulty at volatility $volatility: $band"

                assertTrue(band.max() < MAX_CRASH_DROP, "$where reaches the cap $MAX_CRASH_DROP")
                assertTrue(band.max() - band.min() >= MIN_CRASH_BAND_SPREAD, "$where is squeezed")
            }
        }
    }

    @Test
    fun aHarsherModeNeverCrashesSofterThanAMilderOne() {
        (EconomyDials.MIN..EconomyDials.MAX).forEach { volatility ->
            val dials = neutralDials().copy(volatility = volatility)
            val bands = GameDifficulty.entries.map {
                testAnchor(dials = dials).toBalance(it).crashSectorDropPercentages.max()
            }

            assertEquals(bands.sorted(), bands, "volatility $volatility: $bands")
        }
    }

    @Test
    fun everyDialExtremeDerivesABalanceThatPassesValidation() {
        val extremes = listOf(EconomyDials.MIN, EconomyDials.NEUTRAL, EconomyDials.MAX)
        GameDifficulty.entries.forEach { difficulty ->
            extremes.forEach { level ->
                val dials = EconomyDials(level, level, level, level, level)
                runCatching { testAnchor(dials = dials).toBalance(difficulty).validate() }
                    .onFailure { throw AssertionError("$difficulty with every dial at $level: ${it.message}", it) }
            }
        }
    }
}
