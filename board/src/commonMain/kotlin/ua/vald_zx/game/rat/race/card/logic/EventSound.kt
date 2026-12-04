package ua.vald_zx.game.rat.race.card.logic

import ua.vald_zx.game.rat.race.card.GameSound
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.CoreTrackIds
import ua.vald_zx.game.rat.race.card.shared.Player

internal fun moveSound(old: Player?, changed: Player): GameSound? {
    if (old == null || old.location == changed.location) return null
    return GameSound.TokenStep
}

internal fun outerCircleSound(old: Player?, changed: Player): GameSound? {
    if (old == null) return null
    val escaped = old.location.trackId == CoreTrackIds.Inner &&
            changed.location.trackId == CoreTrackIds.Outer
    return GameSound.DreamShimmer.takeIf { escaped }
}

internal fun dreamPurchasedSound(old: Player?, changed: Player): GameSound? {
    if (old == null) return null
    return GameSound.Victory.takeIf { changed.purchasedDreamIds.size > old.purchasedDreamIds.size }
}

internal fun assetAcquiredSound(old: Player?, changed: Player): GameSound? {
    if (old == null) return null
    val gainedAsset = changed.businesses.size > old.businesses.size ||
            changed.landList.size > old.landList.size ||
            changed.estateList.size > old.estateList.size ||
            changed.sharesList.sumOf { it.count } > old.sharesList.sumOf { it.count } ||
            changed.pets.size > old.pets.size
    return GameSound.PlaceAsset.takeIf { gainedAsset }
}

internal fun chatMessageSound(old: Player?, changed: Player, currentPlayerId: String): GameSound? {
    if (changed.id == currentPlayerId) return null
    val newSpeech = changed.speech != null && changed.speech != old?.speech
    return GameSound.ChatPop.takeIf { newSpeech }
}

internal fun cardTakenSound(previous: Board, next: Board): GameSound? {
    return GameSound.PlaceCard.takeIf { previous.takenCard == null && next.takenCard != null }
}

internal fun turnStartedSound(previous: Board, next: Board, currentPlayerId: String): GameSound? {
    if (currentPlayerId.isBlank()) return null
    val becameMyTurn = previous.activePlayerId != currentPlayerId && next.activePlayerId == currentPlayerId
    return GameSound.TurnStart.takeIf { becameMyTurn }
}

internal fun incomingTradeSound(previous: Board, next: Board, currentPlayerId: String): GameSound? {
    if (currentPlayerId.isBlank()) return null
    val previousIds = previous.tradeOffers.filter { it.buyerId == currentPlayerId }.map { it.id }.toSet()
    val hasNewOffer = next.tradeOffers.any { it.buyerId == currentPlayerId && it.id !in previousIds }
    return GameSound.TradeOffer.takeIf { hasNewOffer }
}

internal fun auctionStartedSound(previous: Board, next: Board): GameSound? {
    return GameSound.AuctionGavel.takeIf { previous.auction == null && next.auction != null }
}

internal fun bidPlacedSound(previous: Board, next: Board): GameSound? {
    return GameSound.BidTick.takeIf { next.auction != null && next.bidList.size > previous.bidList.size }
}
