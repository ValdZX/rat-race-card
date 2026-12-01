package ua.vald_zx.game.rat.race.card.shared

import kotlinx.serialization.Serializable

val PARTNER_SHARE_OPTIONS = listOf(25, 50)

@Serializable
data class BusinessPartner(
    val playerId: String,
    val sharePercent: Int,
)

@Serializable
data class BusinessStake(
    val ownerId: String,
    val type: BusinessType,
    val name: String,
    val sharePercent: Int,
    val price: Long,
    val profit: Long,
)

@Serializable
data class PartnershipOffer(
    val ownerId: String,
    val partnerId: String,
    val card: CardLink,
    val sharePercent: Int,
)

data class PartnershipTerms(
    val business: Business,
    val sharePercent: Int,
    val ownerPrice: Long,
    val ownerProfit: Long,
    val partnerPrice: Long,
    val partnerProfit: Long,
) {
    fun ownerBusiness(partnerId: String): Business = business.copy(
        price = ownerPrice,
        profit = ownerProfit,
        partner = BusinessPartner(partnerId, sharePercent),
    )

    fun partnerStake(ownerId: String): BusinessStake = BusinessStake(
        ownerId = ownerId,
        type = business.type,
        name = business.name,
        sharePercent = sharePercent,
        price = partnerPrice,
        profit = partnerProfit,
    )
}

enum class PartnershipBlock {
    UNAVAILABLE,
    CAREER_CHANGE_REQUIRED,
    OWNER_CANNOT_AFFORD,
    PARTNER_UNAVAILABLE,
    PARTNER_CANNOT_AFFORD,
}

sealed interface PartnershipCheck {
    data class Ready(val terms: PartnershipTerms) : PartnershipCheck
    data class Blocked(val reason: PartnershipBlock) : PartnershipCheck
}

enum class CareerChoice { DISMISSAL, SELL_ALL }

fun Player.careerChoiceFor(business: Business): CareerChoice? {
    if (business.type == BusinessType.SMALL &&
        businesses.any { it.type == BusinessType.WORK } &&
        businesses.count { it.type == BusinessType.SMALL } == 1
    ) {
        return CareerChoice.DISMISSAL
    }
    if (businesses.isNotEmpty() &&
        businesses.first().type.klass != business.type.klass &&
        businesses.none { it.type == BusinessType.WORK }
    ) {
        return CareerChoice.SELL_ALL
    }
    return null
}

fun Business.splitWith(sharePercent: Int): PartnershipTerms {
    val partnerPrice = price * sharePercent / 100
    val partnerProfit = profit * sharePercent / 100
    return PartnershipTerms(
        business = this,
        sharePercent = sharePercent,
        ownerPrice = price - partnerPrice,
        ownerProfit = profit - partnerProfit,
        partnerPrice = partnerPrice,
        partnerProfit = partnerProfit,
    )
}

fun Board.businessOnOffer(): Business? {
    val link = takenCard ?: return null
    return when (val card = cardOrNull(link)) {
        is BoardCard.SmallBusiness -> Business(BusinessType.SMALL, card.name, card.price, card.profit)
        is BoardCard.MediumBusiness -> Business(BusinessType.MEDIUM, card.name, card.price, card.profit)
        is BoardCard.BigBusiness -> Business(BusinessType.LARGE, card.name, card.price, card.profit)
        else -> null
    }
}

fun Board.canOfferPartnership(owner: Player): Boolean =
    hasFeature(StandardFeatures.Partnership) &&
            partnershipOffer == null &&
            isActivePlayer(owner) &&
            businessOnOffer() != null

fun Board.partnershipCheck(
    owner: Player,
    partner: Player?,
    sharePercent: Int,
): PartnershipCheck {
    fun blocked(reason: PartnershipBlock) = PartnershipCheck.Blocked(reason)
    if (!canOfferPartnership(owner) || sharePercent !in PARTNER_SHARE_OPTIONS) {
        return blocked(PartnershipBlock.UNAVAILABLE)
    }
    val business = businessOnOffer() ?: return blocked(PartnershipBlock.UNAVAILABLE)
    if (owner.careerChoiceFor(business) != null) return blocked(PartnershipBlock.CAREER_CHANGE_REQUIRED)
    val terms = business.splitWith(sharePercent)
    if (!canBuyBusiness(owner, terms.ownerPrice)) return blocked(PartnershipBlock.OWNER_CANNOT_AFFORD)
    if (partner == null || partner.id == owner.id || !partner.isActiveOn(this)) {
        return blocked(PartnershipBlock.PARTNER_UNAVAILABLE)
    }
    if (!hasAvailableCredit(partner, terms.partnerPrice)) return blocked(PartnershipBlock.PARTNER_CANNOT_AFFORD)
    return PartnershipCheck.Ready(terms)
}
