package ua.vald_zx.game.rat.race.card.shared

import kotlinx.serialization.Serializable

@Serializable
enum class BotProfile {
    CONSERVATIVE,
    SPECULATOR,
}

val Player.isBot: Boolean
    get() = botProfile != null

fun BotProfile.cashReserve(player: Player): Long {
    val monthlyLiving = player.financialSnapshot().livingExpenses().coerceAtLeast(1)
    return when (this) {
        BotProfile.CONSERVATIVE -> monthlyLiving * 3
        BotProfile.SPECULATOR -> monthlyLiving
    }
}

fun BotProfile.shouldBuyBusiness(
    board: Board,
    player: Player,
    price: Long,
    profit: Long,
): Boolean {
    if (price <= 0 || profit <= 0) return false
    if (player.businesses.size >= board.businessLimit) return false
    if (!player.financialAccount().canAffordVoluntaryPurchase(price, board.loanLimit, player.config.hasFunds)) {
        return false
    }
    val monthlyYieldPercent = profit * 100 / price
    val availableCash = player.cash + player.deposit
    return when (this) {
        BotProfile.CONSERVATIVE ->
            availableCash - price >= cashReserve(player) && monthlyYieldPercent >= 8

        BotProfile.SPECULATOR ->
            (availableCash >= price / 2 || board.economy.macroCycle == MacroCyclePhase.RECESSION) &&
                    monthlyYieldPercent >= 5
    }
}

fun BotProfile.shouldBuyAsset(
    board: Board,
    player: Player,
    price: Long,
    sectorPricePercent: Long = NEUTRAL_INDEX_PERCENT,
): Boolean {
    if (price <= 0) return false
    if (!player.financialAccount().canAffordVoluntaryPurchase(price, board.loanLimit, player.config.hasFunds)) {
        return false
    }
    val availableCash = player.cash + player.deposit
    val discounted = sectorPricePercent < NEUTRAL_INDEX_PERCENT ||
            board.economy.macroCycle == MacroCyclePhase.RECESSION
    return when (this) {
        BotProfile.CONSERVATIVE ->
            availableCash - price >= cashReserve(player) && (discounted || price <= availableCash / 2)

        BotProfile.SPECULATOR ->
            discounted || availableCash - price >= cashReserve(player) / 2
    }
}

fun BotProfile.shouldInvestInOffer(
    board: Board,
    player: Player,
    card: BoardCard.Chance.Scam,
): Boolean {
    if (card.price <= 0) return false
    if (!player.financialAccount().canAffordVoluntaryPurchase(card.price, board.loanLimit, player.config.hasFunds)) {
        return false
    }
    return when (this) {
        BotProfile.CONSERVATIVE -> false
        BotProfile.SPECULATOR ->
            player.cash >= card.price + cashReserve(player) && card.promisedReturnPercentage >= 200
    }
}

fun BotProfile.shouldSellShares(
    holding: Shares,
    offerPrice: Long,
    forcedSale: Boolean,
): Boolean {
    if (forcedSale) return true
    val targetMultiplier = when (this) {
        BotProfile.CONSERVATIVE -> 130L
        BotProfile.SPECULATOR -> 150L
    }
    return offerPrice * 100 >= holding.buyPrice * targetMultiplier
}

fun BotProfile.shouldSellAsset(offerPrice: Long, buyPrice: Long): Boolean {
    if (buyPrice <= 0) return offerPrice > 0
    val targetPercent = when (this) {
        BotProfile.CONSERVATIVE -> 125L
        BotProfile.SPECULATOR -> 140L
    }
    return offerPrice * 100 >= buyPrice * targetPercent
}

fun BotProfile.shouldAcceptTrade(
    board: Board,
    seller: Player,
    buyer: Player,
    offer: TradeOffer,
): Boolean {
    if (board.validateTradeAcceptance(seller, buyer, offer) !is TradeValidation.Valid) return false
    val maxPricePercent = when (this) {
        BotProfile.CONSERVATIVE -> 95L
        BotProfile.SPECULATOR -> 115L
    }
    val fairLimit = offer.asset.baseValue * maxPricePercent / 100
    return offer.price <= fairLimit && buyer.cash - offer.price >= cashReserve(buyer)
}

fun Board.botShouldBuyDreamHere(bot: Player): Boolean =
    dreamForSaleTo(bot)?.id?.let { it == bot.selectedDreamId } == true

fun BotProfile.shouldJoinPartnership(
    board: Board,
    owner: Player,
    bot: Player,
    offer: PartnershipOffer,
): Boolean {
    val check = board.copy(partnershipOffer = null).partnershipCheck(owner, bot, offer.sharePercent)
    val terms = (check as? PartnershipCheck.Ready)?.terms ?: return false
    if (terms.partnerPrice <= 0 || terms.partnerProfit <= 0) return false
    val monthlyYieldPercent = terms.partnerProfit * 100 / terms.partnerPrice
    val spareCash = bot.cash + bot.deposit - terms.partnerPrice
    return when (this) {
        BotProfile.CONSERVATIVE -> spareCash >= cashReserve(bot) && monthlyYieldPercent >= 8
        BotProfile.SPECULATOR -> spareCash >= cashReserve(bot) / 2 && monthlyYieldPercent >= 5
    }
}
