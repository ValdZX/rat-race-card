package ua.vald_zx.game.rat.race.card.shared

import kotlinx.serialization.Serializable

@Serializable
sealed class TradeAsset {
    @Serializable
    data class BusinessAsset(val business: Business) : TradeAsset()

    @Serializable
    data class LandAsset(val land: Land) : TradeAsset()

    @Serializable
    data class EstateAsset(val estate: Estate) : TradeAsset()

    @Serializable
    data class SharesAsset(val shares: Shares) : TradeAsset()

    val baseValue: Long
        get() = when (this) {
            is BusinessAsset -> business.price
            is LandAsset -> land.price
            is EstateAsset -> estate.price
            is SharesAsset -> shares.price
        }
}

@Serializable
data class TradeOffer(
    val id: String,
    val sellerId: String,
    val buyerId: String,
    val asset: TradeAsset,
    val price: Long,
    val createdAtEpochMs: Long = 0,
)

sealed class TradeValidation {
    data object Valid : TradeValidation()
    data class Invalid(val reason: String) : TradeValidation()
}

data class TradeSettlement(
    val seller: Player,
    val buyer: Player,
)

fun Player.hasSellableAssets(): Boolean =
    businesses.any { it.type != BusinessType.WORK } ||
            landList.isNotEmpty() ||
            estateList.isNotEmpty() ||
            sharesList.isNotEmpty()

fun Player.ownsTradeAsset(asset: TradeAsset): Boolean = when (asset) {
    is TradeAsset.BusinessAsset -> asset.business.type != BusinessType.WORK && asset.business in businesses
    is TradeAsset.LandAsset -> asset.land in landList
    is TradeAsset.EstateAsset -> asset.estate in estateList
    is TradeAsset.SharesAsset -> asset.shares.count > 0 &&
            sharesList.filter { it.type == asset.shares.type }.sumOf { it.count } >= asset.shares.count
}

fun Board.validateTradeProposal(
    seller: Player,
    buyerId: String,
    asset: TradeAsset,
    price: Long,
): TradeValidation {
    if (seller.id == buyerId) return TradeValidation.Invalid("Cannot trade with yourself")
    if (buyerId !in playerIds) return TradeValidation.Invalid("Buyer is not in this game")
    if (price <= 0) return TradeValidation.Invalid("Price must be positive")
    if (asset is TradeAsset.BusinessAsset && asset.business.type == BusinessType.WORK) {
        return TradeValidation.Invalid("Cannot trade a job")
    }
    if (!seller.ownsTradeAsset(asset)) return TradeValidation.Invalid("Seller does not own this asset")
    return TradeValidation.Valid
}

fun Board.validateTradeAcceptance(
    seller: Player,
    buyer: Player,
    offer: TradeOffer,
): TradeValidation {
    val proposalCheck = validateTradeProposal(seller, buyer.id, offer.asset, offer.price)
    if (proposalCheck is TradeValidation.Invalid) return proposalCheck
    if (buyer.cash < offer.price) return TradeValidation.Invalid("Not enough cash")
    if (offer.asset is TradeAsset.BusinessAsset && buyer.businesses.size >= businessLimit) {
        return TradeValidation.Invalid("Buyer reached business limit")
    }
    return TradeValidation.Valid
}

fun Board.settleTrade(
    seller: Player,
    buyer: Player,
    offer: TradeOffer,
): TradeSettlement {
    val validation = validateTradeAcceptance(seller, buyer, offer)
    check(validation is TradeValidation.Valid) {
        (validation as TradeValidation.Invalid).reason
    }
    val (sellerWithoutAsset, buyerWithAsset) = when (val asset = offer.asset) {
        is TradeAsset.BusinessAsset -> {
            val remaining = seller.businesses.toMutableList()
            check(remaining.remove(asset.business)) { "Seller no longer owns this business" }
            seller.copy(businesses = remaining) to buyer.copy(businesses = buyer.businesses + asset.business)
        }

        is TradeAsset.LandAsset -> {
            val remaining = seller.landList.toMutableList()
            check(remaining.remove(asset.land)) { "Seller no longer owns this land" }
            seller.copy(landList = remaining) to buyer.copy(landList = buyer.landList + asset.land)
        }

        is TradeAsset.EstateAsset -> {
            val remaining = seller.estateList.toMutableList()
            check(remaining.remove(asset.estate)) { "Seller no longer owns this estate" }
            seller.copy(estateList = remaining) to buyer.copy(estateList = buyer.estateList + asset.estate)
        }

        is TradeAsset.SharesAsset -> {
            val countToTransfer = asset.shares.count
            var left = countToTransfer
            val remaining = buildList {
                seller.sharesList.forEach { holding ->
                    if (holding.type != asset.shares.type || left <= 0) {
                        add(holding)
                    } else if (holding.count <= left) {
                        left -= holding.count
                    } else {
                        add(holding.copy(count = holding.count - left))
                        left = 0
                    }
                }
            }
            check(left == 0L) { "Seller does not have enough shares" }
            val unitPrice = (offer.price / countToTransfer).coerceAtLeast(1)
            val transferred = Shares(
                type = asset.shares.type,
                count = countToTransfer,
                buyPrice = unitPrice,
            )
            seller.copy(sharesList = remaining) to buyer.copy(sharesList = buyer.sharesList + transferred)
        }
    }
    return TradeSettlement(
        seller = sellerWithoutAsset.copy(cash = sellerWithoutAsset.cash + offer.price),
        buyer = buyerWithAsset.copy(cash = buyerWithAsset.cash - offer.price),
    )
}
