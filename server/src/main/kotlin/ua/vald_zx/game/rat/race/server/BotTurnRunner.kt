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
    private const val AUCTION_INITIAL_WAIT_MS = 7_000L
    private const val AUCTION_BID_GRACE_MS = 3_500L
    private const val AUCTION_MAX_DURATION_MS = 20_000L
    private const val PARTNERSHIP_WAIT_MS = 12_000L
    private const val P2P_PROPOSAL_COOLDOWN_MOVES = 2

    private data class AuctionWindow(
        val startedAtMs: Long,
        val lastBidCount: Int,
        val lastBidAtMs: Long,
    )

    private val boardLocks = ConcurrentHashMap<String, Mutex>()
    private val auctionWindows = ConcurrentHashMap<String, AuctionWindow>()
    private val partnershipStartedAt = ConcurrentHashMap<String, Long>()
    private val partnershipAttemptedCard = ConcurrentHashMap<String, CardLink>()
    private val lastP2pProposalMove = ConcurrentHashMap<String, Int>()

    suspend fun <T> withBoardLock(boardId: String, block: suspend () -> T): T =
        boardLocks.computeIfAbsent(boardId) { Mutex() }.withLock { block() }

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
        val hasActiveHuman = board.playerIds
            .mapNotNull { Storage.getPlayerOrNull(it) }
            .any { !it.isBot && !it.isInactive }
        if (!hasActiveHuman) return

        resolveIncomingBotTrades(board)
        resolveBotPartnership(board)
        resolveBotAuctionBids(board)

        val freshBoard = Storage.getBoardOrNull(boardId) ?: return
        if (freshBoard.auction == null) {
            auctionWindows.remove(boardId)
        }
        if (freshBoard.partnershipOffer == null) {
            partnershipStartedAt.remove(boardId)
        }
        if (freshBoard.takenCard == null) {
            partnershipAttemptedCard.remove(boardId)
        }

        val activeId = freshBoard.activePlayerId
        if (activeId.isBlank() || activeId !in freshBoard.playerIds || freshBoard.diceRolling) return
        val activePlayer = Storage.getPlayerOrNull(activeId) ?: return
        val profile = activePlayer.botProfile ?: return

        withBotService(freshBoard.id, activePlayer.id) { service ->
            stepActiveBot(freshBoard, activePlayer, profile, service)
        }
    }

    private suspend fun resolveBotAuctionBids(board: Board) {
        if (board.auction == null) return
        board.playerIds.forEach { id ->
            if (id == board.activePlayerId) return@forEach
            val bot = Storage.getPlayerOrNull(id) ?: return@forEach
            val profile = bot.botProfile ?: return@forEach
            val latestBoard = Storage.getBoardOrNull(board.id) ?: return
            val auction = latestBoard.auction ?: return
            val decision = profile.decideAuctionBid(latestBoard, bot, auction, latestBoard.bidList) ?: return@forEach
            withBotService(latestBoard.id, bot.id) { service ->
                service.makeBid(decision.price, decision.count)
                botSay(service, latestBoard, profile, BotChatEvent.AUCTION_BID)
            }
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
        val activeAuction = board.auction
        if (activeAuction != null) {
            resolveOwnedAuction(board, activeAuction, service)
            return
        }

        if (board.partnershipOffer != null) {
            val now = System.currentTimeMillis()
            val started = partnershipStartedAt.computeIfAbsent(board.id) { now }
            if (now - started >= PARTNERSHIP_WAIT_MS) {
                partnershipStartedAt.remove(board.id)
                service.executeCommand(board.envelopeFor(player.id, GameCommand.CancelPartnership))
            }
            return
        }

        if (board.canRoll) {
            prepareBeforeRoll(board, player, profile, service)
            rollTowardsDream(board, Storage.getPlayerOrNull(player.id) ?: player, service)
            return
        }

        val taken = board.takenCard
        if (taken == null && board.canTakeCard.isNotEmpty()) {
            val chosen = chooseCardType(board, player, profile)
            if (chosen == BoardCardType.Deputy) {
                if (profile.shouldBuyDeputy(board, player)) {
                    service.buyDeputy()
                } else {
                    service.skipDeputies()
                }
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
            botSay(service, board, profile, BotChatEvent.OUTER_CIRCLE)
            return
        }
        if (player.startCapitalization != null && player.funds.isNotEmpty()) {
            service.capitalizeFunds()
        }
        var current = Storage.getPlayerOrNull(player.id) ?: player
        if (current.investmentPosition != null) {
            val riskStake = profile.riskInvestmentStake(current)
            val fundAmount = profile.fundInvestmentAmount(current)
            if (riskStake > 0 && board.moveCount % 2 == 0) {
                service.playMediumRiskInvestment(riskStake, even = board.moveCount % 4 == 0)
            } else if (fundAmount > 0) {
                service.investInFund(fundAmount)
            }
            current = Storage.getPlayerOrNull(player.id) ?: current
        }
        profile.planDebtRepayment(board, current)?.let { repayment ->
            service.repayDebt(repayment.debtId, repayment.amount)
            current = Storage.getPlayerOrNull(player.id) ?: current
        }
        val deposit = profile.depositAmount(current)
        if (deposit > 0) {
            service.toDeposit(deposit)
            current = Storage.getPlayerOrNull(player.id) ?: current
        }
        maybeProposeP2pTrade(board, current, profile, service)
    }

    private suspend fun maybeProposeP2pTrade(
        board: Board,
        seller: Player,
        profile: BotProfile,
        service: RaceRatServiceImpl,
    ) {
        val key = "${board.id}:${seller.id}"
        val lastMove = lastP2pProposalMove[key]
        if (lastMove != null && board.moveCount - lastMove < P2P_PROPOSAL_COOLDOWN_MOVES) return
        val candidates = board.playerIds
            .filter { it != seller.id }
            .mapNotNull { Storage.getPlayerOrNull(it) }
        val proposal = profile.planP2pProposal(board, seller, candidates) ?: return
        service.proposeTrade(proposal.buyerId, proposal.asset, proposal.price)
        botSay(service, board, profile, BotChatEvent.P2P_PROPOSE)
        lastP2pProposalMove[key] = board.moveCount
    }

    private suspend fun resolveOwnedAuction(
        board: Board,
        auction: Auction,
        service: RaceRatServiceImpl,
    ) {
        val now = System.currentTimeMillis()
        val currentBids = board.bidList
        val window = auctionWindows.compute(board.id) { _, prev ->
            when {
                prev == null -> AuctionWindow(startedAtMs = now, lastBidCount = currentBids.size, lastBidAtMs = now)
                currentBids.size != prev.lastBidCount -> prev.copy(lastBidCount = currentBids.size, lastBidAtMs = now)
                else -> prev
            }
        }!!
        val elapsed = now - window.startedAtMs
        val sinceLastBid = now - window.lastBidAtMs
        val stillWaiting = elapsed < AUCTION_MAX_DURATION_MS &&
                (elapsed < AUCTION_INITIAL_WAIT_MS || (currentBids.isNotEmpty() && sinceLastBid < AUCTION_BID_GRACE_MS))
        if (stillWaiting) return

        val bestBid = currentBids
            .filter { auction.getProfit(it) > 0 }
            .maxByOrNull { auction.getProfit(it) }
        if (bestBid != null) {
            service.sellBid(bestBid)
        } else {
            auctionWindows.remove(board.id)
            service.next()
        }
    }

    private suspend fun tryAdvertiseOrPass(
        board: Board,
        player: Player,
        profile: BotProfile,
        card: BoardCard,
        service: RaceRatServiceImpl,
    ) {
        val hasOtherActivePlayers = board.playerIds
            .filter { it != player.id }
            .mapNotNull { Storage.getPlayerOrNull(it) }
            .any { it.isActiveOn(board) }
        val auction = if (hasOtherActivePlayers && board.partnershipOffer == null) {
            profile.auctionToAdvertise(board, card)
        } else {
            null
        }
        if (auction != null) {
            auctionWindows[board.id] = AuctionWindow(
                startedAtMs = System.currentTimeMillis(),
                lastBidCount = 0,
                lastBidAtMs = System.currentTimeMillis(),
            )
            service.advertiseAuction(auction)
            botSay(service, board, profile, BotChatEvent.AUCTION_START)
        } else {
            service.next()
        }
    }

    private suspend fun tryPartnershipOrAuction(
        board: Board,
        player: Player,
        profile: BotProfile,
        link: CardLink,
        card: BoardCard,
        service: RaceRatServiceImpl,
    ) {
        if (partnershipAttemptedCard[board.id] != link) {
            val candidates = board.playerIds
                .filter { it != player.id }
                .mapNotNull { Storage.getPlayerOrNull(it) }
            val proposal = profile.planPartnershipProposal(board, player, candidates)
            if (proposal != null) {
                partnershipAttemptedCard[board.id] = link
                partnershipStartedAt[board.id] = System.currentTimeMillis()
                service.executeCommand(
                    board.envelopeFor(
                        player.id,
                        GameCommand.ProposePartnership(proposal.partnerId, proposal.sharePercent),
                    )
                )
                botSay(service, board, profile, BotChatEvent.PARTNERSHIP_PROPOSE)
                return
            }
        }
        tryAdvertiseOrPass(board, player, profile, card, service)
    }

    private suspend fun botSay(
        service: RaceRatServiceImpl,
        board: Board,
        profile: BotProfile,
        event: BotChatEvent,
    ) {
        runCatching {
            service.sendMessage(profile.chatLine(event, board.moveCount + event.ordinal))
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
                    tryAdvertiseOrPass(board, player, profile, card, service)
                }
            }

            is BoardCard.MediumBusiness -> {
                if (profile.shouldBuyBusiness(board, player, card.price, card.profit)) {
                    service.buyBusiness(Business(BusinessType.MEDIUM, card.name, card.price, card.profit))
                } else {
                    tryPartnershipOrAuction(board, player, profile, link, card, service)
                }
            }

            is BoardCard.BigBusiness -> {
                if (profile.shouldBuyBusiness(board, player, card.price, card.profit)) {
                    service.buyBusiness(Business(BusinessType.LARGE, card.name, card.price, card.profit))
                } else {
                    tryPartnershipOrAuction(board, player, profile, link, card, service)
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
                    tryAdvertiseOrPass(board, player, profile, card, service)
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

            is BoardCard.Chance.WheelOfFortune -> {
                val interaction = board.pendingInteractions.firstOrNull { it.playerId == player.id }
                if (board.wheelSpinResult != null || interaction == null) {
                    service.next()
                } else {
                    val choice = if (profile.shouldSpinWheel(board, player, card)) ACCEPT_CHOICE else DECLINE_CHOICE
                    service.executeCommand(
                        GameCommandEnvelope(
                            commandId = "bot-wheel-${board.revision}-${player.id}",
                            boardId = board.id,
                            playerId = player.id,
                            expectedRevision = board.revision,
                            command = GameCommand.ChooseInteraction(
                                interactionId = interaction.id,
                                input = kotlinx.serialization.json.buildJsonObject {
                                    put(CHOICE_INPUT, kotlinx.serialization.json.JsonPrimitive(choice))
                                },
                            ),
                        ),
                    )
                    if (choice == ACCEPT_CHOICE) {
                        service.next()
                    }
                }
            }

            is BoardCard.Chance.Land -> {
                if (profile.shouldBuyAsset(board, player, card.price)) {
                    service.buyLand(Land(name = card.name, area = card.area, price = card.price))
                } else {
                    tryAdvertiseOrPass(board, player, profile, card, service)
                }
            }

            is BoardCard.Chance.Estate -> {
                if (profile.shouldBuyAsset(board, player, card.price)) {
                    service.buyEstate(Estate(name = card.name, price = card.price))
                } else {
                    tryAdvertiseOrPass(board, player, profile, card, service)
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
                    tryAdvertiseOrPass(board, player, profile, card, service)
                }
            }

            is BoardCard.EventStore.MarketCrash -> {
                botSay(service, board, profile, BotChatEvent.MARKET_CRASH)
                service.applyMarketCrash(card)
            }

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

            is BoardCard.EventStore.CorruptBusiness -> {
                val target = player.businesses
                    .filter { it.type == BusinessType.CORRUPTION }
                    .maxByOrNull { it.price }
                if (target != null && card.salePercentage in 200..1_000) {
                    service.sellCorruptBusiness(target, card.salePercentage)
                } else {
                    service.passCorruptBusiness()
                }
            }

            is BoardCard.EventStore.CorruptLand -> {
                val profitable = player.landList.filter {
                    it.corrupt && profile.shouldSellAsset(card.price * it.area, it.price)
                }
                val area = profitable.sumOf { it.area }
                if (area > 0) {
                    service.sellCorruptLands(area, card.price)
                } else {
                    service.passCorruptLand()
                }
            }

            is BoardCard.Chance.CorruptBusiness -> {
                if (profile.shouldBuyCorruptBusiness(board, player, card)) {
                    service.buyCorruptBusiness(card)
                } else {
                    service.next()
                }
            }

            is BoardCard.Chance.CorruptLand -> {
                if (profile.shouldBuyCorruptLand(board, player, card)) {
                    service.buyCorruptLand(card)
                } else {
                    service.next()
                }
            }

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
