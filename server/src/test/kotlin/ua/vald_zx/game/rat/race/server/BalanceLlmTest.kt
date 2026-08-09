package ua.vald_zx.game.rat.race.server

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.server.generation.ChatCompletion
import ua.vald_zx.game.rat.race.server.generation.LlmAnchorGenerator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class BalanceLlmTest {
    private val anchorJson = Json { encodeDefaults = true }
    private val world = BoardGeneration(
        enabled = true,
        theme = "підводна цивілізація",
        locality = "Маріанська западина",
        epoch = "2600 рік",
        seed = 41,
    )

    @Test
    fun llmSetsOnlyTheAnchorOfTheWorld() = runTest {
        val prompts = mutableListOf<String>()
        val chat = ChatCompletion { _, user ->
            prompts += user
            anchorJson.encodeToString(testAnchor())
        }

        val anchor = LlmAnchorGenerator(chat).generate(world)

        assertEquals(testAnchor(), anchor)
        assertEquals(1, prompts.size, "економіка більше не потребує другого виклику")
        val prompt = prompts.single()
        assertTrue(prompt.contains("підводна цивілізація"))
        assertTrue(prompt.contains("Маріанська западина"))
        assertTrue(prompt.contains("2600 рік"))
        assertTrue(prompt.contains("salaries"))
        assertTrue(prompt.contains("currency"))
        assertTrue(prompt.contains("shares"))
        assertTrue(prompt.contains("dials"))
        assertTrue(prompt.contains("inequality"))
        assertTrue(prompt.contains("costOfLiving"))
    }

    @Test
    fun theAnchorPromptNoLongerCarriesDerivedNumbers() = runTest {
        val prompts = mutableListOf<String>()
        val chat = ChatCompletion { _, user ->
            prompts += user
            anchorJson.encodeToString(testAnchor())
        }

        LlmAnchorGenerator(chat).generate(world)

        val prompt = prompts.single()
        listOf(
            "smallBusinessPrices",
            "eventLandPricePercentages",
            "chanceWeights",
            "deputyCardPrice",
            "victoryMinimumAccountBalance",
        ).forEach { field ->
            assertTrue(!prompt.contains(field), "промпт усе ще просить $field")
        }
    }

    @Test
    fun everythingWorldSpecificComesAfterTheReusableStaticPrefix() = runTest {
        val prompts = mutableListOf<String>()
        val chat = ChatCompletion { _, user ->
            prompts += user
            anchorJson.encodeToString(testAnchor())
        }
        val otherWorld = world.copy(theme = "місто на кільцях Сатурна", locality = "Титан", seed = 7)

        LlmAnchorGenerator(chat).generate(world)
        LlmAnchorGenerator(chat).generate(otherWorld)

        val (first, second) = prompts
        assertTrue(
            first.indexOf("Theme:") > first.indexOf("\"dials\""),
            "the world description must follow the schema, not precede it",
        )
        assertTrue(first.commonPrefixWith(second).length > 1_000)
    }

    @Test
    fun anAnchorWithTooFewSalariesIsRegenerated() = runTest {
        var attempts = 0
        val chat = ChatCompletion { _, _ ->
            attempts += 1
            if (attempts == 1) {
                anchorJson.encodeToString(testAnchor(salaries = listOf(300, 400, 500)))
            } else {
                anchorJson.encodeToString(testAnchor())
            }
        }

        assertEquals(testAnchor(), LlmAnchorGenerator(chat).generate(world))
        assertEquals(2, attempts)
    }

    @Test
    fun aDialOutsideTheScaleIsRegenerated() = runTest {
        var attempts = 0
        val chat = ChatCompletion { _, _ ->
            attempts += 1
            if (attempts == 1) {
                anchorJson.encodeToString(testAnchor(dials = neutralDials().copy(corruption = 9)))
            } else {
                anchorJson.encodeToString(testAnchor())
            }
        }

        assertEquals(testAnchor(), LlmAnchorGenerator(chat).generate(world))
        assertEquals(2, attempts)
    }

    @Test
    fun theRejectionReasonReachesTheNextAttempt() = runTest {
        val prompts = mutableListOf<String>()
        var attempts = 0
        val chat = ChatCompletion { _, user ->
            prompts += user
            attempts += 1
            if (attempts == 1) {
                anchorJson.encodeToString(testAnchor(currency = "dollars"))
            } else {
                anchorJson.encodeToString(testAnchor())
            }
        }

        LlmAnchorGenerator(chat).generate(world)

        assertTrue(prompts.last().contains("Previous response rejected"), prompts.last())
    }

    @Test
    fun aHopelessProviderFailsInsteadOfLoopingForever() = runTest {
        val chat = ChatCompletion { _, _ -> "not json at all" }

        val failure = assertFailsWith<IllegalStateException> { LlmAnchorGenerator(chat).generate(world) }

        assertTrue(failure.message.orEmpty().contains("anchor"), failure.message.orEmpty())
    }

    @Test
    fun theWholeEconomyStillArrivesWithoutASecondCall() = runTest {
        val chat = ChatCompletion { _, _ -> anchorJson.encodeToString(testAnchor(dials = extremeDials())) }

        val anchor = LlmAnchorGenerator(chat).generate(world)

        assertEquals(extremeDials(), anchor.dials)
    }

    private fun extremeDials() = EconomyDials(
        inequality = EconomyDials.MAX,
        creditAvailability = EconomyDials.MIN,
        corruption = EconomyDials.MAX,
        volatility = EconomyDials.MAX,
        costOfLiving = EconomyDials.MIN,
    )
}
