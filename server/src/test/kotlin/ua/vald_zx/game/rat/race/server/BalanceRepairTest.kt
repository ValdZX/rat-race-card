package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.server.generation.MIN_TOP_EVENT_LAND_SALE_PERCENTAGE
import ua.vald_zx.game.rat.race.server.generation.validate
import ua.vald_zx.game.rat.race.server.generation.withLoanLimitForSmallBusiness
import ua.vald_zx.game.rat.race.server.generation.withProfitableLandSale
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BalanceRepairTest {

    @Test
    fun landThatCanOnlyBeSoldAtALossIsLiftedIntoProfit() {
        val flat = testBalance().copy(eventLandPricePercentages = listOf(70, 85, 100))

        assertFailsWith<IllegalStateException> { flat.validate() }

        val repaired = flat.withProfitableLandSale()

        assertEquals(listOf(120L, 135L, 150L), repaired.eventLandPricePercentages)
        assertTrue(repaired.eventLandPricePercentages.max() >= MIN_TOP_EVENT_LAND_SALE_PERCENTAGE)
        repaired.validate()
    }

    @Test
    fun aProfitableLandBandIsLeftUntouched() {
        val balance = testBalance()

        assertEquals(balance, balance.withProfitableLandSale())
    }

    @Test
    fun aCreditLimitBelowTheFirstBusinessIsRaised() {
        val stingy = testBalance().copy(loanLimit = 500)

        assertFailsWith<IllegalStateException> { stingy.validate() }

        val repaired = stingy.withLoanLimitForSmallBusiness()

        assertTrue(repaired.loanLimit >= repaired.smallBusinessPrices.max())
        repaired.validate()
    }

    @Test
    fun aGenerousCreditLimitIsLeftUntouched() {
        val balance = testBalance()

        assertEquals(balance, balance.withLoanLimitForSmallBusiness())
    }
}
