package ua.vald_zx.game.rat.race.card.shared

data class BankruptcyOutcome(
    val player: Player,
    val liquidatedValue: Long,
    val repaidDebt: Long,
    val remainingDebt: Long,
)

fun Player.isOverLoanLimit(loanLimit: Long): Boolean = resolvedDebts().totalPrincipal() > loanLimit

fun Player.liquidatedForBankruptcy(): BankruptcyOutcome {
    val currentDebts = resolvedDebts()
    val owed = currentDebts.totalPrincipal()
    if (owed <= 0) return BankruptcyOutcome(this, 0, 0, 0)
    val soldAssets = businesses.filter { it.type != BusinessType.WORK }.sumOf { it.price } +
            stakes.sumOf { it.price } +
            sharesList.sumOf { it.price } +
            landList.sumOf { it.price } +
            estateList.sumOf { it.price }
    val available = soldAssets + cash + deposit + fundAmount()
    val repaid = minOf(owed, available)
    val remainingDebts = currentDebts.repayInOrder(currentDebts.avalancheOrder(), repaid)
    val outstanding = remainingDebts.totalPrincipal()
    return BankruptcyOutcome(
        player = copy(
            businesses = businesses.filter { it.type == BusinessType.WORK },
            stakes = emptyList(),
            sharesList = emptyList(),
            landList = emptyList(),
            estateList = emptyList(),
            funds = emptyList(),
            deposit = 0,
            cash = available - repaid,
            loan = outstanding,
            debts = remainingDebts,
        ),
        liquidatedValue = soldAssets,
        repaidDebt = repaid,
        remainingDebt = outstanding,
    )
}
