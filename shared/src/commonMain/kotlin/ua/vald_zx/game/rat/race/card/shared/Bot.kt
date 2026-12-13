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

fun BotProfile.shouldSpinWheel(
    board: Board,
    player: Player,
    card: BoardCard.Chance.WheelOfFortune,
): Boolean {
    if (card.entryCost <= 0L) return true
    if (!player.financialAccount().canAffordVoluntaryPurchase(card.entryCost, board.loanLimit, player.config.hasFunds)) {
        return false
    }
    return when (this) {
        BotProfile.CONSERVATIVE -> player.cash >= card.entryCost + cashReserve(player)
        BotProfile.SPECULATOR -> player.cash >= card.entryCost + cashReserve(player) / 3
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

data class BotAuctionBid(
    val price: Long,
    val count: Long = 1,
)

data class BotTradeProposal(
    val buyerId: String,
    val asset: TradeAsset,
    val price: Long,
)

fun BotProfile.auctionToAdvertise(
    board: Board,
    card: BoardCard,
): Auction? {
    val markupPercent = when (this) {
        BotProfile.CONSERVATIVE -> 110L
        BotProfile.SPECULATOR -> 115L
    }
    fun startingBid(basePrice: Long): Long = (basePrice * markupPercent / 100).coerceAtLeast(basePrice + 1)
    return when (card) {
        is BoardCard.SmallBusiness -> Auction.BusinessAuction(
            Business(BusinessType.SMALL, card.name, card.price, card.profit),
            startingBid(card.price),
        )

        is BoardCard.MediumBusiness -> Auction.BusinessAuction(
            Business(BusinessType.MEDIUM, card.name, card.price, card.profit),
            startingBid(card.price),
        )

        is BoardCard.BigBusiness -> Auction.BusinessAuction(
            Business(BusinessType.LARGE, card.name, card.price, card.profit),
            startingBid(card.price),
        )

        is BoardCard.Chance.Land -> Auction.LandAuction(
            Land(name = card.name, area = card.area, price = card.price),
            startingBid(card.price),
        )

        is BoardCard.Chance.Estate -> Auction.EstateAuction(
            Estate(name = card.name, price = card.price),
            startingBid(card.price),
        )

        is BoardCard.Chance.Shares -> if (card.maxCount > 0 && card.price > 0) {
            Auction.SharesAuction(
                Shares(type = card.sharesType, count = card.maxCount, buyPrice = card.price),
                startingBid(card.price),
            )
        } else {
            null
        }

        is BoardCard.Shopping -> Auction.ShoppingAuction(
            shopType = card.shopType,
            name = card.name.ifBlank { card.description },
            price = card.price,
            firstBid = startingBid(card.price),
            petSpecies = card.petSpecies,
        )

        else -> null
    }
}

fun BotProfile.decideAuctionBid(
    board: Board,
    bot: Player,
    auction: Auction,
    bids: List<Bid>,
): BotAuctionBid? {
    if (board.activePlayerId == bot.id || !bot.isActiveOn(board)) return null
    val topBid = bids.maxByOrNull { it.bid }
    if (topBid?.playerId == bot.id) return null

    val minBid = auction.minimumBid(bids)
    val nextPrice = if (topBid == null) {
        minBid
    } else {
        minBid + (minBid * 5 / 100).coerceAtLeast(10L)
    }

    val availableCash = bot.cash + bot.deposit
    val reserve = cashReserve(bot)
    fun canAffordTotal(total: Long): Boolean {
        if (total <= 0) return false
        if (!bot.financialAccount().canAffordVoluntaryPurchase(total, board.loanLimit, bot.config.hasFunds)) {
            return false
        }
        return when (this) {
            BotProfile.CONSERVATIVE -> availableCash - total >= reserve
            BotProfile.SPECULATOR -> availableCash - total >= reserve / 2 || board.economy.macroCycle == MacroCyclePhase.RECESSION
        }
    }

    return when (auction) {
        is Auction.BusinessAuction -> {
            if (bot.businesses.size >= board.businessLimit) return null
            val base = auction.business.price
            val yieldPercent = if (base > 0) auction.business.profit * 100 / base else 0L
            val minYield = if (this == BotProfile.CONSERVATIVE) 8L else 5L
            if (yieldPercent < minYield) return null
            val maxPrice = base * (if (this == BotProfile.CONSERVATIVE) 115L else 135L) / 100
            if (nextPrice <= maxPrice && canAffordTotal(nextPrice)) BotAuctionBid(nextPrice, 1) else null
        }

        is Auction.LandAuction -> {
            val maxPrice = auction.land.price * (if (this == BotProfile.CONSERVATIVE) 110L else 130L) / 100
            if (nextPrice <= maxPrice && canAffordTotal(nextPrice)) BotAuctionBid(nextPrice, 1) else null
        }

        is Auction.EstateAuction -> {
            val maxPrice = auction.estate.price * (if (this == BotProfile.CONSERVATIVE) 110L else 130L) / 100
            if (nextPrice <= maxPrice && canAffordTotal(nextPrice)) BotAuctionBid(nextPrice, 1) else null
        }

        is Auction.SharesAuction -> {
            if (auction.shares.count <= 0 || nextPrice <= 0) return null
            val sectorPercent = board.economy.sectorPricePercent(board.sectorOf(auction.shares.type))
            val dipBonus = if (sectorPercent < NEUTRAL_INDEX_PERCENT) 15L else 0L
            val maxUnit = auction.shares.buyPrice * ((if (this == BotProfile.CONSERVATIVE) 110L else 130L) + dipBonus) / 100
            if (nextPrice > maxUnit) return null
            val budget = (availableCash - if (this == BotProfile.CONSERVATIVE) reserve else reserve / 2).coerceAtLeast(0)
            val count = (budget / nextPrice).coerceAtMost(auction.shares.count)
            if (count > 0 && canAffordTotal(nextPrice * count)) BotAuctionBid(nextPrice, count) else null
        }

        is Auction.ShoppingAuction -> {
            val neededForOuter = (auction.shopType == ShopType.AUTO && bot.cars == 0L && board.outerCircleConditions.carRequired) ||
                    (auction.shopType == ShopType.APARTMENT && bot.apartment == 0L && board.outerCircleConditions.apartmentRequired)
            val useful = neededForOuter || auction.shopType in setOf(ShopType.AUTO, ShopType.FLY, ShopType.ANIMAL)
            if (!useful) return null
            val maxPrice = auction.price * (if (this == BotProfile.CONSERVATIVE) 105L else 115L) / 100
            if (nextPrice <= maxPrice && canAffordTotal(nextPrice)) BotAuctionBid(nextPrice, 1) else null
        }
    }
}

fun BotProfile.planP2pProposal(
    board: Board,
    seller: Player,
    candidates: List<Player>,
): BotTradeProposal? {
    if (board.tradeOffers.any { it.sellerId == seller.id }) return null
    val sellable = buildList<TradeAsset> {
        seller.landList.forEach { add(TradeAsset.LandAsset(it)) }
        seller.estateList.forEach { add(TradeAsset.EstateAsset(it)) }
        seller.sharesList.groupBy { it.type }.forEach { (type, lots) ->
            val totalCount = lots.sumOf { it.count }
            if (totalCount > 0) {
                val avgPrice = (lots.sumOf { it.price } / totalCount).coerceAtLeast(1)
                add(TradeAsset.SharesAsset(Shares(type = type, count = totalCount, buyPrice = avgPrice)))
            }
        }
        seller.businesses
            .filter { it.type != BusinessType.WORK }
            .sortedBy { it.profit }
            .forEach { add(TradeAsset.BusinessAsset(it)) }
    }
    if (sellable.isEmpty()) return null

    val needsLiquidity = seller.cash < cashReserve(seller) ||
            (this == BotProfile.CONSERVATIVE && seller.loan > 0)
    if (!needsLiquidity && this == BotProfile.CONSERVATIVE) return null

    val pricePercent = if (needsLiquidity) 95L else 112L
    val eligibleBuyers = candidates
        .filter { it.id != seller.id && it.isActiveOn(board) }
        .sortedByDescending { it.cash }

    for (asset in sellable) {
        val askingPrice = (asset.baseValue * pricePercent / 100).coerceAtLeast(1)
        val buyer = eligibleBuyers.firstOrNull { candidate ->
            val probe = TradeOffer(
                id = "probe",
                sellerId = seller.id,
                buyerId = candidate.id,
                asset = asset,
                price = askingPrice,
            )
            board.validateTradeAcceptance(seller, candidate, probe) is TradeValidation.Valid
        }
        if (buyer != null) {
            return BotTradeProposal(buyerId = buyer.id, asset = asset, price = askingPrice)
        }
    }
    return null
}

data class BotDebtRepayment(
    val debtId: String,
    val amount: Long,
)

fun BotProfile.planDebtRepayment(board: Board, player: Player): BotDebtRepayment? {
    val debts = player.resolvedDebts().avalancheOrder()
    if (debts.isEmpty()) return null
    val spare = (player.cash - cashReserve(player)).coerceAtLeast(0)
    if (spare <= 0) return null
    val target = when (this) {
        BotProfile.CONSERVATIVE -> debts.first()
        BotProfile.SPECULATOR -> debts.firstOrNull { debt ->
            debt.kind == DebtKind.CONSUMER ||
                    (board.economy.macroCycle == MacroCyclePhase.RECESSION && debt.ratePercent >= 15)
        } ?: return null
    }
    val amount = minOf(spare, target.principal)
    return if (amount > 0) BotDebtRepayment(target.id, amount) else null
}

fun BotProfile.depositAmount(player: Player): Long {
    if (player.loan > 0) return 0
    val reserve = cashReserve(player)
    val excess = player.cash - reserve * 2
    if (excess <= 0) return 0
    val share = when (this) {
        BotProfile.CONSERVATIVE -> 50L
        BotProfile.SPECULATOR -> 30L
    }
    return (excess * share / 100).coerceAtMost(player.cash - reserve).coerceAtLeast(0)
}

fun BotProfile.fundInvestmentAmount(player: Player): Long {
    if (!player.config.hasFunds || player.investmentPosition == null) return 0
    val spare = (player.cash - cashReserve(player)).coerceAtLeast(0)
    if (spare <= 0) return 0
    val share = when (this) {
        BotProfile.CONSERVATIVE -> 45L
        BotProfile.SPECULATOR -> 25L
    }
    return (spare * share / 100).coerceAtLeast(0)
}

fun BotProfile.riskInvestmentStake(player: Player): Long {
    if (this != BotProfile.SPECULATOR || player.investmentPosition == null) return 0
    val spare = (player.cash - cashReserve(player) * 2).coerceAtLeast(0)
    if (spare <= 0) return 0
    return (spare * 10 / 100).coerceAtLeast(0)
}

fun BotProfile.shouldBuyDeputy(board: Board, player: Player): Boolean {
    if (this != BotProfile.SPECULATOR) return false
    if (!board.hasFeature(StandardFeatures.Corruption)) return false
    if (player.deputies >= 2) return false
    val deputyPrice = board.economy.indexPrice(player.config.deputyCardPrice)
    return player.cash + player.deposit - deputyPrice >= cashReserve(player)
}

fun BotProfile.shouldBuyCorruptBusiness(
    board: Board,
    player: Player,
    card: BoardCard.Chance.CorruptBusiness,
): Boolean {
    if (this != BotProfile.SPECULATOR) return false
    if (player.deputies < card.deputies) return false
    if (card.oneTimeProfit == 0L && player.businesses.size >= board.businessLimit) return false
    return shouldBuyAsset(board, player, card.price)
}

fun BotProfile.shouldBuyCorruptLand(
    board: Board,
    player: Player,
    card: BoardCard.Chance.CorruptLand,
): Boolean {
    if (this != BotProfile.SPECULATOR) return false
    if (player.deputies < card.deputies) return false
    return shouldBuyAsset(board, player, card.price)
}

data class BotPartnershipProposal(
    val partnerId: String,
    val sharePercent: Int,
)

fun BotProfile.planPartnershipProposal(
    board: Board,
    owner: Player,
    candidates: List<Player>,
): BotPartnershipProposal? {
    if (!board.canOfferPartnership(owner)) return null
    val business = board.businessOnOffer() ?: return null
    if (business.price <= 0 || business.profit <= 0) return null
    val yieldPercent = business.profit * 100 / business.price
    val minYield = if (this == BotProfile.CONSERVATIVE) 8L else 5L
    if (yieldPercent < minYield) return null

    val orderedShares = PARTNER_SHARE_OPTIONS.sortedBy { kotlin.math.abs(it - 50) }
    val eligiblePartners = candidates
        .filter { it.id != owner.id && it.isActiveOn(board) }
        .sortedByDescending { it.cash + it.deposit }
    val availableCash = owner.cash + owner.deposit
    val minReserve = if (this == BotProfile.CONSERVATIVE) cashReserve(owner) else cashReserve(owner) / 2

    for (share in orderedShares) {
        for (partner in eligiblePartners) {
            val check = board.partnershipCheck(owner, partner, share)
            val terms = (check as? PartnershipCheck.Ready)?.terms ?: continue
            if (availableCash - terms.ownerPrice >= minReserve) {
                return BotPartnershipProposal(partnerId = partner.id, sharePercent = share)
            }
        }
    }
    return null
}

enum class BotChatEvent {
    AUCTION_START,
    AUCTION_BID,
    P2P_PROPOSE,
    PARTNERSHIP_PROPOSE,
    OUTER_CIRCLE,
    MARKET_CRASH,
}

fun BotProfile.chatLine(event: BotChatEvent, seed: Int): String {
    val options = when (this) {
        BotProfile.CONSERVATIVE -> when (event) {
            BotChatEvent.AUCTION_START -> listOf("Виставляю лот на торги.", "Кому цікавий актив?")
            BotChatEvent.AUCTION_BID -> listOf("Обережна ставка.", "Беру за розумну ціну.")
            BotChatEvent.P2P_PROPOSE -> listOf("Є вигідна пропозиція P2P.", "Готовий продати актив.")
            BotChatEvent.PARTNERSHIP_PROPOSE -> listOf("Поділимо ризики навпіл?", "Зайдемо в партнерство?")
            BotChatEvent.OUTER_CIRCLE -> listOf("Спокійно виходжу на зовнішнє коло!", "План спрацював — зовнішнє коло!")
            BotChatEvent.MARKET_CRASH -> listOf("Тримаємося, ринок штормить.", "Оце так обвал...")
        }

        BotProfile.SPECULATOR -> when (event) {
            BotChatEvent.AUCTION_START -> listOf("Аукціон відкрито! Хто більше?", "Гарячий лот на столі!")
            BotChatEvent.AUCTION_BID -> listOf("Перебиваю!", "Піднімаю ставку!", "Цей лот мій!")
            BotChatEvent.P2P_PROPOSE -> listOf("Маю цікаву угоду, глянь!", "Продам поки гаряче!")
            BotChatEvent.PARTNERSHIP_PROPOSE -> listOf("Скинемось на великий бізнес?", "Давай у синдикат!")
            BotChatEvent.OUTER_CIRCLE -> listOf("Погнали на велике коло!", "Час великих грошей!")
            BotChatEvent.MARKET_CRASH -> listOf("Обвал! Час скуповувати дно!", "Ринок падає — будуть знижки!")
        }
    }
    return options[kotlin.math.abs(seed) % options.size]
}
