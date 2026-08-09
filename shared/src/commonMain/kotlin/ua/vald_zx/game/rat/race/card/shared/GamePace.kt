package ua.vald_zx.game.rat.race.card.shared

import kotlin.random.Random
import kotlinx.serialization.Serializable

@Serializable
data class GamePaceEstimate(
    val innerTurns: Int = 0,
    val outerTurns: Int = 0,
) {
    val totalTurns: Int get() = innerTurns + outerTurns

    val isKnown: Boolean get() = totalTurns > 0

    /** Table time, not player time: every player takes a turn before the first one moves again. */
    fun minutesFor(players: Int): Int =
        (totalTurns.toLong() * players.coerceAtLeast(1) * SECONDS_PER_TURN / 60).toInt()

    companion object {
        const val SECONDS_PER_TURN = 15L
        const val UNREACHABLE = 400
    }
}

/**
 * Walks both rings with an average profession to find out how long the table will sit.
 *
 * The model plays the cards that decide the pace — salary, expenses, businesses, side jobs, rest and
 * bankruptcy — and leaves out speculation on land, estate and shares, so it errs on the slow side.
 */
fun estimateGamePace(
    balance: GeneratedBalance,
    tracks: List<TrackDefinition>,
    decks: Map<BoardCardType, Map<Int, BoardCard>>,
): GamePaceEstimate {
    val inner = tracks.firstOrNull { it.id == CoreTrackIds.Inner } ?: return GamePaceEstimate()
    val outer = tracks.firstOrNull { it.id == CoreTrackIds.Outer } ?: return GamePaceEstimate()
    val runs = (0 until PACE_RUNS).map { run ->
        oneGame(balance, decks, inner.cells.map(CellInstance::toPlaceType), outer.cells.map(CellInstance::toPlaceType), run)
    }
    return GamePaceEstimate(
        innerTurns = runs.map { it.innerTurns }.middleValue(),
        outerTurns = runs.map { it.outerTurns }.middleValue(),
    )
}

private fun oneGame(
    balance: GeneratedBalance,
    decks: Map<BoardCardType, Map<Int, BoardCard>>,
    innerTrack: List<PlaceType>,
    outerTrack: List<PlaceType>,
    run: Int,
): GamePaceEstimate {
    val offers = PaceOffers(balance, decks)
    val player = PacePlayer(balance, offers)
    val dice = Random(PACE_SEED + run)
    val innerTurns = walk(innerTrack, player, offers, dice) { it.canLeaveTheInnerCircle() }
        ?: return GamePaceEstimate(GamePaceEstimate.UNREACHABLE, GamePaceEstimate.UNREACHABLE)
    player.enterOuterCircle()
    val outerTurns = walk(outerTrack, player, offers, dice) { it.hasWon() }
    return GamePaceEstimate(innerTurns, outerTurns ?: GamePaceEstimate.UNREACHABLE)
}

/**
 * The dice are rolled rather than averaged: a fixed step pattern walks a lattice of the ring and can
 * miss whole kinds of cell, which turns a ring size into a verdict on the balance.
 */
private fun walk(
    track: List<PlaceType>,
    player: PacePlayer,
    offers: PaceOffers,
    dice: Random,
    done: (PacePlayer) -> Boolean,
): Int? {
    if (track.isEmpty()) return null
    var position = 0
    for (turn in 1..GamePaceEstimate.UNREACHABLE) {
        if (player.restTurns > 0) {
            player.restTurns--
            continue
        }
        repeat(dice.nextInt(1, DICE_SIDES + 1)) {
            position = (position + 1) % track.size
            if (track[position] == PlaceType.Salary) player.payday()
        }
        when (track[position]) {
            PlaceType.Business -> player.considerBusiness(offers::affordableBusiness)
            PlaceType.BigBusiness -> player.considerBusiness(offers::affordableBigBusiness)
            PlaceType.Shopping -> player.buyRequiredAsset()
            PlaceType.Expenses -> player.payExpense(offers.nextExpense())
            PlaceType.Chance -> player.takeSideJob(offers.nextSideJob())
            PlaceType.Rest -> player.restTurns = player.restTurnCount
            PlaceType.Bankruptcy -> player.loseABusiness()
            is PlaceType.Desire -> player.buyDream()
            else -> Unit
        }
        if (done(player)) return turn
    }
    return null
}

private class PaceOffers(
    private val balance: GeneratedBalance,
    decks: Map<BoardCardType, Map<Int, BoardCard>>,
) {
    private val small = decks.offers<BoardCard.SmallBusiness>(BoardCardType.SmallBusiness) { it.price to it.profit }
    private val medium = decks.offers<BoardCard.MediumBusiness>(BoardCardType.MediumBusiness) { it.price to it.profit }
    private val big = decks.offers<BoardCard.BigBusiness>(BoardCardType.BigBusiness) { it.price to it.profit }
    private val shopping = decks[BoardCardType.Shopping]?.values?.filterIsInstance<BoardCard.Shopping>().orEmpty()
    private val expenses = decks[BoardCardType.Expenses]?.values?.filterIsInstance<BoardCard.Expenses>().orEmpty()
    private val chance = decks[BoardCardType.Chance]?.values.orEmpty().toList()
    private var expenseDraw = 0
    private var chanceDraw = 0

    fun affordableBusiness(budget: Long): Pair<Long, Long>? =
        (medium + small).filter { it.first <= budget }.maxByOrNull { it.second }

    fun affordableBigBusiness(budget: Long): Pair<Long, Long>? =
        big.filter { it.first <= budget }.maxByOrNull { it.second }

    fun cheapest(type: ShopType): Long? = shopping
        .filter { it.shopType == type }
        .minOfOrNull { it.price }
        ?: balance.shoppingPrices[type]?.minOrNull()

    fun nextExpense(): Long {
        if (expenses.isEmpty()) return balance.expensePrices.median()
        val card = expenses[expenseDraw++ % expenses.size]
        return if (card.payer.hitsAnAverageOwner()) card.price else 0
    }

    fun nextSideJob(): Long {
        if (chance.isEmpty()) return 0
        return (chance[chanceDraw++ % chance.size] as? BoardCard.Chance.RandomJob)?.profit ?: 0
    }
}

private inline fun <reified T : BoardCard> Map<BoardCardType, Map<Int, BoardCard>>.offers(
    type: BoardCardType,
    crossinline offer: (T) -> Pair<Long, Long>,
): List<Pair<Long, Long>> = this[type]?.values?.filterIsInstance<T>()?.map(offer).orEmpty()

private class PacePlayer(private val balance: GeneratedBalance, private val offers: PaceOffers) {
    private val salary = balance.salaries.median()
    private val livingExpenses = listOf(
        balance.rentPercentages,
        balance.foodPercentages,
        balance.clothPercentages,
        balance.transportPercentages,
        balance.phonePercentages,
    ).sumOf { salary.paceExpenseShare(it.median()) }

    val restTurnCount = balance.restTurnCount.toInt()
    var restTurns = 0
    private var cash = 0L
    private var loan = 0L
    private var businessProfit = 0L
    private val businesses = mutableListOf<Investment>()
    private var assetUpkeep = 0L
    private var hasCar = false
    private var hasApartment = false
    private var hasHouse = false
    private var hasPlane = false
    private var hasDream = false
    private var onOuterCircle = false

    fun cashFlow(): Long =
        salary + businessProfit - livingExpenses - assetUpkeep - loan * balance.loanRate / 100

    fun payday() {
        cash += cashFlow()
        if (cash < 0) {
            loan -= cash
            cash = 0
        }
        repayToFreeCredit()
        settleBankruptcy()
    }

    /**
     * A business always returns more than the loan costs, so the player borrows to the hilt — and then the
     * exhausted limit is what stops him, not the money. Cash then goes to repayment to unlock the next deal.
     */
    private fun repayToFreeCredit() {
        if (loan < balance.loanLimit || cash <= 0) return
        val repaid = minOf(cash / 2, loan)
        cash -= repaid
        loan -= repaid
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
        businesses += Investment(price, profit)
        businessProfit += profit
    }

    fun buyRequiredAsset() {
        val purchase = when {
            !hasCar -> ShopType.AUTO
            !hasApartment -> ShopType.APARTMENT
            !onOuterCircle || !engineIsBuilt() -> return
            !hasHouse -> ShopType.HOUSE
            !hasPlane -> ShopType.FLY
            else -> return
        }
        val price = offers.cheapest(purchase) ?: return
        if (price > spendable()) return
        pay(price)
        when (purchase) {
            ShopType.AUTO -> {
                assetUpkeep += balance.carRecurringCost
                hasCar = true
            }

            ShopType.APARTMENT -> {
                assetUpkeep += balance.apartmentRecurringCost
                hasApartment = true
            }

            ShopType.HOUSE -> {
                assetUpkeep += balance.houseRecurringCost
                hasHouse = true
            }

            else -> {
                assetUpkeep += balance.planeRecurringCost
                hasPlane = true
            }
        }
    }

    fun buyDream() {
        if (!onOuterCircle || !engineIsBuilt() || hasDream || balance.dreamMinPrice > spendable()) return
        pay(balance.dreamMinPrice)
        hasDream = true
    }

    fun payExpense(price: Long) {
        if (price > 0) pay(price)
    }

    fun takeSideJob(profit: Long) {
        cash += profit
    }

    fun loseABusiness() {
        val lost = businesses.minByOrNull { it.profit } ?: return
        businesses.remove(lost)
        businessProfit -= lost.profit
    }

    /**
     * The board's own rule: a debt past the limit liquidates everything the player owns to repay it.
     * Without it the model spirals for ever instead of losing once and starting again.
     */
    private fun settleBankruptcy() {
        if (loan <= balance.loanLimit) return
        val available = businesses.sumOf { it.price } + cash
        val repaid = minOf(loan, available)
        businesses.clear()
        businessProfit = 0
        cash = available - repaid
        loan -= repaid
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
     * keeps growing his engine past the exit bar before he starts buying trophies.
     */
    private fun incomeTarget(): Long = balance.outerCircleMinimumCashFlow *
            if (onOuterCircle) OUTER_INCOME_MULTIPLIER else 1

    private fun engineIsBuilt(): Boolean = cashFlow() >= incomeTarget()

    /**
     * Discretionary buying stops short of the credit ceiling. A player who spends his last unit of credit
     * cannot replace a business he loses, and one bankruptcy cell then ends his game for good.
     */
    private fun spendable(): Long =
        cash + (balance.loanLimit - balance.loanLimit / CREDIT_RESERVE_DIVISOR - loan).coerceAtLeast(0)

    private fun pay(price: Long) {
        val fromCash = minOf(cash, price)
        cash -= fromCash
        loan += price - fromCash
        settleBankruptcy()
    }

    private class Investment(val price: Long, val profit: Long)
}

/** The average player owns a car and a flat, is a man, unmarried and childless. */
private fun PayerType.hitsAnAverageOwner(): Boolean = when (this) {
    PayerType.ALL, PayerType.MEN, PayerType.AUTO_OWNER -> true
    PayerType.APARTMENT_OWNER, PayerType.APARTMENT_OR_HOUSE_OWNER -> true
    PayerType.FREE_W_OR_MARRIED_M, PayerType.MARRIED_M, PayerType.PARENT, PayerType.ANIMAL_OWNER -> false
}

private fun Long.paceExpenseShare(percent: Long): Long = (this * percent / 100 / 10).coerceAtLeast(1) * 10

private fun List<Long>.median(): Long {
    if (isEmpty()) return 0
    val sorted = sorted()
    val middle = size / 2
    return if (size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2
}

private fun List<Int>.middleValue(): Int = if (isEmpty()) 0 else sorted()[size / 2]

private const val PACE_RUNS = 5
private const val PACE_SEED = 20_260_809L
private const val DICE_SIDES = 6
private const val OUTER_INCOME_MULTIPLIER = 2
private const val CREDIT_RESERVE_DIVISOR = 4