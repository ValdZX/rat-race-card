package ua.vald_zx.game.rat.race.card.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BankruptcyTest {

    @Test
    fun aDebtWithinTheLimitIsNotBankruptcy() {
        assertFalse(player(loan = 5_000).isOverLoanLimit(loanLimit = 5_000))
        assertTrue(player(loan = 5_001).isOverLoanLimit(loanLimit = 5_000))
    }

    @Test
    fun bankruptcySellsEverythingAndLeavesTheSurplusAsCash() {
        val bankrupt = player(
            loan = 40_000,
            cash = 1_000,
            deposit = 2_000,
            funds = listOf(Fund(rate = 10, amount = 3_000)),
            businesses = listOf(
                Business(BusinessType.WORK, "Робота", 0, 5_000),
                Business(BusinessType.SMALL, "Кіоск", 30_000, 900),
            ),
            landList = listOf(Land("Ділянка", area = 10, price = 20_000)),
        )

        val outcome = bankrupt.liquidatedForBankruptcy()

        assertEquals(50_000, outcome.liquidatedValue, "продаються всі активи, крім роботи")
        assertEquals(40_000, outcome.repaidDebt)
        assertEquals(0, outcome.remainingDebt)
        assertEquals(16_000, outcome.player.cash, "решта після погашення лишається готівкою")
        assertEquals(emptyList(), outcome.player.debts)
        assertEquals(0, outcome.player.loan)
        assertEquals(listOf(BusinessType.WORK), outcome.player.businesses.map { it.type })
        assertEquals(emptyList(), outcome.player.landList)
        assertEquals(emptyList(), outcome.player.funds)
        assertEquals(0, outcome.player.deposit)
    }

    @Test
    fun whatLiquidationCannotCoverStaysAsASingleCredit() {
        val bankrupt = player(loan = 40_000, cash = 1_000)

        val outcome = bankrupt.liquidatedForBankruptcy()

        assertEquals(39_000, outcome.remainingDebt)
        assertEquals(1_000, outcome.repaidDebt)
        assertEquals(0, outcome.player.cash)
        assertEquals(39_000, outcome.player.loan)
        assertEquals(CREDIT_DEBT_ID, outcome.player.debts.single().id)
    }

    @Test
    fun aSolventPlayerIsNeverLiquidated() {
        val solvent = player(cash = 5_000)

        val outcome = solvent.liquidatedForBankruptcy()

        assertEquals(solvent, outcome.player)
        assertEquals(0, outcome.liquidatedValue)
    }

    private fun player(
        cash: Long = 0,
        deposit: Long = 0,
        loan: Long = 0,
        funds: List<Fund> = emptyList(),
        businesses: List<Business> = emptyList(),
        landList: List<Land> = emptyList(),
    ) = Player(
        id = "p",
        boardId = "b",
        attrs = PlayerAttributes(color = 0),
        cash = cash,
        deposit = deposit,
        loan = loan,
        funds = funds,
        businesses = businesses,
        landList = landList,
        config = Config(loadRate = 10),
    )
}
