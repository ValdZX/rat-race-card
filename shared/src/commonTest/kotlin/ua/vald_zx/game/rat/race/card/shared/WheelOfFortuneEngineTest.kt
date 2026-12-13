package ua.vald_zx.game.rat.race.card.shared

import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class WheelOfFortuneEngineTest {

    @Test
    fun spinLandsOnDeterministicSectorAppliesRewardAndKeepsCardOpenUntilEndTurn() {
        val card = BoardCard.Chance.WheelOfFortune(
            name = "Wheel",
            description = "Spin to win",
            entryCost = 1000,
            sectors = defaultWheelSectors(1000),
        )
        val link = CardLink(BoardCardType.Chance, 42)
        val definition = assertNotNull(card.toCardDefinition(link))
        val engine = GameEngine(random = FixedWheelRandom(0))
        val initial = snapshot(cash = 5000, loan = 0, takenCard = link)

        val started = assertIs<GameExecution.Applied>(
            engine.execute(
                initial,
                envelope("cmd-start", initial.board.revision, GameCommand.StartCard(definition)),
            )
        )
        val interaction = started.snapshot.board.pendingInteractions.single()
        assertEquals(CardInteractionKinds.WheelOfFortune, interaction.kind)

        val spun = assertIs<GameExecution.Applied>(
            engine.execute(
                started.snapshot,
                envelope(
                    "cmd-spin",
                    started.snapshot.board.revision,
                    GameCommand.ChooseInteraction(
                        interactionId = interaction.id,
                        input = buildJsonObject { put(CHOICE_INPUT, JsonPrimitive(ACCEPT_CHOICE)) },
                    ),
                ),
            )
        )
        val result = assertNotNull(spun.snapshot.board.wheelSpinResult)
        assertEquals(0, result.sectorIndex)
        assertEquals(WheelSectorKind.JACKPOT, result.sector.kind)
        assertEquals(false, result.settled)
        assertEquals(4000L, spun.snapshot.players.first().cash)
        assertEquals(link, spun.snapshot.board.takenCard)

        val settleInteraction = spun.snapshot.board.pendingInteractions.single()
        val settled = assertIs<GameExecution.Applied>(
            engine.execute(
                spun.snapshot,
                envelope(
                    "cmd-settle",
                    spun.snapshot.board.revision,
                    GameCommand.ChooseInteraction(
                        interactionId = settleInteraction.id,
                        input = buildJsonObject { put(CHOICE_INPUT, JsonPrimitive(ACCEPT_CHOICE)) },
                    ),
                ),
            )
        )
        val settledResult = assertNotNull(settled.snapshot.board.wheelSpinResult)
        assertEquals(true, settledResult.settled)
        assertEquals(5000L, settledResult.cashDelta)
        assertEquals(9000L, settled.snapshot.players.first().cash)

        val finished = assertIs<GameExecution.Applied>(
            engine.execute(
                settled.snapshot,
                envelope("cmd-done", settled.snapshot.board.revision, GameCommand.EndTurn("wheel.done")),
            )
        )
        assertNull(finished.snapshot.board.wheelSpinResult)
        assertNull(finished.snapshot.board.takenCard)
        assertEquals("p2", finished.snapshot.board.activePlayerId)
    }

    @Test
    fun loanReliefSectorReducesExistingLoan() {
        val card = BoardCard.Chance.WheelOfFortune(
            description = "Free spin",
            entryCost = 0,
            sectors = defaultWheelSectors(1000),
        )
        val link = CardLink(BoardCardType.Chance, 7)
        val definition = assertNotNull(card.toCardDefinition(link))
        val engine = GameEngine(random = FixedWheelRandom(6))
        val initial = snapshot(cash = 2000, loan = 3500, takenCard = link)

        val started = assertIs<GameExecution.Applied>(
            engine.execute(
                initial,
                envelope("cmd-start", initial.board.revision, GameCommand.StartCard(definition)),
            )
        )
        val interaction = started.snapshot.board.pendingInteractions.single()

        val spun = assertIs<GameExecution.Applied>(
            engine.execute(
                started.snapshot,
                envelope(
                    "cmd-spin",
                    started.snapshot.board.revision,
                    GameCommand.ChooseInteraction(
                        interactionId = interaction.id,
                        input = buildJsonObject { put(CHOICE_INPUT, JsonPrimitive(ACCEPT_CHOICE)) },
                    ),
                ),
            )
        )
        assertEquals(3500L, spun.snapshot.players.first().loan)

        val settleInteraction = spun.snapshot.board.pendingInteractions.single()
        val settled = assertIs<GameExecution.Applied>(
            engine.execute(
                spun.snapshot,
                envelope(
                    "cmd-settle",
                    spun.snapshot.board.revision,
                    GameCommand.ChooseInteraction(
                        interactionId = settleInteraction.id,
                        input = buildJsonObject { put(CHOICE_INPUT, JsonPrimitive(ACCEPT_CHOICE)) },
                    ),
                ),
            )
        )
        val result = assertNotNull(settled.snapshot.board.wheelSpinResult)
        assertEquals(WheelSectorKind.LOAN_RELIEF, result.sector.kind)
        assertEquals(-2000L, result.loanDelta)
        assertEquals(1500L, settled.snapshot.players.first().loan)
    }

    @Test
    fun endTurnAutoSettlesUnsettledSpin() {
        val card = BoardCard.Chance.WheelOfFortune(
            description = "Free spin",
            entryCost = 0,
            sectors = defaultWheelSectors(1000),
        )
        val link = CardLink(BoardCardType.Chance, 8)
        val definition = assertNotNull(card.toCardDefinition(link))
        val engine = GameEngine(random = FixedWheelRandom(1))
        val initial = snapshot(cash = 5000, loan = 0, takenCard = link)

        val started = assertIs<GameExecution.Applied>(
            engine.execute(
                initial,
                envelope("cmd-start", initial.board.revision, GameCommand.StartCard(definition)),
            )
        )
        val spun = assertIs<GameExecution.Applied>(
            engine.execute(
                started.snapshot,
                envelope(
                    "cmd-spin",
                    started.snapshot.board.revision,
                    GameCommand.ChooseInteraction(
                        interactionId = started.snapshot.board.pendingInteractions.single().id,
                        input = buildJsonObject { put(CHOICE_INPUT, JsonPrimitive(ACCEPT_CHOICE)) },
                    ),
                ),
            )
        )
        assertEquals(5000L, spun.snapshot.players.first().cash)

        val finished = assertIs<GameExecution.Applied>(
            engine.execute(
                spun.snapshot,
                envelope("cmd-end", spun.snapshot.board.revision, GameCommand.EndTurn("timeout")),
            )
        )
        assertEquals(4000L, finished.snapshot.players.first().cash)
        assertNull(finished.snapshot.board.wheelSpinResult)
    }

    @Test
    fun declineSkipsWheelAndAdvancesTurnWithoutSpendingCash() {
        val card = BoardCard.Chance.WheelOfFortune(
            description = "Paid spin",
            entryCost = 1000,
            sectors = defaultWheelSectors(1000),
        )
        val link = CardLink(BoardCardType.Chance, 9)
        val definition = assertNotNull(card.toCardDefinition(link))
        val engine = GameEngine(random = FixedWheelRandom(1))
        val initial = snapshot(cash = 5000, loan = 0, takenCard = link)

        val started = assertIs<GameExecution.Applied>(
            engine.execute(
                initial,
                envelope("cmd-start", initial.board.revision, GameCommand.StartCard(definition)),
            )
        )
        val interaction = started.snapshot.board.pendingInteractions.single()

        val declined = assertIs<GameExecution.Applied>(
            engine.execute(
                started.snapshot,
                envelope(
                    "cmd-decline",
                    started.snapshot.board.revision,
                    GameCommand.ChooseInteraction(
                        interactionId = interaction.id,
                        input = buildJsonObject { put(CHOICE_INPUT, JsonPrimitive(DECLINE_CHOICE)) },
                    ),
                ),
            )
        )
        assertEquals(5000L, declined.snapshot.players.first().cash)
        assertNull(declined.snapshot.board.wheelSpinResult)
        assertEquals("p2", declined.snapshot.board.activePlayerId)
    }

    @Test
    fun rejectsSpinWhenPlayerCannotAffordEntryCost() {
        val card = BoardCard.Chance.WheelOfFortune(
            description = "High stakes",
            entryCost = 10_000,
            sectors = defaultWheelSectors(10_000),
        )
        val link = CardLink(BoardCardType.Chance, 11)
        val definition = assertNotNull(card.toCardDefinition(link))
        val engine = GameEngine(random = FixedWheelRandom(0))
        val initial = snapshot(cash = 500, loan = 0, loanLimit = 0, takenCard = link)

        val started = assertIs<GameExecution.Applied>(
            engine.execute(
                initial,
                envelope("cmd-start", initial.board.revision, GameCommand.StartCard(definition)),
            )
        )
        val interaction = started.snapshot.board.pendingInteractions.single()

        val rejected = engine.execute(
            started.snapshot,
            envelope(
                "cmd-spin",
                started.snapshot.board.revision,
                GameCommand.ChooseInteraction(
                    interactionId = interaction.id,
                    input = buildJsonObject { put(CHOICE_INPUT, JsonPrimitive(ACCEPT_CHOICE)) },
                ),
            ),
        )
        assertTrue(rejected is GameExecution.Rejected)
    }

    @Test
    fun classicBoardResolvesWheelCardsWithoutGeneratedDeck() {
        val board = snapshot(cash = 5000, loan = 0, takenCard = CardLink(BoardCardType.Chance, 139)).board
        val card = assertIs<BoardCard.Chance.WheelOfFortune>(
            board.cardOrNull(CardLink(BoardCardType.Chance, 139))
        )
        assertEquals(0L, card.entryCost)
        assertNotNull(card.toCardDefinition(CardLink(BoardCardType.Chance, 139)))
    }

    private fun envelope(id: String, revision: Long, command: GameCommand) = GameCommandEnvelope(
        commandId = id,
        boardId = "board-1",
        playerId = "p1",
        expectedRevision = revision,
        command = command,
    )

    private fun snapshot(
        cash: Long,
        loan: Long,
        loanLimit: Long = 10_000,
        takenCard: CardLink,
    ): GameSnapshot {
        val p1 = Player(id = "p1", boardId = "board-1", attrs = PlayerAttributes(0, 0), cash = cash, loan = loan)
        val p2 = Player(id = "p2", boardId = "board-1", attrs = PlayerAttributes(0, 0), cash = 5000)
        val board = Board(
            id = "board-1",
            name = "Test",
            loanLimit = loanLimit,
            businessLimit = 3,
            createDateTime = LocalDateTime(2026, 1, 1, 12, 0),
            cards = mapOf(BoardCardType.Chance to listOf(takenCard.id)),
            takenCard = takenCard,
            playerIds = setOf("p1", "p2"),
            activePlayerId = "p1",
            canRoll = false,
        )
        return GameSnapshot(board = board, players = listOf(p1, p2))
    }

    private class FixedWheelRandom(private val index: Int) : GameRandom {
        override fun nextInt(from: Int, until: Int): Int = index.coerceIn(from, until - 1)
    }
}
