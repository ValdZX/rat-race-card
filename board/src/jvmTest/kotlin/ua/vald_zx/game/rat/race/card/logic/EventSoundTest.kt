package ua.vald_zx.game.rat.race.card.logic

import kotlinx.datetime.LocalDateTime
import ua.vald_zx.game.rat.race.card.GameSound
import ua.vald_zx.game.rat.race.card.shared.Auction
import ua.vald_zx.game.rat.race.card.shared.Bid
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.CardLink
import ua.vald_zx.game.rat.race.card.shared.CoreTrackIds
import ua.vald_zx.game.rat.race.card.shared.Estate
import ua.vald_zx.game.rat.race.card.shared.Player
import ua.vald_zx.game.rat.race.card.shared.PlayerAttributes
import ua.vald_zx.game.rat.race.card.shared.PlayerLocation
import ua.vald_zx.game.rat.race.card.shared.PlayerSpeech
import ua.vald_zx.game.rat.race.card.shared.TradeAsset
import ua.vald_zx.game.rat.race.card.shared.TradeOffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class EventSoundTest {

    private fun player(position: Int, id: String = "me") = Player(
        id = id,
        boardId = "b",
        attrs = PlayerAttributes(0, 0),
        location = PlayerLocation(position = position, level = 0),
    )

    private fun board(taken: CardLink? = null) = Board(
        id = "b",
        name = "b",
        loanLimit = 0,
        businessLimit = 0,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        takenCard = taken,
    )

    @Test
    fun standingStillMakesNoSound() {
        val same = player(4)
        assertNull(moveSound(old = same, changed = same))
    }

    @Test
    fun aPlayerAppearingForTheFirstTimeIsSilent() {
        assertNull(moveSound(old = null, changed = player(4)))
    }

    @Test
    fun everyTokenMoveKnocksTheSameWay() {
        assertEquals(
            GameSound.TokenStep,
            moveSound(old = player(4, "rival"), changed = player(9, "rival")),
            "чужий хід має бути чутно, інакше стіл здається порожнім",
        )
        assertEquals(
            GameSound.TokenStep,
            moveSound(old = player(4), changed = player(9)),
        )
    }

    @Test
    fun takingACardFromTheDeckSoundsOnce() {
        val empty = board()
        val taken = board(CardLink(BoardCardType.Chance, 1))

        assertEquals(GameSound.PlaceCard, cardTakenSound(empty, taken))
        assertNull(cardTakenSound(taken, taken), "звук колоди повторився без нової карти")
        assertNull(cardTakenSound(taken, empty), "карта пішла у відбій — це не взяття")
    }

    @Test
    fun turnStartChimesOnlyWhenTurnSwitchesToCurrentPlayer() {
        val rivalTurn = board().copy(activePlayerId = "rival")
        val myTurn = board().copy(activePlayerId = "me")

        assertEquals(GameSound.TurnStart, turnStartedSound(rivalTurn, myTurn, "me"))
        assertNull(turnStartedSound(myTurn, myTurn, "me"))
        assertNull(turnStartedSound(myTurn, rivalTurn, "me"))
    }

    @Test
    fun incomingTradeChimesOncePerNewOfferForCurrentPlayer() {
        val offer = TradeOffer("t1", "rival", "me", TradeAsset.EstateAsset(Estate("Flat", 10_000)), 9_000)
        val withoutOffer = board()
        val withOffer = board().copy(tradeOffers = listOf(offer))

        assertEquals(GameSound.TradeOffer, incomingTradeSound(withoutOffer, withOffer, "me"))
        assertNull(incomingTradeSound(withOffer, withOffer, "me"))
        assertNull(incomingTradeSound(withoutOffer, withOffer, "rival"))
    }

    @Test
    fun outerCircleDreamAssetAuctionAndChatHaveDistinctSounds() {
        val inner = player(1)
        val outer = inner.copy(location = PlayerLocation(position = 0, trackId = CoreTrackIds.Outer))
        assertEquals(GameSound.DreamShimmer, outerCircleSound(inner, outer))

        val withDream = outer.copy(purchasedDreamIds = setOf("d1"))
        assertEquals(GameSound.Victory, dreamPurchasedSound(outer, withDream))

        val withEstate = inner.copy(estateList = listOf(Estate("Flat", 10_000)))
        assertEquals(GameSound.PlaceAsset, assetAcquiredSound(inner, withEstate))

        val rival = player(2, id = "rival")
        val rivalSpoke = rival.copy(speech = PlayerSpeech("Hello!", 1_000L))
        assertEquals(GameSound.ChatPop, chatMessageSound(rival, rivalSpoke, "me"))
        assertNull(chatMessageSound(rival, rivalSpoke, "rival"))

        val emptyBoard = board()
        val withAuction = emptyBoard.copy(auction = Auction.EstateAuction(Estate("Flat", 10_000), 9_000))
        val withBid = withAuction.copy(bidList = listOf(Bid("rival", 9_500, 1)))
        assertEquals(GameSound.AuctionGavel, auctionStartedSound(emptyBoard, withAuction))
        assertEquals(GameSound.BidTick, bidPlacedSound(withAuction, withBid))
    }
}
