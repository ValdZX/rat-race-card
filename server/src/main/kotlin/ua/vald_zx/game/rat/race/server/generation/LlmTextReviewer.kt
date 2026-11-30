package ua.vald_zx.game.rat.race.server.generation

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import ua.vald_zx.game.rat.race.card.shared.CardText
import ua.vald_zx.game.rat.race.card.shared.generatedLocales

internal data class RejectedText(
    val localized: Map<String, CardText>,
    val reason: String? = null,
)

internal fun interface TextReviewer {
    suspend fun review(kind: String, candidates: Map<Int, Map<String, CardText>>): Map<Int, String>
}

internal suspend fun TextReviewer.rejectedIds(
    kind: String,
    candidates: Map<Int, Map<String, CardText>>,
): Set<Int> = review(kind, candidates).keys

internal object AcceptAllTextReviewer : TextReviewer {
    override suspend fun review(
        kind: String,
        candidates: Map<Int, Map<String, CardText>>,
    ): Map<Int, String> = emptyMap()
}

internal class LlmTextReviewer(
    private val chat: ChatCompletion,
) : TextReviewer {

    private val json = Json { ignoreUnknownKeys = true }

    override suspend fun review(
        kind: String,
        candidates: Map<Int, Map<String, CardText>>,
    ): Map<Int, String> {
        if (candidates.isEmpty()) return emptyMap()
        val answer = runCatching {
            chat.complete(
                system = REVIEW_SYSTEM_PROMPT,
                user = reviewPrompt(kind, candidates),
            )
        }.onFailure { failure ->
            llmLogger.warn("LLM text review failed open: ${failure.message}")
        }.getOrNull() ?: return emptyMap()
        val review = runCatching {
            val start = answer.indexOf('{')
            val end = answer.lastIndexOf('}')
            check(start >= 0 && end > start) { "review is not a JSON object" }
            json.parseToJsonElement(answer.substring(start, end + 1)).jsonObject
        }.onFailure { failure ->
            llmLogger.warn("LLM text review returned invalid JSON and failed open: ${failure.message}")
        }.getOrNull() ?: return emptyMap()
        val invalidIds = runCatching {
            val values = checkNotNull(review["invalidIds"]) { "invalidIds is missing" }.jsonArray
            values.mapNotNull { value ->
                value.jsonPrimitive.intOrNull ?: value.jsonPrimitive.contentOrNull?.toIntOrNull()
            }.toSet()
        }.onFailure { failure ->
            llmLogger.warn("LLM text review omitted invalidIds and failed open: ${failure.message}")
        }.getOrNull() ?: return emptyMap()
        val reasons = runCatching {
            review["reasons"]?.jsonObject?.entries?.mapNotNull { (key, value) ->
                val id = key.toIntOrNull() ?: return@mapNotNull null
                val reason = value.jsonPrimitive.contentOrNull?.trim().orEmpty()
                id to reason
            }?.toMap().orEmpty()
        }.getOrDefault(emptyMap())
        val rejected = invalidIds.intersect(candidates.keys).associateWith { id -> reasons[id].orEmpty() }
        if (rejected.isNotEmpty()) {
            llmLogger.warn("LLM text reviewer rejected $kind IDs: ${rejected.keys.sorted()}")
        }
        return rejected
    }

    private fun reviewPrompt(
        kind: String,
        candidates: Map<Int, Map<String, CardText>>,
    ): String = buildString {
        append("Content type: $kind. Review every object independently.\n")
        append("Candidates:\n")
        append(buildJsonArray {
            candidates.toSortedMap().forEach { (id, localized) ->
                add(buildJsonObject {
                    put("id", id)
                    generatedLocales.forEach { locale ->
                        val text = localized.getValue(locale)
                        put(locale, buildJsonObject {
                            put("name", text.name)
                            put("description", text.description)
                        })
                    }
                })
            }
        })
    }
}

private const val REVIEW_SYSTEM_PROMPT = """You are a strict bilingual editor for an economic board game.
Review each candidate independently. Reject an ID when Ukrainian is Russian, mixed with Russian, unnatural,
or meaningless; when English is unnatural or meaningless; or when uk and en convey materially different meanings.
Names must identify something specific and descriptions must describe a coherent situation. Reject only confident
quality problems, not harmless stylistic preferences. Return only JSON: {"invalidIds":[number],"reasons":{"number":"short reason"}}."""

