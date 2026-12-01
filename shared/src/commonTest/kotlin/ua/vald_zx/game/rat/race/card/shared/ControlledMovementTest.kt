package ua.vald_zx.game.rat.race.card.shared

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class ControlledMovementTest {

    @Test
    fun innerTrackKeepsASingleDie() {
        val board = board()

        assertEquals(listOf(RollChoice()), board.rollChoices(player(track = CoreTrackIds.Inner)))
        assertRejected(snapshot(player(track = CoreTrackIds.Inner)), RollChoice(dice = 2))
    }

    @Test
    fun outerTrackRollsTwoDiceAndMovesByTheirSum() {
        val initial = snapshot(player(track = CoreTrackIds.Outer, position = 1))
        val engine = GameEngine(SequenceRandom(3, 5))

        val rolled = engine.execute(initial, roll(initial, RollChoice(dice = 2))).applied()
        assertEquals(8, rolled.snapshot.board.dice)
        assertEquals(5, rolled.snapshot.board.extraDie)

        val moved = engine.execute(rolled.snapshot, completeRoll(rolled.snapshot)).applied()
        assertEquals(9, moved.snapshot.player(OWNER).location.position)
    }

    @Test
    fun declinedCarBonusMovesOnlyByTheDie() {
        val withCar = player(track = CoreTrackIds.Inner, position = 1).copy(cars = 1)
        val withBonus = GameEngine(SequenceRandom(4)).rollAndMove(snapshot(withCar), RollChoice(useMovementBonus = true))
        val withoutBonus = GameEngine(SequenceRandom(4)).rollAndMove(snapshot(withCar), RollChoice(useMovementBonus = false))

        assertEquals(1 + 4 + withCar.config.carMovementBonus, withBonus.player(OWNER).location.position)
        assertEquals(1 + 4, withoutBonus.player(OWNER).location.position)
    }

    @Test
    fun thereIsNothingToDeclineWithoutAVehicleOrPet() {
        val walker = player(track = CoreTrackIds.Inner)

        assertFalse(board().canDeclineMovementBonus(walker))
        assertRejected(snapshot(walker), RollChoice(useMovementBonus = false))
    }

    @Test
    fun boardsWithoutTheFeatureRollTheClassicWay() {
        val classic = board().copy(contentPackVersions = coreContentPackVersions())
        val traveller = player(track = CoreTrackIds.Outer).copy(cars = 1)

        assertEquals(listOf(RollChoice()), classic.rollChoices(traveller))
    }

    @Test
    fun landingChanceFollowsTheDiceDistribution() {
        val board = board()
        val traveller = player(track = CoreTrackIds.Outer, position = 1)

        assertEquals(1.0 / 6, board.landingChance(traveller, 4, RollChoice(dice = 1)))
        assertEquals(6.0 / 36, board.landingChance(traveller, 8, RollChoice(dice = 2)))
        assertEquals(0.0, board.landingChance(traveller, 8, RollChoice(dice = 1)))
    }

    @Test
    fun aDreamOutOfOneDieReachIsAimedWithTwoDice() {
        val traveller = player(track = CoreTrackIds.Outer, position = 1)

        assertEquals(RollChoice(dice = 2), board().bestRollTowards(traveller, targetPosition = 8))
        assertEquals(RollChoice(dice = 1), board().bestRollTowards(traveller, targetPosition = 3))
    }

    private fun GameEngine.rollAndMove(initial: GameSnapshot, choice: RollChoice): GameSnapshot {
        val rolled = execute(initial, roll(initial, choice)).applied()
        return execute(rolled.snapshot, completeRoll(rolled.snapshot)).applied().snapshot
    }

    private fun assertRejected(initial: GameSnapshot, choice: RollChoice) {
        val execution = GameEngine(SequenceRandom(1)).execute(initial, roll(initial, choice))
        assertEquals(GameCommandRejection.ROLL_NOT_ALLOWED, assertIs<GameExecution.Rejected>(execution).reason)
    }

    private fun roll(snapshot: GameSnapshot, choice: RollChoice) = envelope(
        snapshot,
        "roll-${choice.dice}-${choice.useMovementBonus}",
        GameCommand.RollDice("nonce", choice.dice, choice.useMovementBonus),
    )

    private fun completeRoll(snapshot: GameSnapshot) = envelope(snapshot, "complete", GameCommand.CompleteRoll)

    private fun envelope(snapshot: GameSnapshot, id: String, command: GameCommand) = GameCommandEnvelope(
        commandId = id,
        boardId = snapshot.board.id,
        playerId = OWNER,
        expectedRevision = snapshot.board.revision,
        command = command,
    )

    private fun snapshot(owner: Player) = GameSnapshot(board(), listOf(owner, player(id = "other")))

    private fun board() = Board(
        id = "board",
        name = "Board",
        loanLimit = 100_000,
        businessLimit = 3,
        createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
        cards = emptyMap(),
        playerIds = setOf(OWNER, "other"),
        activePlayerId = OWNER,
    )

    private fun player(
        id: String = OWNER,
        track: TrackId = CoreTrackIds.Inner,
        position: Int = 1,
    ) = Player(
        id = id,
        boardId = "board",
        attrs = PlayerAttributes(color = 0),
        location = PlayerLocation(position = position, trackId = track),
    )

    private fun GameExecution.applied(): RuleResult = assertIs<GameExecution.Applied>(this).result

    private fun GameSnapshot.player(id: String): Player = players.first { it.id == id }

    private class SequenceRandom(vararg values: Int) : GameRandom {
        private val queue = ArrayDeque(values.toList())
        override fun nextInt(from: Int, until: Int): Int = queue.removeFirstOrNull() ?: from
    }

    private companion object {
        const val OWNER = "owner"
    }
}
