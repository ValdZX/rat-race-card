package ua.vald_zx.game.rat.race.card.logic

import ua.vald_zx.game.rat.race.card.GameSound
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.Player

internal fun moveSound(old: Player?, changed: Player): GameSound? {
    if (old == null || old.location == changed.location) return null
    return GameSound.TokenStep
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
