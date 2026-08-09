package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.server.generation.MAX_CRASH_DROP
import ua.vald_zx.game.rat.race.server.generation.toBalance
import ua.vald_zx.game.rat.race.server.generation.validate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private const val MIN_CRASH_BAND_SPREAD = 14L

class DerivedBalanceValidityTest {

    @Test
    fun everyDifficultyDerivesABalanceThatPassesValidation() {
        GameDifficulty.entries.forEach { difficulty ->
            runCatching { testAnchor().toBalance(difficulty).validate() }
                .onFailure { throw AssertionError("$difficulty: ${it.message}", it) }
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
