package ua.vald_zx.game.rat.race.card.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class DebtTest {
    private val service = MoneyService()

    @Test
    fun anUnpaidRemainderOpensACreditLineAtTheBoardRate() {
        val account = account(cash = 100)

        val result = service.pay(account, 500, PaymentPolicy(loanLimit = 10_000, creditRatePercent = 10))

        val debt = result.account.debts.single()
        assertEquals(DebtKind.CREDIT_LINE, debt.kind)
        assertEquals(400, debt.principal)
        assertEquals(10, debt.ratePercent)
        assertEquals(400, result.account.loan)
    }

    @Test
    fun spendingPastTheLimitStaysOnTheSingleCreditAndReportsTheExcess() {
        val account = account(cash = 0)

        val result = service.pay(account, 1_000, PaymentPolicy(loanLimit = 600, creditRatePercent = 10))

        val credit = result.account.debts.single()
        assertEquals(DebtKind.CREDIT_LINE, credit.kind)
        assertEquals(1_000, credit.principal)
        assertEquals(10, credit.ratePercent)
        assertTrue(result.events.contains(PaymentEvent.LoanLimitExceeded(400)))
    }

    @Test
    fun theSameDebtSizeCostsMoreAtAWorseRate() {
        val cheap = listOf(Debt("a", DebtKind.CREDIT_LINE, 10_000, 10))
        val dear = listOf(Debt("b", DebtKind.CONSUMER, 10_000, 40))

        assertEquals(1_000, cheap.totalInterest())
        assertEquals(4_000, dear.totalInterest())
    }

    @Test
    fun everyLegacyDebtCollapsesIntoOneCredit() {
        val debts = listOf(
            Debt(CREDIT_DEBT_ID, DebtKind.CREDIT_LINE, 20_000, 10),
            Debt("payday", DebtKind.PAYDAY, 5_000, 40),
        )

        val merged = debts.mergedIntoCredit(ratePercent = 10)

        assertEquals(1, merged.size)
        assertEquals(CREDIT_DEBT_ID, merged.single().id)
        assertEquals(25_000, merged.single().principal)
        assertEquals(10, merged.single().ratePercent)
    }

    @Test
    fun avalancheAttacksTheHighestRate() {
        val debts = listOf(
            Debt("big-cheap", DebtKind.MORTGAGE, 100_000, 5),
            Debt("small-dear", DebtKind.CONSUMER, 2_000, 40),
            Debt("mid", DebtKind.CREDIT_LINE, 20_000, 10),
        )

        assertEquals("small-dear", debts.avalancheOrder().first().id)
        assertEquals("big-cheap", debts.avalancheOrder().last().id)
    }

    @Test
    fun avalancheSpendsTheBudgetOnTheDearestDebt() {
        val debts = listOf(
            Debt("small-cheap", DebtKind.CONSUMER, 1_000, 5),
            Debt("big-dear", DebtKind.CREDIT_LINE, 20_000, 40),
        )

        val repaid = debts.repayInOrder(debts.avalancheOrder(), amount = 1_000)

        assertEquals(19_000, repaid.first { it.id == "big-dear" }.principal)
        assertEquals(1_000, repaid.first { it.id == "small-cheap" }.principal)
    }

    @Test
    fun aFullyRepaidDebtDisappearsInsteadOfLingeringAtZero() {
        val debts = listOf(Debt("a", DebtKind.CREDIT_LINE, 500, 10))

        assertEquals(emptyList(), debts.repay("a", 500))
        assertEquals(emptyList(), debts.repay("a", 900))
    }

    @Test
    fun repaymentNeverExceedsWhatThePlayerHas() {
        val account = account(cash = 100, debts = listOf(Debt("a", DebtKind.CREDIT_LINE, 5_000, 10)))

        val repaid = service.repay(account, "a", 5_000)

        assertEquals(0, repaid.cash)
        assertEquals(4_900, repaid.loan)
    }

    @Test
    fun repayingAnUnknownDebtChangesNothing() {
        val account = account(cash = 1_000, debts = listOf(Debt("a", DebtKind.CREDIT_LINE, 500, 10)))

        assertEquals(account, service.repay(account, "missing", 100))
    }

    @Test
    fun legacySavesBecomeASingleCreditLineWithTheOldRate() {
        val player = Player(
            id = "p",
            boardId = "b",
            attrs = PlayerAttributes(color = 0),
            loan = 7_000,
            config = Config(loadRate = 10),
        )

        val debts = player.resolvedDebts()

        assertEquals(1, debts.size)
        assertEquals(DebtKind.CREDIT_LINE, debts.single().kind)
        assertEquals(7_000, debts.single().principal)
        assertEquals(700, player.creditExpenses(), "стара формула loan × rate має дати той самий результат")
    }

    @Test
    fun theLoanTotalStaysInSyncWithTheDebtList() {
        val player = Player(id = "p", boardId = "b", attrs = PlayerAttributes(color = 0))

        val borrowed = player.withFinancialAccount(
            service.pay(
                player.financialAccount(),
                900,
                PaymentPolicy(loanLimit = 500, creditRatePercent = 10),
            ).account,
        )

        assertEquals(borrowed.debts.totalPrincipal(), borrowed.loan)
        assertEquals(900, borrowed.loan)
    }

    @Test
    fun distinctDebtKindsStaySeparateWithTheirOwnRates() {
        val mortgage = service.pay(
            account(cash = 0),
            10_000,
            PaymentPolicy(
                loanLimit = 50_000,
                creditRatePercent = debtRateFor(DebtKind.MORTGAGE, 10),
                debtId = debtIdFor(DebtKind.MORTGAGE),
                debtKind = DebtKind.MORTGAGE,
            ),
        ).account
        val combined = service.pay(
            mortgage,
            2_000,
            PaymentPolicy(
                loanLimit = 50_000,
                creditRatePercent = debtRateFor(DebtKind.CONSUMER, 10),
                debtId = debtIdFor(DebtKind.CONSUMER),
                debtKind = DebtKind.CONSUMER,
            ),
        ).account
        val player = Player(id = "p", boardId = "b", attrs = PlayerAttributes(color = 0))
            .withFinancialAccount(combined)

        val debts = player.resolvedDebts()
        assertEquals(2, debts.size)
        assertEquals(DebtKind.CONSUMER, debts.avalancheOrder().first().kind)
        assertEquals(15, debts.avalancheOrder().first().ratePercent)
        assertEquals(DebtKind.MORTGAGE, debts.avalancheOrder().last().kind)
        assertEquals(5, debts.avalancheOrder().last().ratePercent)
        assertEquals(800, player.creditExpenses())
    }

    @Test
    fun landAndEstateCountTowardPlayerNetWorth() {
        val player = Player(
            id = "p",
            boardId = "b",
            attrs = PlayerAttributes(color = 0),
            cash = 1_000,
            landList = listOf(Land("Field", area = 10, price = 5_000)),
            estateList = listOf(Estate("Loft", price = 12_000)),
        )

        assertEquals(18_000, player.total())
    }

    @Test
    fun bankruptcyRepaysHighestRateDebtsFirstAndPreservesRemainingDebts() {
        val player = Player(
            id = "p",
            boardId = "b",
            attrs = PlayerAttributes(color = 0),
            cash = 0,
            businesses = listOf(Business(BusinessType.SMALL, "Shop", price = 5_000, profit = 500)),
            debts = listOf(
                Debt(MORTGAGE_DEBT_ID, DebtKind.MORTGAGE, principal = 10_000, ratePercent = 5),
                Debt(CONSUMER_DEBT_ID, DebtKind.CONSUMER, principal = 4_000, ratePercent = 15),
            ),
            loan = 14_000,
        )

        val outcome = player.liquidatedForBankruptcy()

        assertEquals(5_000, outcome.liquidatedValue)
        assertEquals(5_000, outcome.repaidDebt)
        assertEquals(9_000, outcome.remainingDebt)
        val remaining = outcome.player.resolvedDebts().single()
        assertEquals(DebtKind.MORTGAGE, remaining.kind)
        assertEquals(5, remaining.ratePercent)
        assertEquals(9_000, remaining.principal)
    }

    private fun account(
        cash: Long = 0,
        deposit: Long = 0,
        debts: List<Debt> = emptyList(),
    ) = FinancialAccount(cash = cash, deposit = deposit, debts = debts, funds = emptyList())
}
