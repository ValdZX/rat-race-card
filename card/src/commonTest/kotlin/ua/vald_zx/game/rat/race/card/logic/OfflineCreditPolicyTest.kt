package ua.vald_zx.game.rat.race.card.logic

import ua.vald_zx.game.rat.race.card.beans.Business
import ua.vald_zx.game.rat.race.card.beans.BusinessType
import ua.vald_zx.game.rat.race.card.shared.PaymentEvent
import ua.vald_zx.game.rat.race.card.shared.PlayerCard
import ua.vald_zx.game.rat.race.card.shared.sharedMoneyService
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class OfflineCreditPolicyTest {

    @Test
    fun offlineCreditHasNoCeiling() {
        val state = state()

        val result = sharedMoneyService.pay(
            account = state.financialAccount(),
            amount = 1_000_000,
            policy = state.offlinePaymentPolicy(useFunds = true),
        )

        assertNull(state.offlinePaymentPolicy(useFunds = true).loanLimit)
        assertTrue(
            result.events.none { it is PaymentEvent.LoanLimitExceeded },
            "офлайн видав попередження про ліміт, якого не задає",
        )
        assertTrue(result.account.loan > 0, "борг не виріс, хоча платіж перевищив усі кошти")
    }

    @Test
    fun offlineNeverStopsAPaymentItCannotAfford() {
        val state = state()

        val paid = state.withFinancialAccount(
            sharedMoneyService.pay(
                account = state.financialAccount(),
                amount = 50_000,
                policy = state.offlinePaymentPolicy(useFunds = true),
            ).account
        )

        assertEquals(0, paid.cash)
        assertEquals(0, paid.deposit)
        assertEquals(48_500, paid.loan, "решта платежу мала піти в борг без стелі")
        assertTrue(paid.total() < 0, "офлайн має дозволяти йти в мінус")
    }

    private fun state() = RatRace2CardState(
        playerCard = PlayerCard(profession = "Engineer", salary = 4_000),
        cash = 1_000,
        deposit = 500,
        business = listOf(Business(BusinessType.WORK, "Engineer", 0, 4_000)),
    )
}
