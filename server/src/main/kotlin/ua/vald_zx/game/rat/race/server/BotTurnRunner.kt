@file:OptIn(ExperimentalUuidApi::class)

package ua.vald_zx.game.rat.race.server

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ua.vald_zx.game.rat.race.card.shared.*
import ua.vald_zx.game.rat.race.server.data.Storage
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal object BotTurnRunner {
    private val BOT_POLL_INTERVAL = 1_100.milliseconds
    private val boardLocks = ConcurrentHashMap<String, Mutex>()

    suspend fun runLoop() {
        while (currentCoroutineContext().isActive) {
            delay(BOT_POLL_INTERVAL)
            runCatching { tickAllBoards() }
                .onFailure { error -> LOGGER.warn("Bot tick failed: ${error.message}") }
        }
    }

    private suspend fun tickAllBoards() {
        Storage.boards().forEach { board ->
            if (board.winnerId != null) return@forEach
            val lock = boardLocks.computeIfAbsent(board.id) { Mutex() }
            if (!lock.tryLock()) return@forEach
            try {
                tickBoard(board.id)
            } finally {
                lock.unlock()
            }
        }
    }

    private suspend fun tickBoard(boardId: String) {
        val board = Storage.getBoardOrNull(boardId) ?: return
        if (board.winnerId != null) return

        resolveIncomingBotTrades(board)
        resolveBotPartnership(board)

        val activeId = board.activePlayerId
        if (activeId.isBlank() || board.diceRolling) return
        val activePlayer = Storage.getPlayerOrNull(activeId) ?: return
        val profile = activePlayer.botProfile ?: return

        withBotService(board.id, activePlayer.id) { service ->
            stepActiveBot(board, activePlayer, profile, service)
        }
    }

    private suspend fun resolveIncomingBotTrades(board: Board) {
        board.tradeOffers.forEach { offer ->
            val buyer = Storage.getPlayerOrNull(offer.buyerId) ?: return@forEach
            val profile = buyer.botProfile ?: return@forEach
            val seller = Storage.getPlayerOrNull(offer.sellerId) ?: return@forEach
            withBotService(board.id, buyer.id) { service ->
                if (profile.shouldAcceptTrade(board, seller, buyer, offer)) {
                    service.acceptTrade(offer.id)
                } else {
                    service.declineTrade(offer.id)
                }
            }
        }
    }

    private suspend fun resolveBotPartnership(board: Board) {
        val offer = board.partnershipOffer ?: return
        val partner = Storage.getPlayerOrNull(offer.partnerId) ?: return
        val profile = partner.botProfile ?: return
        val owner = Storage.getPlayerOrNull(offer.ownerId) ?: return
        val accept = profile.shouldJoinPartnership(board, owner, partner, offer)
        withBotService(board.id, partner.id) { service ->
            service.executeCommand(board.envelopeFor(partner.id, GameCommand.AnswerPartnership(accept)))
        }
    }

    private suspend fun rollTowardsDream(board: Board, player: Player, service: RaceRatServiceImpl) {
        val fresh = Storage.getBoardOrNull(board.id) ?: return
        val choice = fresh.selectedDreamPosition(player)
            ?.let { fresh.bestRollTowards(player, it) }
            ?: RollChoice()
        if (choice == RollChoice()) {
            service.rollDice()
        } else {
            service.executeCommand(
                fresh.envelopeFor(
                    player.id,
                    GameCommand.RollDice(Uuid.random().toString(), choice.dice, choice.useMovementBonus),
                ),
            )
        }
    }

    private fun Board.envelopeFor(playerId: String, command: GameCommand) = GameCommandEnvelope(
        commandId = "bot:$playerId:${Uuid.random()}",
        boardId = id,
        playerId = playerId,
        expectedRevision = revision,
        command = command,
    )

    private suspend fun stepActiveBot(
        board: Board,
        player: Player,
        profile: BotProfile,
        service: RaceRatServiceImpl,
    ) {
        if (board.canRoll) {
            prepareBeforeRoll(board, player, profile, service)
            rollTowardsDream(board, Storage.getPlayerOrNull(player.id) ?: player, service)
            return
        }

        val taken = board.takenCard
        if (taken == null && board.canTakeCard.isNotEmpty()) {
            val chosen = chooseCardType(board, player, profile)
            if (chosen == BoardCardType.Deputy) {
                service.skipDeputies()
            } else {
                service.takeCard(chosen)
            }
            return
        }

        if (taken != null) {
            resolveCard(board, player, profile, taken, service)
            return
        }

        if (board.botShouldBuyDreamHere(player)) {
            service.buyDream()
            return
        }
        service.next()
    }

    private suspend fun prepareBeforeRoll(
        board: Board,
        player: Player,
        profile: BotProfile,
        service: RaceRatServiceImpl,
    ) {
        if (player.selectedDreamId == null && board.dreams.isNotEmpty()) {
            val dream = when (profile) {
                BotProfile.CONSERVATIVE -> board.dreams.minByOrNull { it.price }
                BotProfile.SPECULATOR -> board.dreams.maxByOrNull { it.price }
            }
            dream?.let { service.selectDream(it.id) }
        }
        if (player.canEnterOuterCircle(board.canRoll, board.outerCircleConditions)) {
            service.enterOuterCircle()
            return
        }
        if (profile == BotProfile.CONSERVATIVE && player.loan > 0) {
            val spare = player.cash - profile.cashReserve(player)
            if (spare > 0) {
                service.repayLoan(minOf(spare, player.loan))
            }
        }
    }

    private fun chooseCardType(
        board: Board,
        player: Player,
        profile: BotProfile,
    ): BoardCardType {
        val available = board.canTakeCard
        val preferredOrder = when (profile) {
            BotProfile.CONSERVATIVE -> listOf(
                BoardCardType.SmallBusiness,
                BoardCardType.MediumBusiness,
                BoardCardType.Chance,
                BoardCardType.BigBusiness,
                BoardCardType.EventStore,
                BoardCardType.Expenses,
                BoardCardType.Shopping,
                BoardCardType.Deputy,
            )

            BotProfile.SPECULATOR -> listOf(
                BoardCardType.BigBusiness,
                BoardCardType.MediumBusiness,
                BoardCardType.Chance,
                BoardCardType.SmallBusiness,
                BoardCardType.EventStore,
                BoardCardType.Shopping,
                BoardCardType.Expenses,
                BoardCardType.Deputy,
            )
        }
        return preferredOrder.firstOrNull { it in available } ?: available.first()
    }

    private suspend fun resolveCard(
        board: Board,
        player: Player,
        profile: BotProfile,
        link: CardLink,
        service: RaceRatServiceImpl,
    ) {
        val card = board.cardOrNull(link)
        if (card == null) {
            service.next()
            return
        }
        when (card) {
            is BoardCard.SmallBusiness -> {
                if (profile.shouldBuyBusiness(board, player, card.price, card.profit)) {
                    service.buyBusiness(Business(BusinessType.SMALL, card.name, card.price, card.profit))
                } else {
                    service.next()
                }
            }

            is BoardCard.MediumBusiness -> {
                if (profile.shouldBuyBusiness(board, player, card.price, card.profit)) {
                    service.buyBusiness(Business(BusinessType.MEDIUM, card.name, card.price, card.profit))
                } else {
                    service.next()
                }
            }

            is BoardCard.BigBusiness -> {
                if (profile.shouldBuyBusiness(board, player, card.price, card.profit)) {
                    service.buyBusiness(Business(BusinessType.LARGE, card.name, card.price, card.profit))
                } else {
                    service.next()
                }
            }

            is BoardCard.Expenses -> service.payExpenses(card)

            is BoardCard.Shopping -> {
                val neededForOuter = (card.shopType == ShopType.AUTO && player.cars == 0L && board.outerCircleConditions.carRequired) ||
                        (card.shopType == ShopType.APARTMENT && player.apartment == 0L && board.outerCircleConditions.apartmentRequired)
                if (profile.shouldBuyAsset(board, player, card.price) &&
                    (neededForOuter || card.shopType in setOf(ShopType.AUTO, ShopType.FLY, ShopType.ANIMAL))
                ) {
                    service.buyThing(card)
                } else {
                    service.next()
                }
            }

            is BoardCard.Chance.RandomJob -> service.randomJob(card)

            is BoardCard.Chance.Scam -> {
                if (profile.shouldInvestInOffer(board, player, card)) {
                    service.investInScam(card)
                } else {
                    service.declineScam()
                }
            }

            is BoardCard.Chance.Land -> {
                if (profile.shouldBuyAsset(board, player, card.price)) {
                    service.buyLand(Land(name = card.name, area = card.area, price = card.price))
                } else {
                    service.next()
                }
            }

            is BoardCard.Chance.Estate -> {
                if (profile.shouldBuyAsset(board, player, card.price)) {
                    service.buyEstate(Estate(name = card.name, price = card.price))
                } else {
                    service.next()
                }
            }

            is BoardCard.Chance.Shares -> {
                val sectorPercent = board.economy.sectorPricePercent(board.sectorOf(card.sharesType))
                val maxAffordable = if (card.price > 0) {
                    ((player.cash + player.deposit - profile.cashReserve(player)).coerceAtLeast(0) / card.price)
                        .coerceAtMost(card.maxCount)
                } else {
                    0L
                }
                if (maxAffordable > 0 && profile.shouldBuyAsset(board, player, card.price * maxAffordable, sectorPercent)) {
                    service.buyShares(
                        Shares(type = card.sharesType, count = maxAffordable, buyPrice = card.price),
                        card.maxCount,
                    )
                } else {
                    service.next()
                }
            }

            is BoardCard.EventStore.MarketCrash -> service.applyMarketCrash(card)

            is BoardCard.EventStore.BusinessExtending -> {
                val target = player.businesses.firstOrNull { it.type == BusinessType.SMALL }
                if (target != null) {
                    service.extendBusiness(target, card)
                } else {
                    service.next()
                }
            }

            is BoardCard.EventStore.Shares -> {
                val owned = player.sharesList.filter { it.type == card.sharesType }
                val totalOwned = owned.sumOf { it.count }
                val avgBuy = if (totalOwned > 0) owned.sumOf { it.price } / totalOwned else 0L
                if (totalOwned > 0 && profile.shouldSellShares(
                        Shares(card.sharesType, totalOwned, avgBuy),
                        card.price,
                        card.forcedSale,
                    )
                ) {
                    service.sellShares(card, totalOwned)
                } else {
                    service.passShares(card.sharesType)
                }
            }

            is BoardCard.EventStore.Land -> {
                val profitable = player.landList.filter { !it.corrupt && profile.shouldSellAsset(card.price * it.area, it.price) }
                val area = profitable.sumOf { it.area }
                if (area > 0) {
                    service.sellLands(area, card.price)
                } else {
                    service.passLand()
                }
            }

            is BoardCard.EventStore.Estate -> {
                val profitable = player.estateList.filter { profile.shouldSellAsset(card.price, it.price) }
                if (profitable.isNotEmpty()) {
                    service.sellEstate(profitable, card.price)
                } else {
                    service.passEstate()
                }
            }

            is BoardCard.EventStore.Reelection -> service.reelection()

            is BoardCard.EventStore.CorruptBusiness -> service.passCorruptBusiness()

            is BoardCard.EventStore.CorruptLand -> service.passCorruptLand()

            is BoardCard.Chance.CorruptBusiness,
            is BoardCard.Chance.CorruptLand,
            is BoardCard.EventStore.Announcement,
            is BoardCard.Deputy -> service.next()
        }
    }

    private suspend fun withBotService(
        boardId: String,
        botId: String,
        block: suspend (RaceRatServiceImpl) -> Unit,
    ) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val service = RaceRatServiceImpl(
                uuidStateProvider = MutableStateFlow(botId),
                scope = scope,
                fixedPlayerId = botId,
                initialBoardId = boardId,
            )
            block(service)
        } catch (error: Throwable) {
            LOGGER.warn("Bot $botId action on $boardId failed: ${error.message}")
        } finally {
            scope.cancel()
        }
    }
}
