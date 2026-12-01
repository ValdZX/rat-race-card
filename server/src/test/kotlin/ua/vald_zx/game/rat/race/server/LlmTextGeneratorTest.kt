package ua.vald_zx.game.rat.race.server

import ua.vald_zx.game.rat.race.server.generation.*

import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.CardText
import ua.vald_zx.game.rat.race.card.shared.Dream
import ua.vald_zx.game.rat.race.card.shared.GeneratedText
import ua.vald_zx.game.rat.race.card.shared.GenerationQuotaType
import ua.vald_zx.game.rat.race.card.shared.PayerType
import ua.vald_zx.game.rat.race.card.shared.ShopType
import java.net.InetSocketAddress
import java.time.Instant
import java.util.Collections
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LlmTextGeneratorTest {

    private val world = BoardGeneration(enabled = true, theme = "космічна колонія", seed = 7)
    private val cards = BoardGenerator(world, testBalance()).generate(mapOf(BoardCardType.SmallBusiness to 4))
    private val professions = BoardGenerator(world, testBalance()).generateProfessions()

    private class FakeChat(val answer: (String) -> String?) : ChatCompletion {
        val prompts: MutableList<String> = Collections.synchronizedList(mutableListOf())

        override suspend fun complete(system: String, user: String): String? {
            prompts += user
            return answer(user)
        }
    }

    private fun poolMember(
        name: String,
        completion: ChatCompletion,
        fallbackOnly: Boolean = false,
    ) = LlmProviderPool.Member(
        provider = name,
        model = "model",
        completion = completion,
        fallbackOnly = fallbackOnly,
    )

    private companion object {
        const val ANGLE_MARKER = "narrative angle: "
    }

    private fun answerFor(user: String): String {
        val ids = promptIds(user)
        return ids.joinToString(
            prefix = "```json\n[",
            postfix = "]\n```",
        ) { localizedItem(it) }
    }

    private fun localizedItem(id: String): String =
        """{"id":$id,"uk":{"name":"Назва $id","description":"Опис $id"},"en":{"name":"Name $id","description":"Description $id"}}"""

    private fun promptIds(user: String): List<String> = Regex("^(\\d+)\\. ", RegexOption.MULTILINE)
        .findAll(user)
        .map { it.groupValues[1] }
        .toList()

    @Test
    fun oneRequestCreatesBothLocales() = runTest {
        val chat = FakeChat(::answerFor)
        val generated = LlmTextGenerator(chat).generateComplete(world, cards, professions)

        val ukDeck = generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness)
        val enDeck = generated.getValue("en").cards.getValue(BoardCardType.SmallBusiness)
        assertEquals((1..4).toSet(), ukDeck.keys)
        assertEquals("Назва 1", ukDeck.getValue(1).name)
        assertEquals("Name 1", enDeck.getValue(1).name)
        assertEquals(professions.map { it.id }.toSet(), generated.getValue("uk").professions.keys)
        assertEquals(professions.map { it.id }.toSet(), generated.getValue("en").professionDescriptions.keys)
    }

    @Test
    fun professionsFinishAndUnlockPlayabilityBeforeCardDecksAndOuterRingFollowsInnerRing() = runTest {
        val multiDeckCards = BoardGenerator(world, testBalance()).generate(
            mapOf(
                BoardCardType.SmallBusiness to 2,
                BoardCardType.BigBusiness to 2,
            )
        )
        val events = Collections.synchronizedList(mutableListOf<String>())
        val chat = FakeChat { user ->
            val tag = when {
                user.contains("Professions:\n") -> "professions"
                user.contains("small business") -> "small_business"
                user.contains("big business") -> "big_business"
                else -> "other"
            }
            events += tag
            promptIds(user).joinToString(prefix = "[", postfix = "]") { id ->
                """{"id":$id,"uk":{"name":"$tag Назва $id","description":"$tag Опис $id"},"en":{"name":"$tag Name $id","description":"$tag Description $id"}}"""
            }
        }

        LlmTextGenerator(chat).generateComplete(
            world = world,
            cards = multiDeckCards,
            professions = professions.take(2),
            onProfessionsReady = { readyTexts ->
                events += "playable"
                assertEquals(setOf(1, 2), readyTexts.getValue("uk").professions.keys)
                assertTrue(readyTexts.getValue("uk").cards.isEmpty())
            },
        )

        val playableIndex = events.indexOf("playable")
        val smallIndex = events.indexOf("small_business")
        val bigIndex = events.indexOf("big_business")
        assertTrue(playableIndex > 0, "professions must run before playable")
        assertTrue(smallIndex > playableIndex, "inner-ring cards must run after playable")
        assertTrue(bigIndex > smallIndex, "outer-ring cards must run after inner-ring cards")
    }

    @Test
    fun reviewerRejectsBadLanguageAndTheGeneratorRetriesIt() = runTest {
        var request = 0
        val chat = FakeChat { user ->
            request += 1
            answerFor(user).let { answer ->
                if (request == 1) answer.replace("Назва 1", "Название 1") else answer
            }
        }
        val reviewer = TextReviewer { _, candidates ->
            candidates.filterValues { localized ->
                localized.getValue("uk").name.startsWith("Название")
            }.mapValues { "Russian text" }
        }

        val generated = LlmTextGenerator(chat = chat, reviewer = reviewer)
            .generateComplete(world, cards, emptyList(), worldBible = listOf("Neon Harbor district"))

        assertEquals(
            "Назва 1",
            generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).getValue(1).name,
        )
        assertTrue(chat.prompts.size >= 2)
        assertTrue(chat.prompts.first().contains("Neon Harbor district"))
        assertTrue(chat.prompts[1].contains("Russian text"))
    }

    @Test
    fun llmReviewerReadsRejectedIdsFromStructuredJson() = runTest {
        val reviewer = LlmTextReviewer(ChatCompletion { _, _ ->
            """{"invalidIds":[2],"reasons":{"2":"Russian text"}}"""
        })
        val candidates = (1..2).associateWith { id ->
            mapOf(
                "uk" to CardText("Назва $id", "Опис $id"),
                "en" to CardText("Name $id", "Description $id"),
            )
        }

        assertEquals(setOf(2), reviewer.rejectedIds("cards", candidates))
    }

    @Test
    fun completeGenerationReportsEveryBatch() = runTest {
        val progress = mutableListOf<Pair<Int, Int>>()
        LlmTextGenerator(FakeChat(::answerFor)).generateComplete(
            world = world,
            cards = cards,
            professions = professions,
        ) { _, completed, total, _ -> progress += completed to total }

        assertEquals(progress.last().second, progress.last().first)
    }

    @Test
    fun theWorldAndBothLanguagesReachThePrompt() = runTest {
        val chat = FakeChat(::answerFor)
        LlmTextGenerator(chat).generateComplete(world, cards, professions)

        assertTrue(chat.prompts.all { "космічна колонія" in it })
        assertTrue(chat.prompts.all { "uk and en" in it })
        assertTrue(chat.prompts.all { "humor" in it })
    }

    @Test
    fun everyDeckPromptExplainsWhatTheVisibleTextMustContain() = runTest {
        val representativeCards = listOf(
            BoardCardType.SmallBusiness to BoardCard.SmallBusiness("", "", 100, 10),
            BoardCardType.Shopping to BoardCard.Shopping("", 100, ShopType.AUTO, ""),
            BoardCardType.Chance to BoardCard.Chance.RandomJob("", 100),
            BoardCardType.EventStore to BoardCard.EventStore.Announcement(""),
            BoardCardType.Deputy to BoardCard.Deputy("", false),
        )

        val prompts = representativeCards.map { (type, card) ->
            val chat = FakeChat(::answerFor)
            LlmTextGenerator(chat).generateComplete(
                world = world,
                cards = mapOf(type to mapOf(1 to card)),
                professions = emptyList(),
            )
            chat.prompts.single()
        }.joinToString("\n")

        assertTrue(prompts.contains("The name is the main visible title"))
        assertTrue(prompts.contains("what it does and how it earns income"))
        assertTrue(prompts.contains("what is bought and why it matters"))
        assertTrue(prompts.contains("opportunity, side job, asset, or corrupt scheme"))
        assertTrue(prompts.contains("specific market-news headline"))
        assertTrue(prompts.contains("official, role, or scandal"))
        assertTrue(prompts.contains("Add no numbers, conditions, or effects"))
    }

    @Test
    fun professionAndDreamPromptsRequireSpecificPlayerFacingText() = runTest {
        val professionChat = FakeChat(::answerFor)
        LlmTextGenerator(professionChat).generateComplete(world, emptyMap(), professions.take(1))

        val dreamChat = FakeChat(::answerFor)
        LlmTextGenerator(dreamChat).generateComplete(
            world = world,
            cards = emptyMap(),
            professions = emptyList(),
            dreams = listOf(Dream("dream", "", "", 1_000_000)),
        )

        assertTrue(professionChat.prompts.single().contains("identify a specific profession or position"))
        assertTrue(professionChat.prompts.single().contains("daily role and salary source"))
        assertTrue(dreamChat.prompts.single().contains("identify a specific goal"))
        assertTrue(dreamChat.prompts.single().contains("without repeating the price"))
    }

    @Test
    fun acceptedNamesReachLaterBatchesWithoutDescriptions() = runTest {
        val cardChat = FakeChat(::answerFor)
        LlmTextGenerator(cardChat, batchSize = 2).generateComplete(world, cards, emptyList())

        assertTrue(cardChat.prompts[1].contains("- Name 1"))
        assertTrue(cardChat.prompts[1].contains("- Name 2"))
        assertTrue(!cardChat.prompts[1].contains("Опис 1"))

        val professionChat = FakeChat(::answerFor)
        LlmTextGenerator(professionChat, batchSize = 2).generateComplete(world, emptyMap(), professions)

        assertTrue(professionChat.prompts[1].contains("- Name 1"))
        assertTrue(professionChat.prompts[1].contains("- Name 2"))
        assertTrue(!professionChat.prompts[1].contains("Опис 1"))
    }

    @Test
    fun generatedShareNamesReachTheCardPrompt() = runTest {
        val chat = FakeChat(::answerFor)
        val shareCards = mapOf(
            BoardCardType.Chance to mapOf<Int, BoardCard>(
                1 to BoardCard.Chance.Shares("", 50, 1_000, "aerolith"),
            ),
        )

        LlmTextGenerator(chat).generateComplete(
            world = world,
            cards = shareCards,
            professions = emptyList(),
            shareNames = mapOf("aerolith" to "Аероліт / Aerolith"),
        )

        assertTrue(chat.prompts.single().contains("Аероліт / Aerolith"))
    }

    @Test
    fun expensePayerMechanicReachesThePrompt() = runTest {
        val chat = FakeChat(::answerFor)
        val expense = BoardCard.Expenses("", "", 700, PayerType.FREE_W_OR_MARRIED_M)

        LlmTextGenerator(chat).generateComplete(
            world = world,
            cards = mapOf(BoardCardType.Expenses to mapOf(1 to expense)),
            professions = emptyList(),
        )

        assertTrue(chat.prompts.single().contains("only unmarried women and married men pay"))
        assertTrue(chat.prompts.single().contains("specific paid item, service, or event"))
        assertTrue(chat.prompts.single().contains("do not repeat them or use them as the reason"))
    }

    @Test
    fun mechanicalExpenseTextIsRegeneratedWithASpecificPurpose() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val id = promptIds(user).single()
            if (attempt == 1) {
                """[{"id":$id,"uk":{"name":"Обов'язкова витрата","description":"Обов'язкова витрата 4000 лише для гравців за умовою: платять усі без винятку."},"en":{"name":"Mandatory expense","description":"Mandatory expense for all players. Everyone pays without exception."}}]"""
            } else {
                """[{"id":$id,"uk":{"name":"Ремонт купола","description":"Метеорит залишив тріщину в захисному куполі колонії."},"en":{"name":"Dome repair","description":"A meteorite cracked the colony's protective dome."}}]"""
            }
        }
        val expense = BoardCard.Expenses("", "", 4_000, PayerType.ALL)

        val generated = LlmTextGenerator(chat).generateComplete(
            world = world,
            cards = mapOf(BoardCardType.Expenses to mapOf(1 to expense)),
            professions = emptyList(),
        )

        assertEquals(2, chat.prompts.size)
        assertEquals(
            "Ремонт купола",
            generated.getValue("uk").cards.getValue(BoardCardType.Expenses).getValue(1).name,
        )
    }

    @Test
    fun genericCategoryTitleIsRegeneratedForOtherDecks() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val id = promptIds(user).single()
            if (attempt == 1) {
                """[{"id":$id,"uk":{"name":"Покупка","description":"Гравець купує актив."},"en":{"name":"Shopping","description":"The player buys an asset."}}]"""
            } else {
                """[{"id":$id,"uk":{"name":"Місячний всюдихід","description":"Маневрений транспорт для поїздок між куполами."},"en":{"name":"Lunar rover","description":"Agile transport for trips between colony domes."}}]"""
            }
        }
        val shopping = BoardCard.Shopping(
            description = "",
            price = 4_000,
            shopType = ShopType.AUTO,
            credit = "",
        )

        val generated = LlmTextGenerator(chat).generateComplete(
            world = world,
            cards = mapOf(BoardCardType.Shopping to mapOf(1 to shopping)),
            professions = emptyList(),
        )

        assertEquals(2, chat.prompts.size)
        assertEquals(
            "Місячний всюдихід",
            generated.getValue("uk").cards.getValue(BoardCardType.Shopping).getValue(1).name,
        )
    }

    @Test
    fun forcedShareSaleMechanicReachesThePrompt() = runTest {
        val chat = FakeChat(::answerFor)
        val event = BoardCard.EventStore.Shares("aerolith", "", 2, forcedSale = true)

        LlmTextGenerator(chat).generateComplete(
            world = world,
            cards = mapOf(BoardCardType.EventStore to mapOf(1 to event)),
            professions = emptyList(),
            shareNames = mapOf("aerolith" to "Аероліт / Aerolith"),
        )

        assertTrue(chat.prompts.single().contains("every owner must sell all"))
        assertTrue(chat.prompts.single().contains("no refusal or partial sale"))
    }

    @Test
    fun aDeadModelFailsWithoutInventingTexts() = runTest {
        var checkpoint: Map<String, GeneratedText> = emptyMap()

        assertFailsWith<IllegalStateException> {
            LlmTextGenerator(FakeChat { null }).generateComplete(
                world = world,
                cards = cards,
                professions = emptyList(),
            ) { texts, _, _, _ -> checkpoint = texts }
        }

        assertTrue(checkpoint.values.all { it.cards.isEmpty() })
    }

    @Test
    fun garbageIsThrownAway() = runTest {
        assertFailsWith<IllegalStateException> {
            LlmTextGenerator(FakeChat { "вибачте, я не можу" })
                .generateComplete(world, cards, emptyList())
        }
    }

    @Test
    fun textsForForeignIdsAreIgnored() = runTest {
        val chat = FakeChat {
            """[{"id":999,"uk":{"name":"чуже","description":"чуже"},"en":{"name":"foreign","description":"foreign"}}]"""
        }

        assertFailsWith<IllegalStateException> {
            LlmTextGenerator(chat).generateComplete(world, cards, emptyList())
        }
    }

    @Test
    fun missingBatchIdsAreGeneratedAgain() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val ids = promptIds(user)
            val returnedIds = if (attempt == 1) ids.dropLast(1) else ids
            returnedIds.joinToString(prefix = "[", postfix = "]", transform = ::localizedItem)
        }

        val generated = LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertEquals(
            cards.getValue(BoardCardType.SmallBusiness).keys,
            generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).keys,
        )
        assertEquals(2, chat.prompts.size)
        assertEquals(listOf("4"), promptIds(chat.prompts[1]))
    }

    @Test
    fun aMissingCardGetsIndividualRepairAfterBatchRetries() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val ids = promptIds(user)
            val returnedIds = if (attempt <= 3) ids.filterNot { it == "4" } else ids
            returnedIds.joinToString(prefix = "[", postfix = "]", transform = ::localizedItem)
        }

        val generated = LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertEquals((1..4).toSet(), generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).keys)
        assertEquals(listOf("4"), promptIds(chat.prompts[3]))
    }

    @Test
    fun severalMissingCardsAreRepairedInASmallBatch() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val ids = promptIds(user)
            val returnedIds = if (attempt <= 3) ids.filter { it == "1" } else ids
            returnedIds.joinToString(prefix = "[", postfix = "]", transform = ::localizedItem)
        }

        val generated = LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertEquals((1..4).toSet(), generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).keys)
        assertEquals(listOf("2", "3", "4"), promptIds(chat.prompts[3]))
        assertEquals(4, chat.prompts.size)
    }

    @Test
    fun nestedSingleRepairObjectIsAccepted() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val ids = promptIds(user)
            if (attempt <= 3) {
                ids.filterNot { it == "4" }.joinToString(prefix = "[", postfix = "]", transform = ::localizedItem)
            } else {
                """{"card":${localizedItem("999")}}"""
            }
        }

        val generated = LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertEquals("Назва 999", generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).getValue(4).name)
        assertEquals(listOf("4"), promptIds(chat.prompts[3]))
    }

    @Test
    fun aSingleObjectCompletesTheLastMissingId() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val ids = promptIds(user)
            if (attempt == 1) {
                ids.dropLast(1).joinToString(prefix = "[", postfix = "]", transform = ::localizedItem)
            } else {
                "```json\n${localizedItem(ids.single())}\n```"
            }
        }

        val generated = LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertEquals(listOf("4"), promptIds(chat.prompts[1]))
        assertEquals("Назва 4", generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).getValue(4).name)
    }

    @Test
    fun singleRepairKeepsTheRequestedIdWhenTheModelResetsIt() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val ids = promptIds(user)
            if (attempt == 1) {
                ids.dropLast(1).joinToString(prefix = "[", postfix = "]", transform = ::localizedItem)
            } else {
                localizedItem("999")
            }
        }

        val generated = LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertEquals("Назва 999", generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).getValue(4).name)
        assertTrue(999 !in generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness))
    }

    @Test
    fun numericStringIdsAreAccepted() = runTest {
        val chat = FakeChat { user ->
            promptIds(user).joinToString(prefix = "[", postfix = "]") { id ->
                localizedItem(id).replace("\"id\":$id", "\"id\":\"$id\"")
            }
        }

        val generated = LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertEquals((1..4).toSet(), generated.getValue("en").cards.getValue(BoardCardType.SmallBusiness).keys)
    }

    @Test
    fun completeItemsFromATruncatedResponseAreKept() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val ids = promptIds(user)
            if (attempt == 1) {
                "[${localizedItem(ids[0])},${localizedItem(ids[1])},{\"id\":${ids[2]},\"uk\":"
            } else {
                ids.joinToString(prefix = "[", postfix = "]", transform = ::localizedItem)
            }
        }

        val generated = LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertEquals(listOf("3", "4"), promptIds(chat.prompts[1]))
        assertEquals((1..4).toSet(), generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).keys)
    }

    @Test
    fun rejectedDuplicateIsIncludedInTheRetryPrompt() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            val ids = promptIds(user)
            ids.joinToString(prefix = "[", postfix = "]") { id ->
                if (attempt == 1 && id == "4") {
                    localizedItem(id).replace("Назва 4", "Назва 1").replace("Name 4", "Name 1")
                }
                else localizedItem(id)
            }
        }

        val generated = LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertEquals(listOf("4"), promptIds(chat.prompts[1]))
        assertTrue(chat.prompts[1].contains("Назва 1"))
        assertEquals("Назва 4", generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).getValue(4).name)
    }

    @Test
    fun repeatedNamesAreRegeneratedForEveryCardType() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            promptIds(user).joinToString(prefix = "[", postfix = "]") { id ->
                val suffix = if (attempt == 1) "" else " $id"
                """{"id":$id,"uk":{"name":"Акції Аероліту$suffix","description":"Пропозиція $id"},""" +
                        """"en":{"name":"Aerolith shares$suffix","description":"Offer $id"}}"""
            }
        }
        val shareCards = mapOf(
            BoardCardType.Chance to mapOf<Int, BoardCard>(
                67 to BoardCard.Chance.Shares("", 50, 1_000, "aerolith"),
                68 to BoardCard.Chance.Shares("", 75, 500, "aerolith"),
            ),
        )

        val generated = LlmTextGenerator(chat).generateComplete(world, shareCards, emptyList())

        assertEquals(setOf(67, 68), generated.getValue("uk").cards.getValue(BoardCardType.Chance).keys)
        assertEquals(listOf("68"), promptIds(chat.prompts[1]))
        assertEquals(2, chat.prompts.size)
    }

    @Test
    fun repeatedDescriptionsAreAcceptedForMechanicallyIdenticalCards() = runTest {
        val chat = FakeChat { user ->
            promptIds(user).joinToString(prefix = "[", postfix = "]") { id ->
                """{"id":$id,"uk":{"name":"Тихий ринок $id","description":"На ринку тихий день."},""" +
                        """"en":{"name":"Quiet market $id","description":"A quiet day at the market."}}"""
            }
        }
        val eventCards = mapOf(
            BoardCardType.EventStore to mapOf<Int, BoardCard>(
                59 to BoardCard.EventStore.Announcement(""),
                64 to BoardCard.EventStore.Announcement(""),
                70 to BoardCard.EventStore.Announcement(""),
                72 to BoardCard.EventStore.Announcement(""),
            ),
        )

        val generated = LlmTextGenerator(chat).generateComplete(world, eventCards, emptyList())

        assertEquals(
            setOf(59, 64, 70, 72),
            generated.getValue("uk").cards.getValue(BoardCardType.EventStore).keys,
        )
        assertEquals(1, chat.prompts.size)
    }

    @Test
    fun repeatedDescriptionsAreRejectedForDifferentCards() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            promptIds(user).joinToString(prefix = "[", postfix = "]") { id ->
                val suffix = if (attempt == 1) "" else " $id"
                """{"id":$id,"uk":{"name":"Продаж землі $id","description":"Ціна землі змінилася$suffix."},""" +
                        """"en":{"name":"Land sale $id","description":"The land price changed$suffix."}}"""
            }
        }
        val eventCards = mapOf(
            BoardCardType.EventStore to mapOf<Int, BoardCard>(
                1 to BoardCard.EventStore.Land("", 100),
                2 to BoardCard.EventStore.Land("", 200),
            ),
        )

        LlmTextGenerator(chat).generateComplete(world, eventCards, emptyList())

        assertEquals(listOf("2"), promptIds(chat.prompts[1]))
        assertEquals(2, chat.prompts.size)
    }

    @Test
    fun longDecksAreAskedInLargerBatches() = runTest {
        val chat = FakeChat(::answerFor)
        val bigDeck = BoardGenerator(world, testBalance()).generate(mapOf(BoardCardType.Shopping to 50))

        val generated = LlmTextGenerator(chat).generateComplete(world, bigDeck, emptyList())

        assertEquals(3, chat.prompts.size)
        assertEquals((1..50).toSet(), generated.getValue("en").cards.getValue(BoardCardType.Shopping).keys)
    }

    @Test
    fun completedBatchesResumeWithoutAnotherRequest() = runTest {
        val firstChat = object : ChatCompletion {
            var calls = 0

            override suspend fun complete(system: String, user: String): String? {
                calls += 1
                if (calls == 2) throw LlmRateLimitException("test", "model", 120_000)
                return answerFor(user)
            }
        }
        var checkpoint: Map<String, GeneratedText> = emptyMap()
        assertFailsWith<LlmRateLimitException> {
            LlmTextGenerator(firstChat, batchSize = 2).generateComplete(
                world = world,
                cards = cards,
                professions = emptyList(),
            ) { texts, _, _, _ -> checkpoint = texts }
        }

        val resumedChat = FakeChat(::answerFor)
        val generated = LlmTextGenerator(resumedChat, batchSize = 2).generateComplete(
            world = world,
            cards = cards,
            professions = emptyList(),
            existingTexts = checkpoint,
        )

        assertEquals(listOf("3", "4"), promptIds(resumedChat.prompts.single()))
        assertEquals((1..4).toSet(), generated.getValue("uk").cards.getValue(BoardCardType.SmallBusiness).keys)
    }

    @Test
    fun theSameNameInAnotherDeckIsAccepted() = runTest {
        val chat = FakeChat { user ->
            val deck = if ("small business card" in user) "small" else "medium"
            promptIds(user).joinToString(prefix = "[", postfix = "]") { id ->
                """{"id":$id,"uk":{"name":"Спільна назва","description":"Опис $deck"},""" +
                        """"en":{"name":"Shared name","description":"Description $deck"}}"""
            }
        }
        val twoDecks = BoardGenerator(world, testBalance()).generate(
            mapOf(BoardCardType.SmallBusiness to 1, BoardCardType.MediumBusiness to 1)
        )

        val generated = LlmTextGenerator(chat).generateComplete(world, twoDecks, emptyList())

        val uk = generated.getValue("uk").cards
        assertEquals("Спільна назва", uk.getValue(BoardCardType.SmallBusiness).getValue(1).name)
        assertEquals("Спільна назва", uk.getValue(BoardCardType.MediumBusiness).getValue(1).name)
    }

    @Test
    fun theNextProviderAnswersWhenTheFirstIsRateLimited() = runTest {
        val pool = LlmProviderPool(
            members = listOf(
                poolMember("primary", ChatCompletion { _, _ ->
                    throw LlmRateLimitException("primary", "model", 120_000)
                }),
                poolMember("fallback", ChatCompletion { _, _ -> "fallback answer" }, fallbackOnly = true),
            ),
            wait = {},
        )

        assertEquals("fallback answer", pool.complete("system", "user"))
    }

    @Test
    fun theNextGoogleAccountTakesOverWhenTheFirstKeyIsExhausted() = runTest {
        val calls = mutableListOf<String>()
        val pool = LlmProviderPool(
            members = listOf(
                poolMember("gemini-1", ChatCompletion { _, _ ->
                    calls += "gemini-1"
                    throw LlmRateLimitException("gemini-1", "model", 6 * 60 * 60 * 1_000)
                }),
                poolMember("gemini-2", ChatCompletion { _, _ ->
                    calls += "gemini-2"
                    "second account answer"
                }),
            ),
            wait = {},
        )

        assertEquals("second account answer", pool.complete("system", "user"))
        assertEquals("second account answer", pool.complete("system", "user"))
        assertEquals(listOf("gemini-1", "gemini-2", "gemini-2"), calls)
    }

    @Test
    fun consecutiveRequestsPreferThePrimaryProvider() = runTest {
        val pool = LlmProviderPool(
            members = listOf("gemini", "groq", "cerebras").map { provider ->
                poolMember(provider, ChatCompletion { _, _ -> provider })
            },
        )

        val answers = List(4) { pool.complete("system", "user") }

        assertEquals(listOf("gemini", "gemini", "gemini", "gemini"), answers)
    }

    @Test
    fun fallbackOnlyProviderDoesNotServeConcurrentOverflow() = runTest {
        val primary = poolMember("primary", ChatCompletion { _, _ -> "primary answer" })
        val fallbackCalls = AtomicInteger()
        val fallback = LlmProviderPool.Member(
            provider = "openrouter",
            model = "model",
            completion = ChatCompletion { _, _ ->
                fallbackCalls.incrementAndGet()
                "fallback answer"
            },
            fallbackOnly = true,
        )
        val pool = LlmProviderPool(listOf(primary, fallback))
        primary.slot.acquire()

        val answer = async { pool.complete("system", "user") }
        yield()

        assertEquals(0, fallbackCalls.get())
        primary.slot.release()
        assertEquals("primary answer", answer.await())
    }

    @Test
    fun anUnavailableProviderIsSkipped() = runTest {
        val pool = LlmProviderPool(
            members = listOf(
                poolMember("primary", ChatCompletion { _, _ ->
                    throw LlmProviderException("primary is unavailable")
                }),
                poolMember("fallback", ChatCompletion { _, _ -> "fallback answer" }),
            ),
            wait = {},
        )

        assertEquals("fallback answer", pool.complete("system", "user"))
    }

    @Test
    fun aRateLimitedProviderIsNotCalledAgainWhileItCoolsDown() = runTest {
        var now = 0L
        val primaryCalls = AtomicInteger()
        val fallbackCalls = AtomicInteger()
        val pool = LlmProviderPool(
            members = listOf(
                poolMember("primary", ChatCompletion { _, _ ->
                    primaryCalls.incrementAndGet()
                    throw LlmRateLimitException("primary", "model", 60_000)
                }),
                poolMember("fallback", ChatCompletion { _, _ ->
                    fallbackCalls.incrementAndGet()
                    "answer"
                }),
            ),
            nowEpochMs = { now },
            wait = { now += it },
        )

        repeat(3) { assertEquals("answer", pool.complete("system", "user")) }

        assertEquals(1, primaryCalls.get())
        assertEquals(3, fallbackCalls.get())
    }

    @Test
    fun aDailyQuotaFailsTheRequestInsteadOfWaiting() = runTest {
        var now = 0L
        var waited = 0L
        val pool = LlmProviderPool(
            members = listOf(
                poolMember("only", ChatCompletion { _, _ ->
                    throw LlmRateLimitException("only", "model", 20 * 60 * 60 * 1_000)
                }),
            ),
            nowEpochMs = { now },
            wait = { waited += it; now += it },
        )

        assertFailsWith<LlmRateLimitException> { pool.complete("system", "user") }
        assertEquals(0, waited)
    }

    @Test
    fun aMinuteQuotaIsWaitedOutWhenNoProviderIsFree() = runTest {
        var now = 0L
        var waited = 0L
        var attempt = 0
        val pool = LlmProviderPool(
            members = listOf(
                poolMember("only", ChatCompletion { _, _ ->
                    attempt += 1
                    if (attempt == 1) throw LlmRateLimitException("only", "model", 30_000)
                    "answer"
                }),
            ),
            nowEpochMs = { now },
            wait = { waited += it; now += it },
        )

        assertEquals("answer", pool.complete("system", "user"))
        assertEquals(30_000, waited)
    }

    @Test
    fun aRateLimitIsReportedInsteadOfBeingWaitedOut() = runTest {
        val requests = AtomicInteger()
        val server = rateLimitedServer { requests.incrementAndGet() }
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "test"),
                model = "model",
            )

            val failure = assertFailsWith<LlmRateLimitException> { chat.complete("system", "user") }

            assertEquals(1, requests.get())
            assertTrue(failure.retryAfterMillis > 0)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun googleQuotaDetailsTravelWithTheRateLimit() = runTest {
        val server = quotaServer(
            """{"quotaMetric":"generativelanguage.googleapis.com/generate_content_free_tier_requests","quotaId":"GenerateRequestsPerMinutePerProjectPerModel-FreeTier","quotaValue":"20"}""",
            "0.001s",
        )
        val quotas = mutableListOf<LlmQuotaSnapshot>()
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "gemini"),
                model = "model",
                onQuota = { quotas += it },
            )

            val failure = assertFailsWith<LlmRateLimitException> { chat.complete("system", "user") }

            assertEquals(GenerationQuotaType.REQUESTS_PER_MINUTE, failure.quota?.type)
            assertEquals(20L, failure.quota?.limit)
            assertEquals(1, quotas.size)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun aDailyQuotaCoolsDownUntilThePacificReset() = runTest {
        val server = quotaServer(
            """{"quotaMetric":"generativelanguage.googleapis.com/generate_content_free_tier_requests","quotaId":"GenerateRequestsPerDayPerProjectPerModel-FreeTier","quotaValue":"250"}""",
            "4s",
        )
        val now = Instant.parse("2026-08-05T12:00:00Z").toEpochMilli()
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "gemini"),
                model = "daily-model",
                quotaTracker = LlmQuotaTracker { now },
                nowEpochMs = { now },
            )

            val failure = assertFailsWith<LlmRateLimitException> { chat.complete("system", "user") }

            assertEquals(GenerationQuotaType.REQUESTS_PER_DAY, failure.quota?.type)
            assertEquals(250L, failure.quota?.limit)
            assertTrue(failure.retryAfterMillis > 18 * 60 * 60 * 1_000)
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun cardsWithTheSameMechanicGetDifferentAngles() = runTest {
        val chat = FakeChat(::answerFor)
        val deputies = BoardGenerator(world, testBalance()).generate(mapOf(BoardCardType.Deputy to 8))

        LlmTextGenerator(chat).generateComplete(world, deputies, emptyList())

        val angles = chat.prompts.single()
            .lineSequence()
            .mapNotNull { line -> line.substringAfter(ANGLE_MARKER, "").takeIf { it.isNotBlank() } }
            .toList()
        assertEquals(8, angles.size, "не кожна картка депутата отримала кут подачі")
        assertEquals(angles.size, angles.toSet().size, "кути подачі повторюються всередині колоди")
    }

    @Test
    fun cardsThatAlreadyDifferGetNoAngle() = runTest {
        val chat = FakeChat(::answerFor)

        LlmTextGenerator(chat).generateComplete(world, cards, emptyList())

        assertTrue(chat.prompts.none { ANGLE_MARKER in it }, "малий бізнес не потребує кута подачі")
    }

    @Test
    fun extraRequestFieldsAreSentToTheProvider() = runTest {
        val bodies = mutableListOf<String>()
        val server = echoServer(bodies) { true }
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "test"),
                model = "model",
                extraBody = Json.parseToJsonElement("""{"reasoning_effort":"none"}""").jsonObject,
                maxOutputTokens = 1_234,
            )

            assertEquals("completed", chat.complete("system", "user"))
            assertTrue("\"reasoning_effort\":\"none\"" in bodies.single())
            assertTrue("\"max_tokens\":1234" in bodies.single())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun aProviderThatRejectsExtraFieldsIsRetriedWithoutThem() = runTest {
        val bodies = mutableListOf<String>()
        val server = echoServer(bodies) { body -> "reasoning_effort" !in body }
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "test"),
                model = "model",
                extraBody = Json.parseToJsonElement("""{"reasoning_effort":"none"}""").jsonObject,
            )

            assertEquals("completed", chat.complete("system", "user"))
            assertEquals(2, bodies.size, "запит без зайвих полів не повторили")
            assertTrue("reasoning_effort" in bodies.first())
            assertTrue("reasoning_effort" !in bodies.last())

            assertEquals("completed", chat.complete("system", "user"))
            assertEquals(3, bodies.size, "зайві поля продовжили слатись після відмови")
            assertTrue("reasoning_effort" !in bodies.last())
        } finally {
            server.stop(0)
        }
    }

    private fun echoServer(bodies: MutableList<String>, accepts: (String) -> Boolean): HttpServer =
        HttpServer.create(InetSocketAddress(0), 0).apply {
            createContext("/chat") { exchange ->
                val body = exchange.requestBody.readBytes().decodeToString()
                bodies += body
                val accepted = accepts(body)
                val answer = if (accepted) {
                    """{"choices":[{"message":{"content":"completed"}}]}"""
                } else {
                    """{"error":{"message":"Unsupported parameter"}}"""
                }
                val bytes = answer.encodeToByteArray()
                exchange.sendResponseHeaders(if (accepted) 200 else 400, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }

    @Test
    fun anEmptyCompletionIsRetriedInsteadOfFailing() = runTest {
        val calls = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress(0), 0).apply {
            createContext("/chat") { exchange ->
                val attempt = calls.incrementAndGet()
                val answer = if (attempt <= 2) {
                    """{"choices":[]}"""
                } else {
                    """{"choices":[{"message":{"content":"completed"}}]}"""
                }
                val bytes = answer.encodeToByteArray()
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "openrouter"),
                model = "model",
                wait = {},
            )

            assertEquals("completed", chat.complete("system", "user"))
            assertEquals(3, calls.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun anEmptyCompletionFailsAfterRetriesAreExhausted() = runTest {
        val calls = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress(0), 0).apply {
            createContext("/chat") { exchange ->
                calls.incrementAndGet()
                val bytes = """{"choices":[]}""".encodeToByteArray()
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "openrouter"),
                model = "model",
                wait = {},
            )

            val failure = assertFailsWith<LlmProviderException> { chat.complete("system", "user") }

            assertTrue("returned no choices" in failure.message.orEmpty())
            assertEquals(3, calls.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun failedAttemptsAreReportedToTheCallback() = runTest {
        val failures = AtomicInteger()
        val calls = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress(0), 0).apply {
            createContext("/chat") { exchange ->
                calls.incrementAndGet()
                val bytes = "{}".encodeToByteArray()
                exchange.sendResponseHeaders(503, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "test"),
                model = "model",
                onFailed = { failures.incrementAndGet() },
                wait = {},
            )

            assertFailsWith<LlmProviderException> { chat.complete("system", "user") }

            assertEquals(3, calls.get())
            assertEquals(3, failures.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun emptyCompletionsAreReportedAsFailedAttempts() = runTest {
        val failures = AtomicInteger()
        val calls = AtomicInteger()
        val server = HttpServer.create(InetSocketAddress(0), 0).apply {
            createContext("/chat") { exchange ->
                calls.incrementAndGet()
                val bytes = """{"choices":[]}""".encodeToByteArray()
                exchange.sendResponseHeaders(200, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "openrouter"),
                model = "model",
                onFailed = { failures.incrementAndGet() },
                wait = {},
            )

            assertFailsWith<LlmProviderException> { chat.complete("system", "user") }

            assertEquals(3, calls.get())
            assertEquals(3, failures.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun reviewerRejectionsAndRepairRequestsAreReportedToCallbacks() = runTest {
        var attempt = 0
        val chat = FakeChat { user ->
            attempt += 1
            promptIds(user).joinToString(prefix = "[", postfix = "]") { id ->
                if (attempt == 1 && id == "2") {
                    """{"id":2,"uk":{"name":"Погана назва","description":"Сухий шаблонний опис."},"en":{"name":"Bad name","description":"Dry template description."}}"""
                } else {
                    localizedItem(id)
                }
            }
        }
        var reviewedCalls = 0
        val reviewer = TextReviewer { _, candidates ->
            reviewedCalls += 1
            if (reviewedCalls == 1 && 2 in candidates) {
                mapOf(2 to "generic placeholder")
            } else {
                emptyMap()
            }
        }
        val reviewerRejected = AtomicInteger()
        val repairRequests = AtomicInteger()

        LlmTextGenerator(
            chat = chat,
            reviewer = reviewer,
            onReviewerRejected = { count -> reviewerRejected.addAndGet(count) },
            onRepairRequest = { repairRequests.incrementAndGet() },
        ).generateComplete(
            world = world,
            cards = mapOf(
                BoardCardType.SmallBusiness to mapOf(
                    1 to BoardCard.SmallBusiness("", "", 1_000, 200),
                    2 to BoardCard.SmallBusiness("", "", 2_000, 400),
                ),
            ),
            professions = emptyList(),
        )

        assertEquals(1, reviewerRejected.get())
        assertEquals(1, repairRequests.get())
    }

    @Test
    fun aRateLimitCountsAsAFailedRequest() = runTest {
        val failures = AtomicInteger()
        val server = rateLimitedServer {}
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "test"),
                model = "model",
                onFailed = { failures.incrementAndGet() },
            )

            assertFailsWith<LlmRateLimitException> { chat.complete("system", "user") }

            assertEquals(1, failures.get())
        } finally {
            server.stop(0)
        }
    }

    @Test
    fun aSuccessfulRequestDoesNotReportAFailure() = runTest {
        val failures = AtomicInteger()
        val server = echoServer(mutableListOf()) { true }
        try {
            val chat = HttpChatCompletion(
                provider = testProvider(server.address.port, "test"),
                model = "model",
                onFailed = { failures.incrementAndGet() },
            )

            assertEquals("completed", chat.complete("system", "user"))
            assertEquals(0, failures.get())
        } finally {
            server.stop(0)
        }
    }

    private fun testProvider(port: Int, name: String) = LlmProviderSettings(
        name = name,
        url = "http://127.0.0.1:$port/chat",
        key = "key",
        balanceModel = "model",
        textModel = "model",
    )

    private fun rateLimitedServer(onRequest: () -> Unit): HttpServer =
        HttpServer.create(InetSocketAddress(0), 0).apply {
            createContext("/chat") { exchange ->
                onRequest()
                exchange.responseHeaders.add("Retry-After", "0.001")
                val bytes = "{}".encodeToByteArray()
                exchange.sendResponseHeaders(429, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }

    private fun quotaServer(violation: String, retryDelay: String): HttpServer =
        HttpServer.create(InetSocketAddress(0), 0).apply {
            createContext("/chat") { exchange ->
                val body = """{"error":{"code":429,"message":"Quota exceeded.","status":"RESOURCE_EXHAUSTED",""" +
                        """"details":[{"@type":"type.googleapis.com/google.rpc.QuotaFailure",""" +
                        """"violations":[$violation]},""" +
                        """{"@type":"type.googleapis.com/google.rpc.RetryInfo","retryDelay":"$retryDelay"}]}}"""
                val bytes = body.encodeToByteArray()
                exchange.sendResponseHeaders(429, bytes.size.toLong())
                exchange.responseBody.use { it.write(bytes) }
            }
            start()
        }
}
