package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.BoardLayer
import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.card.shared.GeneratedBalance
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.ShopType
import ua.vald_zx.game.rat.race.server.generation.BoardGenerator
import ua.vald_zx.game.rat.race.server.generation.expenseShare
import ua.vald_zx.game.rat.race.server.generation.median
import ua.vald_zx.game.rat.race.server.generation.toBalance
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A coarse walk of the inner track by an average player who buys what the outer circle requires,
 * reinvests into the best business he can finance, and starts saving once his income target is met.
 *
 * Card swings are left out on both sides: no chance payouts, market speculation or funds, but also no
 * expense cards, crashes or forced sales. It is the only check that the derived economy adds up to a
 * game of the intended length.
 */
class EconomyPaceTest {

    @Test
    fun anAverageProfessionLeavesTheInnerCircleInsideTheTargetWindow() {
        val pace = simulate(testBalance())

        assertTrue(
            pace.turns in TARGET_WINDOW,
            "середній гравець виходить на зовнішнє коло за ${pace.report}, а ціль — $TARGET_WINDOW",
        )
    }

    @Test
    fun noDialSettingMakesTheGameUnwinnableOrTrivial() {
        val outcomes = (EconomyDials.MIN..EconomyDials.MAX).flatMap { value ->
            listOf(
                neutralDials().copy(inequality = value),
                neutralDials().copy(creditAvailability = value),
                neutralDials().copy(corruption = value),
                neutralDials().copy(volatility = value),
                neutralDials().copy(costOfLiving = value),
            )
        }.map { dials -> dials to simulate(testAnchor(dials = dials).toBalance()) }

        outcomes.forEach { (dials, pace) ->
            assertTrue(
                pace.turns in WIDE_WINDOW,
                "при $dials гра триває ${pace.report}, а прийнятне вікно — $WIDE_WINDOW",
            )
        }
    }

    @Test
    fun thePaceDoesNotDependOnHowBigTheNumbersAre() {
        val cheap = simulate(testAnchor(salaries = (1..10).map { it * 100L }).toBalance())
        val rich = simulate(testAnchor(salaries = (1..10).map { it * 5_000L }).toBalance())

        assertTrue(
            kotlin.math.abs(cheap.turns - rich.turns) <= 4,
            "масштаб чисел не має міняти темп: ${cheap.report} проти ${rich.report}",
        )
    }

    private fun simulate(balance: GeneratedBalance): Pace {
        val world = BoardGeneration(enabled = true, theme = "тест", seed = 42)
        val decks = BoardGenerator(world, balance).generate(
            mapOf(
                BoardCardType.SmallBusiness to DECK_SIZE,
                BoardCardType.MediumBusiness to DECK_SIZE,
                BoardCardType.BigBusiness to DECK_SIZE,
                BoardCardType.Shopping to DECK_SIZE,
            ),
        )
        val offers = BusinessOffers(decks)
        val track = BoardLayer.INNER.places
        val player = SimulatedPlayer(balance)
        var position = 0
        var draw = 0

        for (turn in 1..TURN_LIMIT) {
            repeat(DICE[draw++ % DICE.size]) {
                position = (position + 1) % track.size
                if (track[position] == PlaceType.Salary) player.payday()
            }
            when (track[position]) {
                PlaceType.Business -> player.considerBusiness(offers::affordableBusiness)
                PlaceType.BigBusiness -> player.considerBusiness(offers::affordableBigBusiness)
                PlaceType.Shopping -> player.buyRequiredAsset(offers)
                else -> Unit
            }
            if (player.canLeaveTheInnerCircle()) return Pace(turn, player, balance)
        }
        return Pace(TURN_LIMIT, player, balance)
    }

    private class Pace(val turns: Int, player: SimulatedPlayer, balance: GeneratedBalance) {
        val report: String = "$turns ходів, кешфлов ${player.cashFlow()}/${balance.outerCircleMinimumCashFlow}, " +
                "рахунок ${player.cash}/${balance.outerCircleMinimumAccountBalance}, " +
                "бізнеси ${player.businessProfit}, кредит ${player.loan}"
    }

    private class BusinessOffers(decks: Map<BoardCardType, Map<Int, BoardCard>>) {
        private val small = decks.getValue(BoardCardType.SmallBusiness).values
            .filterIsInstance<BoardCard.SmallBusiness>()
            .map { it.price to it.profit }
        private val medium = decks.getValue(BoardCardType.MediumBusiness).values
            .filterIsInstance<BoardCard.MediumBusiness>()
            .map { it.price to it.profit }
        private val big = decks.getValue(BoardCardType.BigBusiness).values
            .filterIsInstance<BoardCard.BigBusiness>()
            .map { it.price to it.profit }
        val shopping = decks.getValue(BoardCardType.Shopping).values.filterIsInstance<BoardCard.Shopping>()

        fun affordableBusiness(budget: Long): Pair<Long, Long>? =
            (medium + small).filter { it.first <= budget }.maxByOrNull { it.second }

        fun affordableBigBusiness(budget: Long): Pair<Long, Long>? =
            big.filter { it.first <= budget }.maxByOrNull { it.second }

        @Suppress("unused")

        fun cheapest(type: ShopType): Long? =
            shopping.filter { it.shopType == type }.minOfOrNull { it.price }
    }

    private class SimulatedPlayer(private val balance: GeneratedBalance) {
        private val salary = balance.salaries.median()
        private val livingExpenses = listOf(
            balance.rentPercentages,
            balance.foodPercentages,
            balance.clothPercentages,
            balance.transportPercentages,
            balance.phonePercentages,
        ).sumOf { salary.expenseShare(it.median()) }

        var cash = 0L
            private set
        var loan = 0L
            private set
        var businessProfit = 0L
            private set
        private var assetUpkeep = 0L
        private var hasCar = false
        private var hasApartment = false

        fun cashFlow(): Long =
            salary + businessProfit - livingExpenses - assetUpkeep - loan * balance.loanRate / 100

        fun spendable(): Long = cash + (balance.loanLimit - loan).coerceAtLeast(0)

        fun payday() {
            cash += cashFlow()
            if (cash < 0) {
                loan -= cash
                cash = 0
            }
        }

        /** Assets required to leave come first, and once the income target is met the player starts saving. */
        fun considerBusiness(offer: (Long) -> Pair<Long, Long>?) {
            if (!hasCar || !hasApartment) return
            if (cashFlow() >= balance.outerCircleMinimumCashFlow) return
            val (price, profit) = offer(spendable()) ?: return
            if (profit <= price * balance.loanRate / 100) return
            pay(price)
            businessProfit += profit
        }

        fun buyRequiredAsset(offers: BusinessOffers) {
            if (!hasCar) {
                val price = offers.cheapest(ShopType.AUTO) ?: return
                if (price > spendable()) return
                pay(price)
                assetUpkeep += balance.carRecurringCost
                hasCar = true
                return
            }
            if (!hasApartment) {
                val price = offers.cheapest(ShopType.APARTMENT) ?: return
                if (price > spendable()) return
                pay(price)
                assetUpkeep += balance.apartmentRecurringCost
                hasApartment = true
            }
        }

        fun canLeaveTheInnerCircle(): Boolean =
            hasCar &&
                    hasApartment &&
                    cashFlow() >= balance.outerCircleMinimumCashFlow &&
                    cash >= balance.outerCircleMinimumAccountBalance

        private fun pay(price: Long) {
            val fromCash = minOf(cash, price)
            cash -= fromCash
            loan += price - fromCash
        }
    }

    private companion object {
        const val DECK_SIZE = 24
        const val TURN_LIMIT = 400
        val DICE = listOf(3, 4, 2, 5, 3, 4, 6, 1)
        val TARGET_WINDOW = 25..35
        val WIDE_WINDOW = 18..70
    }
}
