package ua.vald_zx.game.rat.race.card.shared

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class PartnershipTest {

    @Test
    fun ownerAndPartnerSplitThePriceAndTheIncome() {
        val offered = engine().execute(snapshot(), propose(snapshot(), sharePercent = 25)).applied().snapshot

        val settled = engine().execute(offered, answer(offered, accept = true)).applied().snapshot

        val owner = settled.player(OWNER)
        val partner = settled.player(PARTNER)
        assertEquals(OWNER_CASH - 7_500, owner.cash)
        assertEquals(PARTNER_CASH - 2_500, partner.cash)
        assertEquals(
            Business(BusinessType.SMALL, "Cafe", 7_500, 750, partner = BusinessPartner(PARTNER, 25)),
            owner.businesses.single(),
        )
        assertEquals(BusinessStake(OWNER, BusinessType.SMALL, "Cafe", 25, 2_500, 250), partner.stakes.single())
        assertNull(settled.board.partnershipOffer)
        assertNull(settled.board.takenCard)
        assertEquals(PARTNER, settled.board.activePlayerId)
    }

    @Test
    fun aStakePaysIntoThePartnersCashFlow() {
        val before = snapshot().player(PARTNER)
        val offered = engine().execute(snapshot(), propose(snapshot(), sharePercent = 50)).applied().snapshot

        val after = engine().execute(offered, answer(offered, accept = true)).applied().snapshot.player(PARTNER)

        assertEquals(500, after.cashFlow() - before.cashFlow())
    }

    @Test
    fun declineHandsTheCardBackToTheOwner() {
        val offered = engine().execute(snapshot(), propose(snapshot())).applied().snapshot

        val declined = engine().execute(offered, answer(offered, accept = false)).applied().snapshot

        assertNull(declined.board.partnershipOffer)
        assertEquals(CARD, declined.board.takenCard)
        assertEquals(OWNER, declined.board.activePlayerId)
        assertEquals(snapshot().players, declined.players)
    }

    @Test
    fun onlyTheInvitedPartnerAnswers() {
        val offered = engine().execute(snapshot(), propose(snapshot())).applied().snapshot

        val execution = engine().execute(offered, answer(offered, accept = true, by = BYSTANDER))

        assertEquals(GameCommandRejection.INTERACTION_NOT_OWNED, assertIs<GameExecution.Rejected>(execution).reason)
    }

    @Test
    fun ownerCanWithdrawAnUnansweredOffer() {
        val offered = engine().execute(snapshot(), propose(snapshot())).applied().snapshot

        val withdrawn = engine().execute(offered, envelope(offered, OWNER, GameCommand.CancelPartnership))
            .applied().snapshot

        assertNull(withdrawn.board.partnershipOffer)
        assertEquals(CARD, withdrawn.board.takenCard)
    }

    @Test
    fun endingTheTurnDropsAPendingOffer() {
        val offered = engine().execute(snapshot(), propose(snapshot())).applied().snapshot

        val ended = engine().execute(offered, envelope(offered, OWNER, GameCommand.EndTurn("skip")))
            .applied().snapshot

        assertNull(ended.board.partnershipOffer)
    }

    @Test
    fun anOfferThatNoLongerAddsUpBuysNothing() {
        val offered = engine().execute(snapshot(), propose(snapshot())).applied().snapshot
        val broke = offered.copy(
            board = offered.board.copy(loanLimit = 0),
            players = offered.players.map { if (it.id == PARTNER) it.copy(cash = 100) else it },
        )

        val answered = engine().execute(broke, answer(broke, accept = true)).applied().snapshot

        assertNull(answered.board.partnershipOffer)
        assertTrue(answered.player(OWNER).businesses.isEmpty())
        assertTrue(answered.player(PARTNER).stakes.isEmpty())
        assertEquals(OWNER, answered.board.activePlayerId)
    }

    @Test
    fun partnerWithoutTheMoneyIsNotOffered() {
        val board = snapshot().board.copy(loanLimit = 0)
        val poorPartner = snapshot().player(PARTNER).copy(cash = 100)

        val check = board.partnershipCheck(snapshot().player(OWNER), poorPartner, 25)

        assertEquals(PartnershipBlock.PARTNER_CANNOT_AFFORD, assertIs<PartnershipCheck.Blocked>(check).reason)
    }

    @Test
    fun aPurchaseThatForcesACareerChangeStaysSolo() {
        val employee = snapshot().player(OWNER).copy(
            businesses = listOf(
                Business(BusinessType.WORK, "Clerk", 0, 1_000),
                Business(BusinessType.SMALL, "Kiosk", 2_000, 200),
            ),
        )

        val check = snapshot().board.partnershipCheck(employee, snapshot().player(PARTNER), 25)

        assertEquals(PartnershipBlock.CAREER_CHANGE_REQUIRED, assertIs<PartnershipCheck.Blocked>(check).reason)
    }

    @Test
    fun boardsWithoutTheFeatureHaveNoPartners() {
        val classic = snapshot().board.copy(contentPackVersions = coreContentPackVersions())

        assertFalse(classic.canOfferPartnership(snapshot().player(OWNER)))
    }

    @Test
    fun ownerCannotBuyThroughTheCardWhileWaitingForThePartner() {
        val offered = engine().execute(snapshot(), propose(snapshot())).applied().snapshot

        assertFalse(offered.board.canOfferPartnership(offered.player(OWNER)))
        val execution = engine().execute(offered, propose(offered, partner = BYSTANDER))
        assertEquals(GameCommandRejection.COMMAND_NOT_AVAILABLE, assertIs<GameExecution.Rejected>(execution).reason)
    }

    @Test
    fun botsJoinOnlyDealsTheyCanCarry() {
        val offered = engine().execute(snapshot(), propose(snapshot(), sharePercent = 25)).applied().snapshot
        val offer = offered.board.partnershipOffer!!
        val owner = offered.player(OWNER)
        val richBot = offered.player(PARTNER).copy(botProfile = BotProfile.CONSERVATIVE)
        val strappedBot = richBot.copy(cash = 2_600)

        assertTrue(BotProfile.CONSERVATIVE.shouldJoinPartnership(offered.board, owner, richBot, offer))
        assertFalse(BotProfile.CONSERVATIVE.shouldJoinPartnership(offered.board, owner, strappedBot, offer))
    }

    private fun engine() = GameEngine()

    private fun propose(snapshot: GameSnapshot, sharePercent: Int = 25, partner: String = PARTNER) =
        envelope(snapshot, OWNER, GameCommand.ProposePartnership(partner, sharePercent))

    private fun answer(snapshot: GameSnapshot, accept: Boolean, by: String = PARTNER) =
        envelope(snapshot, by, GameCommand.AnswerPartnership(accept))

    private fun envelope(snapshot: GameSnapshot, playerId: String, command: GameCommand) = GameCommandEnvelope(
        commandId = "$playerId:${snapshot.board.revision}:$command",
        boardId = snapshot.board.id,
        playerId = playerId,
        expectedRevision = snapshot.board.revision,
        command = command,
    )

    private fun snapshot(): GameSnapshot = GameSnapshot(
        board = Board(
            id = "board",
            name = "Board",
            loanLimit = 100_000,
            businessLimit = 3,
            createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
            cards = mapOf(BoardCardType.SmallBusiness to listOf(CARD.id)),
            generatedCards = mapOf(
                BoardCardType.SmallBusiness to mapOf(
                    CARD.id to BoardCard.SmallBusiness("Cafe", "Coffee", 10_000, 1_000),
                ),
            ),
            takenCard = CARD,
            playerIds = setOf(OWNER, PARTNER, BYSTANDER),
            activePlayerId = OWNER,
            canRoll = false,
        ),
        players = listOf(
            player(OWNER, OWNER_CASH),
            player(PARTNER, PARTNER_CASH),
            player(BYSTANDER, 50_000),
        ),
    )

    private fun player(id: String, cash: Long) = Player(
        id = id,
        boardId = "board",
        attrs = PlayerAttributes(color = 0),
        card = PlayerCard(name = id, rent = 500),
        cash = cash,
    )

    private fun GameExecution.applied(): RuleResult = assertIs<GameExecution.Applied>(this).result

    private fun GameSnapshot.player(id: String): Player = players.first { it.id == id }

    private companion object {
        const val OWNER = "owner"
        const val PARTNER = "partner"
        const val BYSTANDER = "bystander"
        const val OWNER_CASH = 20_000L
        const val PARTNER_CASH = 10_000L
        val CARD = CardLink(BoardCardType.SmallBusiness, 7)
    }
}
