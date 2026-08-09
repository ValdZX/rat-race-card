package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.BoardLayer
import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.card.shared.GeneratedBalance
import ua.vald_zx.game.rat.race.card.shared.PayerType
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.ShopType
import ua.vald_zx.game.rat.race.server.generation.BoardGenerator
import ua.vald_zx.game.rat.race.server.generation.expenseShare
import ua.vald_zx.game.rat.race.server.generation.median
import ua.vald_zx.game.rat.race.server.generation.toBalance
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * A walk of both tracks by an average player: he buys what the next stage requires, reinvests into the best
 * business he can finance, and starts saving once his income target is met. Expense cards, side jobs, rest
 * and bankruptcy are all played out, because on the inner circle the expense deck is the strongest single
 * force on the board — a model without it reports a game roughly twice as fast as the table sees.
 *
 * Speculation on land, estate and shares is still left out, so the numbers below stay a little pessimistic.
 */
class EconomyPaceTest {

    @Test
    fun anAverageProfessionLeavesTheInnerCircleInsideTheTargetWindow() {
        val pace = simulate(testBalance())

        assertTrue(
            pace.innerTurns in INNER_WINDOW,
            "вихід на зовнішнє коло за ${pace.report}, а ціль — $INNER_WINDOW",
        )
    }

    @Test
    fun theOuterCircleIsWinnableAndTakesAStageOfItsOwn() {
        val pace = simulate(testBalance())

        assertTrue(
            pace.outerTurns in OUTER_WINDOW,
            "зовнішнє коло займає ${pace.report}, а ціль — $OUTER_WINDOW",
        )
    }

    @Test
    fun theWholeGameFitsTheIntendedLength() {
        val pace = simulate(testBalance())

        assertTrue(pace.totalTurns in TOTAL_WINDOW, "уся партія — ${pace.report}, а ціль — $TOTAL_WINDOW")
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
                pace.totalTurns in WIDE_WINDOW,
                "при $dials партія триває ${pace.report}, а прийнятне вікно — $WIDE_WINDOW",
            )
        }
    }

    @Test
    fun thePaceDoesNotDependOnHowBigTheNumbersAre() {
        val cheap = simulate(testAnchor(salaries = (1..10).map { it * 100L }).toBalance())
        val rich = simulate(testAnchor(salaries = (1..10).map { it * 5_000L }).toBalance())

        assertTrue(
            abs(cheap.totalTurns - rich.totalTurns) <= 6,
            "масштаб чисел не має міняти темп: ${cheap.report} проти ${rich.report}",
        )
    }

    private fun simulate(balance: GeneratedBalance): Pace {
        val decks = Decks(balance)
        val player = SimulatedPlayer(balance, decks)
        val inner = walk(BoardLayer.INNER.places, player, decks) { it.canLeaveTheInnerCircle() }
        if (inner == null) return Pace(TURN_LIMIT, TURN_LIMIT, player, balance)
        player.enterOuterCircle()
        val outer = walk(BoardLayer.OUTER.places, player, decks) { it.hasWon() }
        return Pace(inner, outer ?: TURN_LIMIT, player, balance)
    }

    private fun walk(
        track: List<PlaceType>,
        player: SimulatedPlayer,
        decks: Decks,
        done: (SimulatedPlayer) -> Boolean,
    ): Int? {
        var position = 0
        var draw = 0
        for (turn in 1..TURN_LIMIT) {
            if (player.restTurns > 0) {
                player.restTurns--
                continue
            }
            repeat(DICE[draw++ % DICE.size]) {
                position = (position + 1) % track.size
                if (track[position] == PlaceType.Salary) player.payday()
            }
            when (val place = track[position]) {
                PlaceType.Business -> player.considerBusiness(decks::affordableBusiness)
                PlaceType.BigBusiness -> player.considerBusiness(decks::affordableBigBusiness)
                PlaceType.Shopping -> player.buyRequiredAsset()
                PlaceType.Expenses -> player.payExpense(decks.nextExpense())
                PlaceType.Chance -> player.takeSideJob(decks.nextSideJob())
                PlaceType.Rest -> player.restTurns = balanceOf(player).restTurnCount.toInt()
                PlaceType.Bankruptcy -> player.loseABusiness()
                is PlaceType.Desire -> player.buyDream()
                else -> Unit
            }
            if (done(player)) return turn
        }
        return null
    }

    private fun balanceOf(player: SimulatedPlayer): GeneratedBalance = player.balance

    private class Pace(
        val innerTurns: Int,
        val outerTurns: Int,
        player: SimulatedPlayer,
        balance: GeneratedBalance,
    ) {
        val totalTurns = innerTurns + outerTurns
        val report: String = "внутрішнє $innerTurns + зовнішнє $outerTurns = $totalTurns ходів; " +
                "кешфлов ${player.report(player.cashFlow())}/${player.report(balance.outerCircleMinimumCashFlow)}, " +
                "рахунок ${player.report(player.cash)}/${player.report(balance.victoryMinimumAccountBalance)}, " +
                "бізнеси ${player.report(player.businessProfit)}, кредит ${player.report(player.loan)}"
    }

    private class Decks(balance: GeneratedBalance) {
        private val generated = BoardGenerator(
            BoardGeneration(enabled = true, theme = "тест", seed = 42),
            balance,
        ).generate(BoardCardType.entries.associateWith { DECK_SIZE })

        private val small = businesses<BoardCard.SmallBusiness>(BoardCardType.SmallBusiness) { it.price to it.profit }
        private val medium = businesses<BoardCard.MediumBusiness>(BoardCardType.MediumBusiness) { it.price to it.profit }
        private val big = businesses<BoardCard.BigBusiness>(BoardCardType.BigBusiness) { it.price to it.profit }
        private val shopping = generated.getValue(BoardCardType.Shopping).values
            .filterIsInstance<BoardCard.Shopping>()
        private val expenses = generated.getValue(BoardCardType.Expenses).values
            .filterIsInstance<BoardCard.Expenses>()
        private val sideJobs = generated.getValue(BoardCardType.Chance).values
        private var expenseDraw = 0
        private var chanceDraw = 0

        private inline fun <reified T : BoardCard> businesses(
            type: BoardCardType,
            crossinline offer: (T) -> Pair<Long, Long>,
        ) = generated.getValue(type).values.filterIsInstance<T>().map(offer)

        fun affordableBusiness(budget: Long): Pair<Long, Long>? =
            (medium + small).filter { it.first <= budget }.maxByOrNull { it.second }

        fun affordableBigBusiness(budget: Long): Pair<Long, Long>? =
            big.filter { it.first <= budget }.maxByOrNull { it.second }

        fun cheapest(type: ShopType): Long = shopping.filter { it.shopType == type }.minOf { it.price }

        fun nextExpense(): BoardCard.Expenses = expenses[expenseDraw++ % expenses.size]

        /** Only side jobs pay out immediately; the rest of the chance deck is an offer the model declines. */
        fun nextSideJob(): Long =
            (sideJobs.elementAt(chanceDraw++ % sideJobs.size) as? BoardCard.Chance.RandomJob)?.profit ?: 0
    }

    private class SimulatedPlayer(val balance: GeneratedBalance, private val decks: Decks) {
        private val unit = balance.salaries.median()
        private val salary = unit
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
        var restTurns = 0
        private val businesses = mutableListOf<Long>()
        private var assetUpkeep = 0L
        private var hasCar = false
        private var hasApartment = false
        private var hasHouse = false
        private var hasPlane = false
        private var hasDream = false
        private var onOuterCircle = false

        fun report(amount: Long): String = "%.1fU".format(amount.toDouble() / unit)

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

        fun enterOuterCircle() {
            onOuterCircle = true
        }

        fun considerBusiness(offer: (Long) -> Pair<Long, Long>?) {
            if (!hasCar || !hasApartment) return
            if (cashFlow() >= incomeTarget()) return
            val (price, profit) = offer(spendable()) ?: return
            if (profit <= price * balance.loanRate / 100) return
            pay(price)
            businesses += profit
            businessProfit += profit
        }

        fun buyRequiredAsset() {
            val next = when {
                !hasCar -> ShopType.AUTO to { assetUpkeep += balance.carRecurringCost; hasCar = true }
                !hasApartment -> ShopType.APARTMENT to { assetUpkeep += balance.apartmentRecurringCost; hasApartment = true }
                !onOuterCircle || !engineIsBuilt() -> return
                !hasHouse -> ShopType.HOUSE to { assetUpkeep += balance.houseRecurringCost; hasHouse = true }
                !hasPlane -> ShopType.FLY to { assetUpkeep += balance.planeRecurringCost; hasPlane = true }
                else -> return
            }
            val price = decks.cheapest(next.first)
            if (price > spendable()) return
            pay(price)
            next.second()
        }

        fun buyDream() {
            if (!onOuterCircle || !engineIsBuilt() || hasDream || balance.dreamMinPrice > spendable()) return
            pay(balance.dreamMinPrice)
            hasDream = true
        }

        fun payExpense(card: BoardCard.Expenses) {
            if (!mustPay(card.payer)) return
            pay(card.price)
        }

        fun takeSideJob(profit: Long) {
            cash += profit
        }

        fun loseABusiness() {
            val lost = businesses.minOrNull() ?: return
            businesses.remove(lost)
            businessProfit -= lost
        }

        fun canLeaveTheInnerCircle(): Boolean =
            hasCar &&
                    hasApartment &&
                    cashFlow() >= balance.outerCircleMinimumCashFlow &&
                    cash >= balance.outerCircleMinimumAccountBalance

        fun hasWon(): Boolean =
            hasHouse && hasPlane && hasDream && cash >= balance.victoryMinimumAccountBalance

        /**
         * The inner circle is a race to the exit income; the outer one is a race to a fortune, so the player
         * keeps growing his engine well past the exit bar before he starts buying trophies.
         */
        private fun incomeTarget(): Long = balance.outerCircleMinimumCashFlow *
                if (onOuterCircle) OUTER_INCOME_MULTIPLIER else 1

        private fun engineIsBuilt(): Boolean = cashFlow() >= incomeTarget()

        private fun mustPay(payer: PayerType): Boolean = when (payer) {
            PayerType.ALL -> true
            PayerType.MEN -> true
            PayerType.FREE_W_OR_MARRIED_M -> false
            PayerType.MARRIED_M -> false
            PayerType.PARENT -> false
            PayerType.AUTO_OWNER -> hasCar
            PayerType.APARTMENT_OWNER -> hasApartment
            PayerType.APARTMENT_OR_HOUSE_OWNER -> hasApartment || hasHouse
            PayerType.ANIMAL_OWNER -> false
        }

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
        val INNER_WINDOW = 25..45
        val OUTER_WINDOW = 25..55
        val TOTAL_WINDOW = 55..95
        val WIDE_WINDOW = 40..140
        const val OUTER_INCOME_MULTIPLIER = 2
    }
}
