package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.server.generation.expenseShare
import ua.vald_zx.game.rat.race.server.generation.median
import ua.vald_zx.game.rat.race.server.generation.toBalance
import ua.vald_zx.game.rat.race.server.generation.validate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EconomyFormulaTest {

    @Test
    fun everyDialCombinationProducesAValidEconomy() {
        forEveryDialCombination { dials ->
            testAnchor(dials = dials).toBalance().validate()
        }
    }

    @Test
    fun anyPlausibleSalaryScaleProducesAValidEconomy() {
        listOf(
            listOf(100L, 120, 140, 160, 180, 200, 240, 300, 360, 420),
            listOf(120L, 140, 160, 180, 200, 240, 300, 360, 420, 500),
            (1..12).map { it * 1_000L },
            (1..10).map { it * 12_000L },
        ).forEach { salaries ->
            testAnchor(salaries = salaries).toBalance().validate()
        }
    }

    @Test
    fun businessTiersNeverOverlapAndPayBackSlowerAsTheyGrow() {
        val balance = testBalance()

        assertTrue(balance.smallBusinessPrices.max() < balance.mediumBusinessPrices.min())
        assertTrue(balance.mediumBusinessPrices.max() < balance.bigBusinessPrices.min())
        assertTrue(balance.smallBusinessReturnPercentages.median() > balance.mediumBusinessReturnPercentages.median())
        assertTrue(balance.mediumBusinessReturnPercentages.median() > balance.bigBusinessReturnPercentages.median())
    }

    @Test
    fun theFirstSmallBusinessFitsInsideTheCreditLimit() {
        forEveryDialCombination { dials ->
            val balance = testAnchor(dials = dials).toBalance()

            assertTrue(
                balance.loanLimit >= balance.smallBusinessPrices.max(),
                "ліміт ${balance.loanLimit} не покриває найдорожчий малий бізнес ${balance.smallBusinessPrices.max()}",
            )
        }
    }

    @Test
    fun evenTheHeaviestProfessionKeepsPositiveCashFlow() {
        forEveryDialCombination { dials ->
            val balance = testAnchor(dials = dials).toBalance()
            val poorest = balance.salaries.min()
            val expenses = listOf(
                balance.rentPercentages,
                balance.foodPercentages,
                balance.clothPercentages,
                balance.transportPercentages,
                balance.phonePercentages,
            ).sumOf { poorest.expenseShare(it.max()) }

            assertTrue(poorest > expenses, "$poorest не покриває $expenses при $dials")
        }
    }

    @Test
    fun dialsBendTheEconomyInTheExpectedDirection() {
        val neutral = testBalance()

        val unequal = testAnchor(dials = neutralDials().copy(inequality = EconomyDials.MAX)).toBalance()
        assertTrue(unequal.bigBusinessPrices.max() > neutral.bigBusinessPrices.max())

        val generous = testAnchor(dials = neutralDials().copy(creditAvailability = EconomyDials.MAX)).toBalance()
        assertTrue(generous.loanLimit > neutral.loanLimit)
        assertTrue(generous.loanRate < neutral.loanRate)

        val corrupt = testAnchor(dials = neutralDials().copy(corruption = EconomyDials.MAX)).toBalance()
        assertTrue(corrupt.corruptDeputyPercentage > neutral.corruptDeputyPercentage)
        assertTrue(corrupt.deputyCardPrice < neutral.deputyCardPrice)

        val wild = testAnchor(dials = neutralDials().copy(volatility = EconomyDials.MAX)).toBalance()
        assertTrue(wild.crashSectorDropPercentages.max() > neutral.crashSectorDropPercentages.max())

        val expensive = testAnchor(dials = neutralDials().copy(costOfLiving = EconomyDials.MAX)).toBalance()
        assertTrue(expensive.rentPercentages.max() > neutral.rentPercentages.max())
        assertTrue(expensive.carRecurringCost > neutral.carRecurringCost)
    }

    @Test
    fun theWholeEconomyIsMeasuredInMedianSalaries() {
        val small = testAnchor(salaries = (1..10).map { it * 100L }).toBalance()
        val large = testAnchor(salaries = (1..10).map { it * 10_000L }).toBalance()
        val ratio = large.salaries.median() / small.salaries.median()

        assertEquals(100, ratio)
        assertTrue(large.smallBusinessPrices.min() > small.smallBusinessPrices.min() * ratio / 2)
        assertTrue(large.victoryMinimumAccountBalance > small.victoryMinimumAccountBalance * ratio / 2)
    }

    @Test
    fun theAnchorTravelsWithTheDerivedBalance() {
        val anchor = testAnchor()

        val balance = anchor.toBalance()

        assertEquals(anchor, balance.anchor)
        assertEquals(anchor.currency, balance.currency)
        assertEquals(anchor.shares, balance.shares)
        assertEquals(anchor.salaries, balance.salaries)
    }

    private fun forEveryDialCombination(check: (EconomyDials) -> Unit) {
        val range = EconomyDials.MIN..EconomyDials.MAX
        range.forEach { value ->
            check(
                EconomyDials(
                    inequality = value,
                    creditAvailability = value,
                    corruption = value,
                    volatility = value,
                    costOfLiving = value,
                )
            )
            check(neutralDials().copy(inequality = value))
            check(neutralDials().copy(creditAvailability = value))
            check(neutralDials().copy(corruption = value))
            check(neutralDials().copy(volatility = value))
            check(neutralDials().copy(costOfLiving = value))
        }
    }
}
