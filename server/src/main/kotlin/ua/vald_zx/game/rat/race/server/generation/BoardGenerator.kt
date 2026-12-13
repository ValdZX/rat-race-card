package ua.vald_zx.game.rat.race.server.generation

import ua.vald_zx.game.rat.race.card.shared.BoardCard
import ua.vald_zx.game.rat.race.card.shared.BoardCardType
import ua.vald_zx.game.rat.race.card.shared.BoardGeneration
import ua.vald_zx.game.rat.race.card.shared.BoardLayer
import ua.vald_zx.game.rat.race.card.shared.Dream
import ua.vald_zx.game.rat.race.card.shared.Gender
import ua.vald_zx.game.rat.race.card.shared.GeneratedBalance
import ua.vald_zx.game.rat.race.card.shared.PayerType
import ua.vald_zx.game.rat.race.card.shared.petSpeciesForPriceRank
import ua.vald_zx.game.rat.race.card.shared.PlaceType
import ua.vald_zx.game.rat.race.card.shared.ProfessionCard
import ua.vald_zx.game.rat.race.card.shared.ShareSectors
import ua.vald_zx.game.rat.race.card.shared.ShopType
import ua.vald_zx.game.rat.race.card.shared.TrackDefinition
import ua.vald_zx.game.rat.race.card.shared.code
import ua.vald_zx.game.rat.race.card.shared.defaultWheelSectors
import ua.vald_zx.game.rat.race.card.shared.GameDifficulty
import ua.vald_zx.game.rat.race.card.shared.dreamSlotId
import ua.vald_zx.game.rat.race.card.shared.seedFor
import ua.vald_zx.game.rat.race.card.shared.shopTiers
import ua.vald_zx.game.rat.race.card.shared.toCellInstance
import ua.vald_zx.game.rat.race.card.shared.toPlaceType
import kotlin.random.Random

internal class BoardGenerator(
    private val world: BoardGeneration,
    private val balance: GeneratedBalance,
    private val difficulty: GameDifficulty = GameDifficulty.STANDARD,
) {

    private val plannedTracks by lazy { planTracks(world, difficulty) }

    companion object {
        val professionCount: Int = Gender.entries.size * PROFESSIONS_PER_GENDER
    }

    fun generate(decks: Map<BoardCardType, Int>): Map<BoardCardType, Map<Int, BoardCard>> {
        if (!world.enabled) return emptyMap()
        return decks.mapValues { (type, size) -> deck(type, size) }
    }

    fun generateProfessions(): List<ProfessionCard> {
        if (!world.enabled) return emptyList()
        return Gender.entries.flatMapIndexed { genderIndex, gender ->
            val salaries = balance.salaries
                .spreadAcross(PROFESSIONS_PER_GENDER)
                .shuffled(Random(world.seedFor("profession-salary", genderIndex)))
            (1..PROFESSIONS_PER_GENDER).map { index ->
                profession(gender, genderIndex * PROFESSIONS_PER_GENDER + index, salaries[index - 1])
            }
        }
    }

    fun generatePlaces(): Map<BoardLayer, List<String>> {
        return generateTracks().mapValues { (_, track) -> track.cells.map { it.toPlaceType().code() } }
    }

    fun generateTracks(): Map<BoardLayer, TrackDefinition> {
        if (!world.enabled) return emptyMap()
        return mapOf(
            BoardLayer.INNER to plannedTracks.inner,
            BoardLayer.OUTER to plannedTracks.outer,
        )
    }

    /** One dream per dream cell: a dream nobody can land on could never be bought, and it is a victory condition. */
    fun dreamCount(): Int = if (world.enabled) plannedTracks.dreamCount else 0

    fun generateDreams(): List<Dream> {
        if (!world.enabled) return emptyList()
        val count = plannedTracks.dreamCount
        if (count <= 0) return emptyList()
        val step = if (count > 1) (balance.dreamMaxPrice - balance.dreamMinPrice) / (count - 1) else 0
        return (0 until count).map { index ->
            Dream(
                id = dreamSlotId(index),
                name = "",
                description = "",
                price = balance.dreamMinPrice + step * index,
            )
        }
    }

    private fun profession(gender: Gender, id: Int, salary: Long): ProfessionCard {
        val random = Random(world.seedFor("profession", id))
        return ProfessionCard(
            id = id,
            name = "",
            salary = salary,
            rent = salary.share(balance.rentPercentages.pick(random)),
            food = salary.share(balance.foodPercentages.pick(random)),
            cloth = salary.share(balance.clothPercentages.pick(random)),
            transport = salary.share(balance.transportPercentages.pick(random)),
            phone = salary.share(balance.phonePercentages.pick(random)),
            gender = gender,
            description = "",
        )
    }

    private fun Long.share(percent: Long): Long = expenseShare(percent)

    private fun deck(type: BoardCardType, size: Int): Map<Int, BoardCard> = when (type) {
        BoardCardType.SmallBusiness -> businessDeck(
            type,
            size,
            balance.smallBusinessPrices,
            balance.smallBusinessReturnPercentages,
        )

        BoardCardType.MediumBusiness -> businessDeck(
            type,
            size,
            balance.mediumBusinessPrices,
            balance.mediumBusinessReturnPercentages,
        )

        BoardCardType.BigBusiness -> businessDeck(
            type,
            size,
            balance.bigBusinessPrices,
            balance.bigBusinessReturnPercentages,
        )

        BoardCardType.Shopping -> shoppingDeck(size)
        BoardCardType.Expenses -> expensesDeck(size)
        BoardCardType.Chance -> chanceDeck(size)
        BoardCardType.EventStore -> eventDeck(size)
        BoardCardType.Deputy -> deputyDeck(size)
    }

    private fun businessDeck(
        type: BoardCardType,
        size: Int,
        prices: List<Long>,
        rates: List<Long>,
    ): Map<Int, BoardCard> {
        val layout = singleKindLayout(type, size)
        val priceLadder = prices.spreadOver(size, seed(type, "price"))
        val rateLadder = rates.spreadLinearlyOver(size).reversed()
        return (1..size).associateWith { id ->
            val slot = layout.slotOf(id)
            val price = priceLadder[slot]
            val profit = ((price * rateLadder[slot] + 99) / 100).coerceAtLeast(1)
            when (type) {
                BoardCardType.SmallBusiness -> BoardCard.SmallBusiness("", "", price, profit)
                BoardCardType.MediumBusiness -> BoardCard.MediumBusiness("", "", price, profit)
                else -> BoardCard.BigBusiness("", "", price, profit)
            }
        }
    }

    private fun shoppingDeck(size: Int): Map<Int, BoardCard> {
        val type = BoardCardType.Shopping
        val layout = DeckLayout(
            quota(shopTiers.associateWith { balance.shopWeights.getValue(it) }, size, shopTiers),
            seed(type, "layout"),
        )
        val ladders = shopTiers.associateWith { shopType ->
            balance.shoppingPrices.getValue(shopType).spreadOver(layout.countOf(shopType), seed(type, shopType.name))
        }
        return (1..size).associateWith { id ->
            val shopType = layout.kindOf(id)
            val slot = layout.slotOf(id)
            val ladder = ladders.getValue(shopType)
            BoardCard.Shopping(
                description = "",
                price = ladder[slot],
                credit = "",
                shopType = shopType,
                petSpecies = if (shopType == ShopType.ANIMAL) {
                    petSpeciesForPriceRank(rank = slot, bandSize = ladder.size)
                } else {
                    null
                },
            )
        }
    }

    private fun expensesDeck(size: Int): Map<Int, BoardCard> {
        val type = BoardCardType.Expenses
        val layout = DeckLayout(
            quota(PayerType.entries.associateWith { 1 }, size, PayerType.entries),
            seed(type, "layout"),
        )
        val priceLadder = balance.expensePrices.spreadOver(size, seed(type, "price"))
        val priceSlots = (0 until size).shuffled(Random(seed(type, "price-slot")))
        return (1..size).associateWith { id ->
            val price = priceLadder[priceSlots[id - 1]]
            BoardCard.Expenses(
                description = "",
                priceTitle = price.generatedPriceTitle(),
                price = price,
                payer = layout.kindOf(id),
            )
        }
    }

    private fun chanceDeck(size: Int): Map<Int, BoardCard> {
        val type = BoardCardType.Chance
        val layout = DeckLayout(
            quota(chanceWeights(), size, ChanceKind.entries),
            seed(type, "layout"),
        )
        val jobs = balance.randomJobProfits.spreadOver(layout.countOf(ChanceKind.RANDOM_JOB), seed(type, "job"))
        val estates = balance.estatePrices.spreadOver(layout.countOf(ChanceKind.ESTATE), seed(type, "estate"))
        val landCount = layout.countOf(ChanceKind.LAND)
        val landAreas = balance.landAreas.spreadOver(landCount, seed(type, "land-area"))
        val landUnits = balance.landPricePerUnit.spreadOver(landCount, seed(type, "land-unit"))
        val shareCount = layout.countOf(ChanceKind.SHARES)
        val sharePrices = balance.sharePrices.spreadOver(shareCount, seed(type, "share-price"))
        val shareBundles = balance.shareCounts.spreadOver(shareCount, seed(type, "share-count")).reversed()
        val corruptCount = layout.countOf(ChanceKind.CORRUPT_BUSINESS)
        val corruptPrices = balance.corruptBusinessPrices.spreadOver(corruptCount, seed(type, "corrupt-price"))
        val corruptRates = balance.corruptBusinessReturnPercentages
            .spreadLinearlyOver(corruptCount)
            .reversed()
        val corruptOneTimeRates = balance.corruptOneTimeReturnPercentages
            .spreadLinearlyOver(corruptCount)
            .reversed()
        val corruptDeputies = balance.corruptBusinessDeputies.map(Int::toLong)
            .spreadLinearlyOver(corruptCount)
        val oneTimeSlots = pickSlots(
            corruptCount,
            share(corruptCount, balance.corruptOneTimePercentage),
            seed(type, "corrupt-one-time"),
        )
        val corruptLandCount = layout.countOf(ChanceKind.CORRUPT_LAND)
        val corruptLandAreas = balance.corruptLandAreas.spreadOver(corruptLandCount, seed(type, "corrupt-area"))
        val corruptLandUnits = balance.corruptLandPricePerUnit
            .spreadOver(corruptLandCount, seed(type, "corrupt-unit"))
        val corruptLandDeputies = balance.corruptLandDeputies.map(Int::toLong)
            .spreadLinearlyOver(corruptLandCount)
        val scamCount = layout.countOf(ChanceKind.SCAM)
        val scamPrices = balance.scamPrices.spreadOver(scamCount, seed(type, "scam-price"))
        val scamReturns = balance.scamPromisedReturnPercentages.spreadLinearlyOver(scamCount).reversed()
        val wheelCount = layout.countOf(ChanceKind.WHEEL_OF_FORTUNE)
        val wheelStakes = balance.randomJobProfits.spreadOver(wheelCount, seed(type, "wheel-stake"))
        val companies = companyOrder(seed(type, "company"))

        return (1..size).associateWith { id ->
            val slot = layout.slotOf(id)
            when (layout.kindOf(id)) {
                ChanceKind.RANDOM_JOB -> BoardCard.Chance.RandomJob("", jobs[slot])

                ChanceKind.ESTATE -> BoardCard.Chance.Estate(
                    name = "",
                    description = "",
                    price = estates[slot],
                )

                ChanceKind.LAND -> BoardCard.Chance.Land(
                    name = "",
                    description = "",
                    price = landAreas[slot] * landUnits[slot],
                    area = landAreas[slot],
                )

                ChanceKind.SHARES -> BoardCard.Chance.Shares(
                    description = "",
                    price = sharePrices[slot],
                    maxCount = shareBundles[slot],
                    sharesType = companies[slot % companies.size],
                )

                ChanceKind.CORRUPT_BUSINESS -> {
                    val oneTime = slot in oneTimeSlots
                    BoardCard.Chance.CorruptBusiness(
                        description = "",
                        price = corruptPrices[slot],
                        profit = if (oneTime) 0 else corruptPrices[slot] * corruptRates[slot] / 100,
                        oneTimeProfit = if (oneTime) corruptPrices[slot] * corruptOneTimeRates[slot] / 100 else 0,
                        deputies = corruptDeputies[slot].toInt(),
                    )
                }

                ChanceKind.CORRUPT_LAND -> BoardCard.Chance.CorruptLand(
                    description = "",
                    price = corruptLandAreas[slot] * corruptLandUnits[slot],
                    area = corruptLandAreas[slot],
                    deputies = corruptLandDeputies[slot].toInt(),
                )

                ChanceKind.SCAM -> {
                    val price = scamPrices[slot]
                    val isVenture = scamCount >= 2 && slot % 3 == 0
                    if (isVenture) {
                        val tier = (slot / 3) % 3
                        val returnPercent = 300L + tier * 30L
                        val successPercent = 35 + tier * 5
                        BoardCard.Chance.Scam(
                            description = "",
                            price = price,
                            promisedProfit = (price * returnPercent / 100).coerceAtLeast(price * 3),
                            successPercentage = successPercent,
                            venture = true,
                        )
                    } else {
                        BoardCard.Chance.Scam(
                            description = "",
                            price = price,
                            promisedProfit = (price * scamReturns[slot] / 100).coerceAtLeast(price + 1),
                            successPercentage = balance.scamSuccessPercentage,
                        )
                    }
                }

                ChanceKind.WHEEL_OF_FORTUNE -> {
                    val stake = wheelStakes[slot].coerceAtLeast(100L)
                    val entryCost = if (slot % 3 == 0) 0L else stake
                    BoardCard.Chance.WheelOfFortune(
                        description = "",
                        entryCost = entryCost,
                        sectors = defaultWheelSectors(stake),
                    )
                }
            }
        }
    }

    private fun eventDeck(size: Int): Map<Int, BoardCard> {
        val type = BoardCardType.EventStore
        val layout = DeckLayout(
            quota(eventWeights(), size, EventKind.entries),
            seed(type, "layout"),
        )
        val landCount = layout.countOf(EventKind.LAND)
        val landSales = saleLadder(
            balance.landPricePerUnit,
            balance.eventLandPricePercentages,
            landCount,
            seed(type, "land"),
        )
        val estateCount = layout.countOf(EventKind.ESTATE)
        val estateSales = saleLadder(
            balance.estatePrices,
            balance.estateSalePercentages,
            estateCount,
            seed(type, "estate"),
        )
        val shareCount = layout.countOf(EventKind.SHARES)
        val forcedCount = if (balance.forcedShareSalePrices.isEmpty()) {
            0
        } else {
            share(shareCount, balance.forcedShareSalePercentage)
        }
        val sharePrices = balance.sharePrices.spreadOver(shareCount, seed(type, "share-price"))
        val forcedPrices = balance.forcedShareSalePrices.spreadOver(forcedCount, seed(type, "forced-price"))
        val forcedPriceBySlot = pickSlots(shareCount, forcedCount, seed(type, "forced"))
            .sorted()
            .withIndex()
            .associate { (index, slot) -> slot to forcedPrices[index % forcedPrices.size] }
        val extensionCount = layout.countOf(EventKind.BUSINESS_EXTENDING)
        val extensions = balance.businessExtensionProfits
            .spreadOver(extensionCount, seed(type, "extension"))
        val corruptSaleCount = layout.countOf(EventKind.CORRUPT_BUSINESS)
        val corruptSales = balance.corruptBusinessSalePercentages.spreadLinearlyOver(corruptSaleCount)
        val corruptLandCount = layout.countOf(EventKind.CORRUPT_LAND)
        val corruptLandSales = saleLadder(
            balance.corruptLandPricePerUnit,
            balance.corruptLandSalePercentages,
            corruptLandCount,
            seed(type, "corrupt-land"),
        )
        val crashCount = layout.countOf(EventKind.MARKET_CRASH)
        val sectorDrops = balance.crashSectorDropPercentages.spreadLinearlyOver(crashCount)
        val marketDrops = balance.crashMarketDropPercentages.spreadLinearlyOver(crashCount)
        val companies = companyOrder(seed(type, "company"))

        return (1..size).associateWith { id ->
            val slot = layout.slotOf(id)
            when (layout.kindOf(id)) {
                EventKind.LAND -> BoardCard.EventStore.Land(description = "", price = landSales[slot])

                EventKind.ESTATE -> BoardCard.EventStore.Estate(description = "", price = estateSales[slot])

                EventKind.SHARES -> {
                    val forcedPrice = forcedPriceBySlot[slot]
                    BoardCard.EventStore.Shares(
                        sharesType = companies[slot % companies.size],
                        description = "",
                        price = forcedPrice ?: sharePrices[slot],
                        forcedSale = forcedPrice != null,
                    )
                }

                EventKind.BUSINESS_EXTENDING -> BoardCard.EventStore.BusinessExtending(
                    description = "",
                    profit = extensions[slot],
                )

                EventKind.REELECTION -> BoardCard.EventStore.Reelection("")

                EventKind.ANNOUNCEMENT -> BoardCard.EventStore.Announcement("")

                EventKind.MARKET_CRASH -> BoardCard.EventStore.MarketCrash(
                    description = "",
                    sector = crashSectors[slot % crashSectors.size],
                    sectorDropPercentage = sectorDrops[slot],
                    marketDropPercentage = marketDrops[slot],
                )

                EventKind.CORRUPT_BUSINESS -> BoardCard.EventStore.CorruptBusiness(
                    description = "",
                    salePercentage = corruptSales[slot],
                )

                EventKind.CORRUPT_LAND -> BoardCard.EventStore.CorruptLand(
                    description = "",
                    price = corruptLandSales[slot],
                )
            }
        }
    }

    private fun deputyDeck(size: Int): Map<Int, BoardCard> {
        val type = BoardCardType.Deputy
        val corruptCount = (size * balance.corruptDeputyPercentage / 100).coerceIn(1, (size - 1).coerceAtLeast(1))
        val layout = DeckLayout(
            mapOf(true to corruptCount, false to size - corruptCount).filterValues { it > 0 },
            seed(type, "layout"),
        )
        return (1..size).associateWith { id ->
            BoardCard.Deputy(description = "", corrupt = layout.kindOf(id))
        }
    }

    /** A market offer is a percentage of a purchase price, so both ends move together on one ladder. */
    private fun saleLadder(
        prices: List<Long>,
        percentages: List<Long>,
        steps: Int,
        seed: Long,
    ): List<Long> {
        if (steps <= 0) return emptyList()
        val priceLadder = prices.spreadOver(steps, seed)
        val percentageLadder = percentages.spreadLinearlyOver(steps)
        return priceLadder.mapIndexed { index, price ->
            (price * percentageLadder[index] / 100).coerceAtLeast(1)
        }
    }

    private fun pickSlots(size: Int, count: Int, seed: Long): Set<Int> {
        if (size <= 0 || count <= 0) return emptySet()
        return (0 until size).shuffled(Random(seed)).take(count).toSet()
    }

    /** A share of the deck, but never zero while the mechanic is switched on at all. */
    private fun share(size: Int, percentage: Int): Int =
        (size * percentage / 100).coerceIn(if (percentage > 0 && size > 0) 1 else 0, size)

    private fun singleKindLayout(type: BoardCardType, size: Int) =
        DeckLayout(mapOf(type to size), seed(type, "layout"))

    private fun companyOrder(seed: Long): List<String> = balance.shares
        .map { it.id }
        .ifEmpty { listOf(ShareSectors.ENERGY) }
        .shuffled(Random(seed))

    private val crashSectors: List<String> =
        balance.shares.map { it.sector }.filter { it.isNotBlank() }.distinct().ifEmpty { ShareSectors.all }

    private fun seed(type: BoardCardType, purpose: String): Long = world.seedFor("${type.name}:$purpose", 0)

    private fun chanceWeights() = mapOf(
        ChanceKind.RANDOM_JOB to balance.chanceWeights.randomJob,
        ChanceKind.ESTATE to balance.chanceWeights.estate,
        ChanceKind.LAND to balance.chanceWeights.land,
        ChanceKind.SHARES to balance.chanceWeights.shares,
        ChanceKind.CORRUPT_BUSINESS to balance.chanceWeights.corruptBusiness,
        ChanceKind.CORRUPT_LAND to balance.chanceWeights.corruptLand,
        ChanceKind.SCAM to balance.chanceWeights.scam,
        ChanceKind.WHEEL_OF_FORTUNE to balance.chanceWeights.wheelOfFortune,
    )

    private fun eventWeights() = mapOf(
        EventKind.LAND to balance.eventWeights.land,
        EventKind.ESTATE to balance.eventWeights.estate,
        EventKind.SHARES to balance.eventWeights.shares,
        EventKind.BUSINESS_EXTENDING to balance.eventWeights.businessExtending,
        EventKind.REELECTION to balance.eventWeights.reelection,
        EventKind.ANNOUNCEMENT to balance.eventWeights.announcement,
        EventKind.CORRUPT_BUSINESS to balance.eventWeights.corruptBusiness,
        EventKind.CORRUPT_LAND to balance.eventWeights.corruptLand,
        EventKind.MARKET_CRASH to balance.eventWeights.marketCrash,
    )

    private fun <T> List<T>.pick(random: Random): T = this[random.nextInt(size)]
}

internal fun Long.expenseShare(percent: Long): Long = (this * percent / 100 / 10).coerceAtLeast(1) * 10

internal fun List<Long>.spreadAcross(steps: Int): List<Long> {
    if (steps <= 0 || isEmpty()) return emptyList()
    val sorted = sorted()
    return List(steps) { index -> sorted[index * sorted.size / steps] }
}

private const val PROFESSIONS_PER_GENDER = 30

internal enum class ChanceKind { RANDOM_JOB, ESTATE, LAND, SHARES, CORRUPT_BUSINESS, CORRUPT_LAND, SCAM, WHEEL_OF_FORTUNE }

internal enum class EventKind {
    LAND,
    ESTATE,
    SHARES,
    BUSINESS_EXTENDING,
    REELECTION,
    ANNOUNCEMENT,
    CORRUPT_BUSINESS,
    CORRUPT_LAND,
    MARKET_CRASH,
}

private fun Long.generatedPriceTitle(): String = "\$" + toString()
    .reversed()
    .chunked(3)
    .joinToString(" ")
    .reversed()
