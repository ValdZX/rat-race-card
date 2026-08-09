package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.server.generation.planDeckSizes
import ua.vald_zx.game.rat.race.server.generation.planTracks
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A generated deck costs a text generation per card, so its size is a balance decision: thick enough that
 * a table rarely sees the same card twice, thin enough that the cards it never reaches are not paid for.
 */
class DeckSizePlanTest {

    @Test
    fun everyDeckIsPlayableAndNoneIsACatalogue() {
        GameDifficulty.entries.forEach { difficulty ->
            sizes(difficulty).forEach { (type, size) ->
                assertTrue(size in 14..120, "$difficulty: колода $type має $size карток")
            }
        }
    }

    @Test
    fun theRingDecidesHowThickADeckIs() {
        val fast = sizes(GameDifficulty.FAST)
        val hardcore = sizes(GameDifficulty.HARDCORE)

        assertTrue(
            hardcore.getValue(BoardCardType.Expenses) > fast.getValue(BoardCardType.Expenses) * 2,
            "хардкорне кільце повне витратних клітинок, а колода витрат така сама: $fast проти $hardcore",
        )
        assertTrue(
            hardcore.values.sum() > fast.values.sum(),
            "довша партія має потребувати більше карток: ${fast.values.sum()} проти ${hardcore.values.sum()}",
        )
    }

    @Test
    fun aDeckTheBoardBarelyDrawsStaysAtTheFloor() {
        assertEquals(
            14,
            sizes(GameDifficulty.FAST).getValue(BoardCardType.Deputy),
            "на швидкому колі клітинок депутата одиниці, а колода велика",
        )
    }

    @Test
    fun theSameBoardAsksForTheSameDecks() {
        assertEquals(sizes(GameDifficulty.STANDARD, seed = 7), sizes(GameDifficulty.STANDARD, seed = 7))
        assertTrue(
            sizes(GameDifficulty.STANDARD, seed = 7) != sizes(GameDifficulty.STANDARD, seed = 8),
            "seed міняє склад кільця, отже має міняти й товщину колод",
        )
    }

    @Test
    fun aGeneratedTableCostsFarLessThanTheAuthoredDecks() {
        GameDifficulty.entries.forEach { difficulty ->
            assertTrue(
                sizes(difficulty).values.sum() < AUTHORED_CARDS,
                "$difficulty просить ${sizes(difficulty).values.sum()} карток, а авторських лише $AUTHORED_CARDS",
            )
        }
    }

    private fun sizes(difficulty: GameDifficulty, seed: Long = 42): Map<BoardCardType, Int> =
        planDeckSizes(planTracks(BoardGeneration(enabled = true, theme = "тест", seed = seed), difficulty), difficulty)

    private companion object {
        const val AUTHORED_CARDS = 701
    }
}
