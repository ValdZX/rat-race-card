package ua.vald_zx.game.rat.race.card.shared

import kotlinx.serialization.Serializable

@Serializable
enum class GameDifficulty {
    /** Short lap, frequent paydays, generous credit: a table that finishes in an evening hour. */
    FAST,

    /** The reference pace every constant in the economy formula is written against. */
    STANDARD,

    /**
     * Long lap, rare paydays, dear expenses and tight credit, plus harsher market events.
     * A run of bad decisions ends in bankruptcy rather than a slow recovery.
     */
    HARDCORE,
}

/**
 * What the mode is worth on the clock before a board exists. Measured with [estimateGamePace] over
 * several world seeds, so a generated table lands near it and a hand-made one nearby.
 */
val GameDifficulty.expectedPace: GamePaceEstimate
    get() = when (this) {
        GameDifficulty.FAST -> GamePaceEstimate(innerTurns = 31, outerTurns = 25)
        GameDifficulty.STANDARD -> GamePaceEstimate(innerTurns = 52, outerTurns = 46)
        GameDifficulty.HARDCORE -> GamePaceEstimate(innerTurns = 86, outerTurns = 64)
    }

/** The seed decides the layout, and the layout swings a game by a third either way. */
val GameDifficulty.expectedTurns: IntRange
    get() = (expectedPace.totalTurns * 3 / 4)..(expectedPace.totalTurns * 27 / 20)

fun GameDifficulty.expectedMinutes(players: Int): IntRange {
    val turns = expectedTurns
    return GamePaceEstimate(innerTurns = turns.first).minutesFor(players)..
            GamePaceEstimate(innerTurns = turns.last).minutesFor(players)
}
