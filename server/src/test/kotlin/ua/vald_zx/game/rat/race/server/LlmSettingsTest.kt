package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.server.generation.configuredLlmProviders
import ua.vald_zx.game.rat.race.server.generation.configuredTextReviewer

import kotlin.test.Test
import kotlin.test.assertEquals

class LlmSettingsTest {

    @Test
    fun generationProvidersHaveWorkingDefaults() {
        val keys = mapOf(
            "GROQ_API_KEY" to "groq-key",
            "CEREBRAS_API_KEY" to "cerebras-key",
            "NVIDIA_API_KEY" to "nvidia-key",
            "MISTRAL_API_KEY" to "mistral-key",
            "OPENROUTER_API_KEY" to "openrouter-key",
        )

        val providers = configuredLlmProviders(keys::get)

        assertEquals(listOf("cerebras", "groq", "nvidia", "openrouter"), providers.map { it.name })
        assertEquals(
            listOf(
                "https://api.cerebras.ai/v1/chat/completions",
                "https://api.groq.com/openai/v1/chat/completions",
                "https://integrate.api.nvidia.com/v1/chat/completions",
                "https://openrouter.ai/api/v1/chat/completions",
            ),
            providers.map { it.url },
        )
        assertEquals(
            listOf(
                "gpt-oss-120b",
                "openai/gpt-oss-120b",
                "mistralai/mistral-medium-3.5-128b",
                "nvidia/nemotron-3-ultra-550b-a55b:free",
            ),
            providers.map { it.balanceModel },
        )
        assertEquals(
            listOf(
                "qwen-3.8-27b",
                "openai/gpt-oss-20b",
                "mistralai/mistral-small-24b-instruct-2501",
                "google/gemma-4-31b-it:free",
            ),
            providers.map { it.textModel },
        )
        assertEquals(listOf(false, false, false, true), providers.map { it.fallbackOnly })
    }

    @Test
    fun mistralIsConfiguredOnlyAsTheTextReviewer() {
        val configuration = mapOf(
            "MISTRAL_API_KEY" to "mistral-key",
        )

        assertEquals(emptyList(), configuredLlmProviders(configuration::get))
        val reviewer = configuredTextReviewer(configuration::get)

        assertEquals("mistral-reviewer", reviewer?.name)
        assertEquals("https://api.mistral.ai/v1/chat/completions", reviewer?.url)
        assertEquals("mistral-small-latest", reviewer?.textModel)
    }

    @Test
    fun everyNumberedGoogleAccountBecomesItsOwnPoolMember() {
        val configuration = mapOf(
            "LLM1_API_KEY" to "first-account",
            "LLM2_API_KEY" to "second-account",
            "LLM4_API_KEY" to "fourth-account",
            "CEREBRAS_API_KEY" to "cerebras-key",
        )

        val providers = configuredLlmProviders(configuration::get)

        assertEquals(listOf("gemini-1", "gemini-2", "gemini-4", "cerebras"), providers.map { it.name })
        assertEquals(
            listOf("first-account", "second-account", "fourth-account", "cerebras-key"),
            providers.map { it.key },
        )
        assertEquals(
            List(3) { "https://generativelanguage.googleapis.com/v1beta/openai/chat/completions" },
            providers.take(3).map { it.url },
        )
        assertEquals(List(3) { "gemini-4-hydrogen" }, providers.take(3).map { it.balanceModel })
        assertEquals(List(3) { "gemini-4-hydrogen" }, providers.take(3).map { it.textModel })
    }

    @Test
    fun numberedAccountsShareTheCommonSettingsAndCanOverrideThem() {
        val configuration = mapOf(
            "LLM1_API_KEY" to "first-account",
            "LLM2_API_KEY" to "second-account",
            "LLM_MODEL" to "shared-model",
            "LLM_PROVIDER_NAME" to "google",
            "LLM2_BALANCE_MODEL" to "own-model",
        )

        val providers = configuredLlmProviders(configuration::get)

        assertEquals(listOf("google-1", "google-2"), providers.map { it.name })
        assertEquals(listOf("shared-model", "own-model"), providers.map { it.balanceModel })
        assertEquals(listOf("shared-model", "shared-model"), providers.map { it.textModel })
    }

    @Test
    fun theSingleKeyConfigurationKeepsWorkingBesideNumberedAccounts() {
        val configuration = mapOf(
            "LLM_API_KEY" to "legacy-account",
            "LLM1_API_KEY" to "first-account",
        )

        val providers = configuredLlmProviders(configuration::get)

        assertEquals(listOf("gemini", "gemini-1"), providers.map { it.name })
        assertEquals(listOf("legacy-account", "first-account"), providers.map { it.key })
    }

    @Test
    fun builtInProviderModelsCanBeOverridden() {
        val configuration = mapOf(
            "GROQ_API_KEY" to "groq-key",
            "GROQ_MODEL" to "custom-model",
        )

        val provider = configuredLlmProviders(configuration::get).single()

        assertEquals("custom-model", provider.balanceModel)
        assertEquals("custom-model", provider.textModel)
    }
}
