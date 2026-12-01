package ua.vald_zx.game.rat.race.server

import kotlinx.datetime.LocalDateTime
import ua.vald_zx.game.rat.race.card.shared.*
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class CloneBoardTest {

    @Test
    fun cloningReadyGeneratedWorldPreservesContentAndResetsSessionState() {
        val balance = testBalance()
        val source = Board(
            id = "source-id",
            name = "Cyberpunk Kyiv",
            loanLimit = 12_000,
            businessLimit = 4,
            createDateTime = LocalDateTime(2026, 1, 1, 10, 0),
            cards = mapOf(
                BoardCardType.SmallBusiness to listOf(1),
                BoardCardType.Expenses to listOf(1, 2),
            ),
            discard = mapOf(
                BoardCardType.SmallBusiness to listOf(2),
            ),
            takenCard = CardLink(BoardCardType.SmallBusiness, 3),
            playerIds = setOf("p1", "p2"),
            activePlayerId = "p1",
            moveCount = 17,
            winnerId = "p1",
            purchasedDreamIds = setOf("dream-1"),
            economy = EconomyIndex(period = 3, priceIndexPercent = 115),
            paceEstimate = GamePaceEstimate(innerTurns = 42, outerTurns = 30),
            generation = BoardGeneration(enabled = true, theme = "Cyberpunk", locality = "Kyiv", seed = 99L),
            generatedCards = mapOf(
                BoardCardType.SmallBusiness to mapOf(
                    1 to BoardCard.SmallBusiness("A", "Desc A", 1_000, 100),
                    2 to BoardCard.SmallBusiness("B", "Desc B", 2_000, 200),
                    3 to BoardCard.SmallBusiness("C", "Desc C", 3_000, 300),
                ),
                BoardCardType.Expenses to mapOf(
                    1 to BoardCard.Expenses("E1", "100", 100, PayerType.ALL),
                    2 to BoardCard.Expenses("E2", "200", 200, PayerType.ALL),
                ),
            ),
            generatedProfessions = listOf(
                ProfessionCard(
                    id = 1,
                    name = "Hacker",
                    salary = 2_000,
                    rent = 400,
                    food = 300,
                    cloth = 100,
                    transport = 100,
                    phone = 50,
                    gender = Gender.MALE,
                ),
            ),
            generatedTexts = mapOf(
                "uk" to GeneratedText(
                    professions = mapOf(1 to "Хакер"),
                    professionDescriptions = mapOf(1 to "Пише код у неоновому підвалі"),
                ),
                "en" to GeneratedText(
                    professions = mapOf(1 to "Hacker"),
                    professionDescriptions = mapOf(1 to "Writes code in a neon basement"),
                ),
            ),
            generationProgress = BoardGenerationProgress(
                stage = BoardGenerationStage.READY,
                completed = 1,
                total = 1,
                playable = true,
                requestCount = 12,
                totalTokens = 50_000,
            ),
            generatedBalance = balance,
            difficulty = GameDifficulty.HARDCORE,
        )

        val cloned = source.cloneWorld(
            newId = "cloned-id",
            newName = "Cyberpunk Kyiv #2",
            createdAt = LocalDateTime(2026, 2, 1, 12, 0),
            random = Random(42),
        )

        assertEquals("cloned-id", cloned.id)
        assertEquals("Cyberpunk Kyiv #2", cloned.name)
        assertEquals(source.generatedBalance, cloned.generatedBalance)
        assertEquals(source.generatedCards, cloned.generatedCards)
        assertEquals(source.generatedProfessions, cloned.generatedProfessions)
        assertEquals(source.generatedTexts, cloned.generatedTexts)
        assertEquals(source.paceEstimate, cloned.paceEstimate)
        assertEquals(source.difficulty, cloned.difficulty)
        assertTrue(cloned.generationProgress.isReady)
        assertTrue(cloned.generationProgress.isPlayable)
        assertEquals(setOf(1, 2, 3), cloned.cards.getValue(BoardCardType.SmallBusiness).toSet())
        assertEquals(setOf(1, 2), cloned.cards.getValue(BoardCardType.Expenses).toSet())
        assertTrue(cloned.discard.isEmpty())
        assertTrue(cloned.playerIds.isEmpty())
        assertEquals("", cloned.activePlayerId)
        assertEquals(0, cloned.moveCount)
        assertNull(cloned.winnerId)
        assertNull(cloned.takenCard)
        assertTrue(cloned.purchasedDreamIds.isEmpty())
        assertEquals(EconomyIndex(), cloned.economy)
    }

    @Test
    fun cloningRejectsNonGeneratedOrIncompleteWorlds() {
        val standard = Board(
            id = "std",
            name = "Standard",
            loanLimit = 10_000,
            businessLimit = 3,
            createDateTime = LocalDateTime(2026, 1, 1, 0, 0),
            cards = emptyMap(),
        )
        val inProgress = standard.copy(
            generation = BoardGeneration(enabled = true, theme = "Space"),
            generationProgress = BoardGenerationProgress(stage = BoardGenerationStage.TEXTS, playable = true),
        )

        assertFailsWith<IllegalStateException> {
            standard.cloneWorld("c1", "Copy", LocalDateTime(2026, 1, 2, 0, 0))
        }
        assertFailsWith<IllegalStateException> {
            inProgress.cloneWorld("c2", "Copy", LocalDateTime(2026, 1, 2, 0, 0))
        }
    }
}
