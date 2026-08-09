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
 * several world seeds, so a generated table lands inside its own range and a hand-made one nearby.
 */
val GameDifficulty.expectedTurns: IntRange
    get() = when (this) {
        GameDifficulty.FAST -> 50..65
        GameDifficulty.STANDARD -> 75..110
        GameDifficulty.HARDCORE -> 125..225
    }

fun GameDifficulty.expectedMinutes(players: Int): IntRange {
    val turns = expectedTurns
    return GamePaceEstimate(innerTurns = turns.first).minutesFor(players)..
            GamePaceEstimate(innerTurns = turns.last).minutesFor(players)
}
