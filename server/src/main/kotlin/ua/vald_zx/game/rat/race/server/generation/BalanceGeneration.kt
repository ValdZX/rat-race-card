package ua.vald_zx.game.rat.race.server.generation

import io.ktor.util.logging.KtorSimpleLogger
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.EconomyDials
import ua.vald_zx.game.rat.race.card.shared.GeneratedAnchor

internal fun llmAnchorGenerator(
    onUsage: suspend (LlmTokenUsage) -> Unit = {},
    onQuota: suspend (LlmQuotaSnapshot) -> Unit = {},
    onRetry: suspend (LlmRetryWait) -> Unit = {},
    onFailed: suspend () -> Unit = {},
) = LlmAnchorGenerator(
    chat = LlmSettings.balanceChat(anchorResponseFormat, onUsage, onQuota, onRetry, onFailed),
)

internal class LlmAnchorGenerator(private val chat: ChatCompletion) {

    private val json = Json { ignoreUnknownKeys = true }

    suspend fun generate(world: BoardGeneration): GeneratedAnchor {
        var lastError: Throwable? = null
        repeat(MAX_ANCHOR_ATTEMPTS) { attempt ->
            val answer = chat.complete(ANCHOR_SYSTEM_PROMPT, anchorUserPrompt(world, lastError?.message))
            if (answer == null) {
                lastError = IllegalStateException("LLM did not return an anchor")
                balanceLogger.warn("Anchor attempt ${attempt + 1} returned no response")
                return@repeat
            }
            val anchor = runCatching {
                json.decodeFromJsonElement<GeneratedAnchor>(
                    json.parseToJsonElement(answer.jsonObject()).jsonObject,
                ).also { it.validate() }
            }
                .onFailure {
                    lastError = it
                    balanceLogger.warn("Anchor attempt ${attempt + 1} rejected: ${it.message}")
                }
                .getOrNull() ?: return@repeat
            return anchor
        }
        val reason = lastError?.message?.substringBefore('\n').orEmpty()
        throw IllegalStateException(
            "LLM failed to generate a valid economy anchor${reason.takeIf { it.isNotBlank() }?.let { ": $it" }.orEmpty()}",
            lastError,
        )
    }

    private fun anchorUserPrompt(world: BoardGeneration, previousError: String?) = buildString {
        append(ANCHOR_PROMPT_PREFIX)
        append(anchorWorldPrompt(world))
        previousError?.takeIf { it.isNotBlank() }?.let { error ->
            append("Previous response rejected: ${error.substringBefore('\n')}. Fix it in a new complete response.\n")
        }
        append("Return the anchor of this world as the JSON object described above.\n")
    }

    private fun String.jsonObject(): String {
        val start = indexOf('{')
        val end = lastIndexOf('}')
        check(start in 0..<end) { "LLM anchor is not a JSON object" }
        return substring(start, end + 1)
    }
}

internal fun GeneratedAnchor.validate() {
    salaries.distinct().requireAmounts("salaries", MIN_SALARY_COUNT)
    check(salaries.distinct().size == salaries.size) { "salaries contains duplicates" }
    check(salaries.min() >= MIN_POOREST_SALARY) {
        "The lowest salary ${salaries.min()} is too small to split into living expenses; " +
                "keep the scale at or above $MIN_POOREST_SALARY"
    }
    check(salaries.median() <= MAX_MEDIAN_SALARY) {
        "The median salary ${salaries.median()} is so large that winning would cost more than the game can " +
                "count; keep it at or below $MAX_MEDIAN_SALARY"
    }
    currency.requireCurrency()
    shares.requireMarket()
    with(dials) {
        listOf(
            "inequality" to inequality,
            "creditAvailability" to creditAvailability,
            "corruption" to corruption,
            "volatility" to volatility,
            "costOfLiving" to costOfLiving,
        ).forEach { (name, value) ->
            check(value in EconomyDials.MIN..EconomyDials.MAX) {
                "$name must be between ${EconomyDials.MIN} and ${EconomyDials.MAX}, got $value"
            }
        }
    }
    style?.let { s ->
        val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")
        check(hexRegex.matches(s.accentHex)) { "style.accentHex must be #RRGGBB, got ${s.accentHex}" }
        check(hexRegex.matches(s.brassHex)) { "style.brassHex must be #RRGGBB, got ${s.brassHex}" }
        check(hexRegex.matches(s.surfaceHex)) { "style.surfaceHex must be #RRGGBB, got ${s.surfaceHex}" }
        check(s.soundPack in setOf("classic", "soft", "tech", "modern", "retro")) {
            "style.soundPack must be one of classic, soft, tech, modern, retro; got ${s.soundPack}"
        }
    }
}

internal fun GeneratedAnchor.normalized(): GeneratedAnchor = copy(salaries = salaries.distinct().sorted())

private const val MAX_ANCHOR_ATTEMPTS = 3
private val balanceLogger = KtorSimpleLogger("BalanceLlm")

private fun anchorWorldPrompt(world: BoardGeneration) = buildString {
    val described = listOfNotNull(
        world.prompt.ifBlank { null }?.let { "World concept: $it." },
        world.theme.ifBlank { null }?.let { "Theme: $it." },
        world.locality.ifBlank { null }?.let { "Location: $it." },
        world.epoch.ifBlank { null }?.let { "Era: $it." },
    )
    if (described.isEmpty()) {
        appendLine("World: an ordinary modern city.")
    } else {
        described.forEach(::appendLine)
    }
    append("World seed: ${world.seed}.\n")
}

private val ANCHOR_PROMPT_PREFIX: String by lazy {
    buildString {
        append(ANCHOR_REQUIREMENTS)
        append("Return exactly this structure:\n")
        appendLine(ANCHOR_SCHEMA)
    }
}

private val ANCHOR_SYSTEM_PROMPT = buildString {
    append("You set the money scale and the economic mood of a described world for an economic board game. ")
    append("Return one JSON object only, without markdown. ")
    append("Every price in the game is derived from your salary scale by formula, so the scale must fit the world naturally. ")
    append("Generate world-specific companies with stable ASCII ids, short tickers, and natural names in every requested language.")
}

private val ANCHOR_REQUIREMENTS = """
A player earns a salary once per lap and starts with no cash. Every other amount in this economy is computed from your answer, so only these fields are yours.
Required constraints:
- salaries: at least $MIN_SALARY_COUNT unique positive amounts, from a modest profession to a wealthy one, all in the same currency. The median of this list becomes the unit every price is measured in, so keep it between $MIN_POOREST_SALARY and $MAX_MEDIAN_SALARY.
- The lowest salary is at least $MIN_POOREST_SALARY and must comfortably cover its own rent, food, cloth, transport, and phone, which together take up to 60 percent of it.
- currency: the short symbol or abbreviation money is written with in this world, 1..$MAX_CURRENCY_LENGTH characters, matching the era and the location. Prefer a real symbol where the setting has one (${'$'}, €, £, ₴, ¥); invent a fitting short one for a fictional or historical setting. No digits, no spaces, no explanatory words.
- shares: at least 6 unique companies; every id, ticker, uk name, and en name is unique. Each id matches [a-z][a-z0-9_-]{1,31}; each ticker has 2..8 non-whitespace characters.
- Every share carries a sector from exactly this list: core.energy, core.industry, core.consumer, core.realty, core.agro, core.tech. Use at least $MIN_SHARE_SECTORS different sectors, and never put all but one company in the same sector.
- dials: five integers from ${EconomyDials.MIN} to ${EconomyDials.MAX} describing the mood of this economy, where ${EconomyDials.NEUTRAL} is ordinary. They bend the derived prices, so answer them from the world, not from habit:
  - inequality: how far the dearest business stands above the cheapest one.
  - creditAvailability: how generous the credit limit is and how cheap borrowing is.
  - corruption: how frequent, how expensive and how rewarding corrupt deals are.
  - volatility: how violent market crashes are and how often fortunes swing.
  - costOfLiving: what share of a salary ordinary living eats.
- worldBible: 4..6 short, vivid world-building anchors (districts, local landmarks, factions, recurring slang or cultural quirks) in English so every generated deck shares one cohesive world.
- style: visual & audio theme tailored to this location, era, and theme:
  - accentHex: signature accent color in #RRGGBB format (vivid, expressive of the setting).
  - brassHex: secondary highlight/gold color in #RRGGBB format.
  - surfaceHex: atmospheric base tint in #RRGGBB format (e.g. dusty terracotta for Mars, deep indigo for cyberpunk, warm mahogany for historical).
  - soundPack: best matching audio pack from exactly: classic, soft, tech, modern, retro.
Light contextual humor is welcome in company names.
""".trimIndent() + "\n"

private val ANCHOR_SCHEMA = """
{"salaries":[...],"currency":"...","shares":[{"id":"ascii_id","ticker":"CODE","names":{"uk":"...","en":"..."},"sector":"core.energy"}],"dials":{"inequality":3,"creditAvailability":3,"corruption":3,"volatility":3,"costOfLiving":3},"worldBible":["..."],"style":{"accentHex":"#RRGGBB","brassHex":"#RRGGBB","surfaceHex":"#RRGGBB","soundPack":"classic"}}
""".trimIndent()
