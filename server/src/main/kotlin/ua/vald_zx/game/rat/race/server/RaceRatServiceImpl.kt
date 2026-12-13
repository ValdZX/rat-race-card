@file:OptIn(ExperimentalTime::class, ExperimentalUuidApi::class)

package ua.vald_zx.game.rat.race.server

import io.ktor.util.logging.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import ua.vald_zx.game.rat.race.card.shared.*
import ua.vald_zx.game.rat.race.server.data.Storage
import ua.vald_zx.game.rat.race.server.data.generateStableDbId
import ua.vald_zx.game.rat.race.server.generation.planTracks
import ua.vald_zx.game.rat.race.server.generation.planDeckSizes
import ua.vald_zx.game.rat.race.server.generation.BoardGenerationCoordinator
import ua.vald_zx.game.rat.race.server.generation.playerConfig
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.absoluteValue
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Duration.Companion.days
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

internal val LOGGER = KtorSimpleLogger("RaceRatService")

internal fun String?.orUnreported(): String = if (isNullOrEmpty()) "unreported" else this

private val DICE_ANIMATION = 4.seconds
private const val CORRUPT_NAME_LENGTH = 48
private const val SPEECH_LIFETIME_MS = 8_000
private val ROLL_COMPLETION_DELAY = 4.seconds
private val LEGACY_OUTER_ONLY_CARD_IDS = mapOf(
    BoardCardType.Chance to (121..138).toSet(),
    BoardCardType.EventStore to setOf(107) + (111..124).toSet(),
)

internal const val EVENT_BUS_CAPACITY = 256

private val boardMutexes = ConcurrentHashMap<String, Mutex>()
private val playerMutexes = ConcurrentHashMap<String, Mutex>()
internal fun boardMutex(boardId: String): Mutex = boardMutexes.getOrPut(boardId) { Mutex() }
private fun playerMutex(playerId: String): Mutex = playerMutexes.getOrPut(playerId) { Mutex() }

private fun releaseBoardResources(boardId: String, playerIds: Collection<String>) {
    boardMutexes.remove(boardId)
    playerIds.forEach { playerMutexes.remove(it) }
    stuckRollCandidates.remove(boardId)
    releaseGlobalEventBus(boardId)
}

private fun createGameApplicationService(random: GameRandom, clock: GameClock) = GameApplicationService(
    repository = StorageGameRepository,
    engine = GameEngine(random),
    transactionMutex = ::boardMutex,
    clock = clock,
    log = { entry ->
        if (entry.outcome == GameCommandOutcome.APPLIED) {
            LOGGER.info(entry.format())
        } else {
            LOGGER.warn(entry.format())
        }
    },
)

private val sharedGameApplicationService = createGameApplicationService(DefaultGameRandom, SystemGameClock)

class RaceRatServiceImpl(
    private val uuidStateProvider: MutableStateFlow<String>,
    private val scope: CoroutineScope,
    private val connectionIdentified: (String) -> Unit = {},
    private val random: GameRandom = DefaultGameRandom,
    private val clock: GameClock = SystemGameClock,
    private val fixedPlayerId: String? = null,
    initialBoardId: String = "",
) : RaceRatService, CoroutineScope by scope {

    private var boardIdState = MutableStateFlow(initialBoardId)
    private val eventBus = MutableSharedFlow<Event>(
        extraBufferCapacity = EVENT_BUS_CAPACITY,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private val globalEventBus: MutableSharedFlow<GlobalEvent>
        get() = getGlobalEventBus(boardIdState.value)
    private var boardStateSubJob: Job? = null
    private var globalEventStateSubJob: Job? = null
    private val gameApplicationService = createGameApplicationService(random, clock)

    private val playerId: String
        get() = fixedPlayerId ?: generateStableDbId(boardIdState.value, uuidStateProvider.value)

    private suspend fun player() = Storage.getPlayer(playerId)
    private suspend fun board() = Storage.getBoard(boardIdState.value).requireValidFeatures()

    init {
        checkStatusFlow
            .onEach { eventBus.emit(Event.CheckState) }
            .launchIn(this)

        boardIdState
            .onEach { boardId -> if (boardId.isNotBlank()) subscribeToBoard(boardId) }
            .launchIn(this)
    }

    private suspend fun subscribeToBoard(boardId: String) {
        boardStateSubJob?.cancel()
        boardStateSubJob = Storage.observeBoard(boardId)
            .distinctUntilChanged { previous, board -> board.differsOnlyByGenerationProgress(previous) }
            .onEach { board -> eventBus.emit(Event.BoardChanged(board)) }
            .launchIn(this)

        globalEventStateSubJob?.cancel()
        globalEventStateSubJob = globalEventBus
            .buffer(EVENT_BUS_CAPACITY, BufferOverflow.DROP_OLDEST)
            .onEach { event -> handleGlobalEvent(event) }
            .launchIn(this)
    }

    private suspend fun handleGlobalEvent(event: GlobalEvent) {
        when (event) {
            is GlobalEvent.SendMoney -> {
                if (event.receiverId == playerId) {
                    eventBus.emit(Event.MoneyIncome(event.playerId, event.amount))
                    updatePlayer { plusCash(event.amount) }
                }
            }

            is GlobalEvent.PlayerChanged -> eventBus.emit(Event.PlayerChanged(event.player))
            is GlobalEvent.PlayerHadBaby -> eventBus.emit(Event.PlayerHadBaby(event.playerId, event.babies))
            is GlobalEvent.PlayerMarried -> eventBus.emit(Event.PlayerMarried(event.playerId))
            is GlobalEvent.PlayerDivorced -> eventBus.emit(Event.PlayerDivorced(event.playerId))
            is GlobalEvent.PlayerWon -> eventBus.emit(Event.PlayerWon(event.playerId, event.playerName))
            is GlobalEvent.EconomyPeriodAdvanced -> eventBus.emit(Event.EconomyPeriodAdvanced(event.index))
            is GlobalEvent.MarketCrashed -> {
                if (event.playerId == playerId) {
                    eventBus.emit(Event.MarketCrashed(event.sector, event.lostValue))
                }
            }
            is GlobalEvent.BidSelled -> {
                if (event.bid.playerId == playerId) {
                    buyLot(event.auction, event.bid)
                }
            }
            GlobalEvent.BoardDeleted -> {
                eventBus.emit(Event.BoardDeleted)
                boardStateSubJob?.cancel()
                globalEventStateSubJob?.cancel()
                boardIdState.value = ""
            }
        }
    }

    override suspend fun hello(helloUuid: String, boardId: String, clientVersion: String?): Instance {
        LOGGER.info("hello uuid=$helloUuid board=$boardId client=${clientVersion.orUnreported()}")
        val board = Storage.getBoard(boardId).requireValidFeatures()
        boardSelected(board)
        uuidStateProvider.value = helloUuid
        connectionIdentified(helloUuid)
        val storedPlayer = Storage.getPlayerOrNull(playerId)
        val belongsToBoard = storedPlayer?.boardId == board.id
        val boardIsPlayable = !board.generation.enabled || board.generationProgress.isPlayable
        if (boardIsPlayable && storedPlayer != null && (board.playerIds.contains(playerId) || belongsToBoard)) {
            if (!board.playerIds.contains(playerId)) {
                LOGGER.warn("Restoring missing player ${storedPlayer.id} in persisted board ${board.id}")
                updateBoard {
                    copy(
                        playerIds = playerIds + storedPlayer.id,
                        activePlayerId = activePlayerId.ifBlank { storedPlayer.id },
                    )
                }
            }
            checkStatusJobs[playerId]?.cancel()
            updatePlayer { copy(isInactive = false) }
            val restoredBoard = board()
            if (restoredBoard.diceRolling && restoredBoard.activePlayerId == playerId) {
                scheduleRollCompletion(restoredBoard.id, "reconnect:$playerId")
            }
            invalidateNextPlayer(restoredBoard.activePlayerId)
            recoverStuckTurn()
            return Instance(board(), player())
        }
        return Instance(board, null)
    }

    private fun boardSelected(board: Board) {
        boardIdState.value = board.id
    }

    override suspend fun ping() {
        checkStatusJobs[playerId]?.cancel()
        if (player().isInactive) {
            updatePlayer { copy(isInactive = false) }
        }
    }

    override suspend fun connectionIsValid() {
        checkStatusJobs[playerId]?.cancel()
    }

    override suspend fun getBoards(): List<BoardId> = boardIdList(clock.nowEpochMilliseconds())

    override fun observeBoards(): Flow<List<BoardId>> = observeBoardList()

    override suspend fun deleteBoard(boardId: String) {
        removeBoardAndLogoutPlayers(boardId, requireInactive = true)
    }

    override suspend fun forceDeleteBoard(boardId: String) {
        removeBoardAndLogoutPlayers(boardId, requireInactive = false)
    }

    private suspend fun removeBoardAndLogoutPlayers(boardId: String, requireInactive: Boolean) {
        val deletedPlayerIds = boardMutex(boardId).withLock {
            val board = Storage.getBoardOrNull(boardId) ?: return
            if (requireInactive) {
                val players = Storage.players(boardId)
                check(players.none { !it.isInactive }) { "Board has active players" }
                val inactiveSince = board.allInactiveSinceEpochMs ?: error("Board is still active")
                val inactiveFor = clock.nowEpochMilliseconds() - inactiveSince
                check(inactiveFor >= BOARD_DELETION_INACTIVITY.inWholeMilliseconds) {
                    "Board has not been inactive long enough"
                }
            }
            BoardGenerationCoordinator.cancelGeneration(boardId)
            board.playerIds.forEach { checkStatusJobs.remove(it)?.cancel() }
            Storage.removeBoard(boardId)
            board.playerIds
        }
        getGlobalEventBus(boardId).emit(GlobalEvent.BoardDeleted)
        releaseBoardResources(boardId, deletedPlayerIds)
    }

    override suspend fun createBoard(
        name: String,
        loanLimit: Long,
        businessLimit: Long,
        decks: Map<BoardCardType, Int>,
        outerCircleConditions: OuterCircleConditions,
        victoryConditions: VictoryConditions,
        transportMovementBonusEnabled: Boolean,
        generation: BoardGeneration,
        contentPackVersions: Map<FeatureId, Int>,
        inflation: InflationSettings,
        difficulty: GameDifficulty,
    ): Board {
        require(StandardFeatures.Core in contentPackVersions) { "Core feature is required" }
        val inflationValidation = inflation.validate()
        require(inflationValidation is ValidationResult.Valid) {
            (inflationValidation as ValidationResult.Invalid).errors.joinToString()
        }
        val featureRuntime = standardFeatureRegistry().runtime(contentPackVersions)
        val activeDecks = featureRuntime.decks.map(DeckDefinition::type).toSet()
        require(decks.keys.containsAll(activeDecks)) { "All active feature decks are required" }
        require(decks.values.all { it in 1..500 }) { "Deck size must be between 1 and 500" }
        val world = generation.copy(
            prompt = generation.prompt.sanitizedWorldPrompt(),
            theme = generation.theme.sanitizedWorldField(),
            locality = generation.locality.sanitizedWorldField(),
            epoch = generation.epoch.sanitizedWorldField(),
            seed = if (generation.seed != 0L) generation.seed else clock.nowEpochMilliseconds()
        )
        // A generated deck is sized by the board it serves, not by how many cards were once authored.
        val deckSizes = if (world.enabled) planDeckSizes(planTracks(world, difficulty), difficulty) else decks
        val resolvedInflation = if (world.enabled) {
            inflation.copy(macroCyclesEnabled = true, epochEventsEnabled = true)
        } else {
            inflation
        }
        val board = Board(
            name = name,
            loanLimit = loanLimit,
            businessLimit = businessLimit,
            createDateTime = kotlin.time.Instant.fromEpochMilliseconds(clock.nowEpochMilliseconds())
                .toLocalDateTime(TimeZone.currentSystemDefault()),
            id = Uuid.random().toString(),
            cards = deckSizes.filterKeys { it in activeDecks }.mapValues { (_, size) -> (1..size).toList() },
            outerCircleConditions = outerCircleConditions,
            victoryConditions = victoryConditions,
            transportMovementBonusEnabled = transportMovementBonusEnabled,
            inflation = resolvedInflation,
            difficulty = difficulty,
            generation = world,
            contentPackVersions = contentPackVersions,
            generationProgress = if (world.enabled) {
                BoardGenerationProgress(
                    stage = BoardGenerationStage.PREPARING,
                    completed = 0,
                    total = 1,
                )
            } else {
                BoardGenerationProgress()
            },
        )
        board.requireValidFeatures()
        Storage.newBoard(board)
        boardSelected(board)
        if (world.enabled) {
            BoardGenerationCoordinator.continueGeneration(board.id)
        }
        return board
    }

    override suspend fun cloneBoard(sourceBoardId: String, name: String): Board {
        val source = Storage.getBoard(sourceBoardId).requireValidFeatures()
        val cloned = source.cloneWorld(
            newId = Uuid.random().toString(),
            newName = name,
            createdAt = kotlin.time.Instant.fromEpochMilliseconds(clock.nowEpochMilliseconds())
                .toLocalDateTime(TimeZone.currentSystemDefault()),
            random = kotlin.random.Random(clock.nowEpochMilliseconds()),
        )
        cloned.requireValidFeatures()
        Storage.newBoard(cloned)
        boardSelected(cloned)
        return cloned
    }

    override fun observeGeneration(): Flow<BoardGenerationProgress> = flow {
        Storage.observeBoard(boardIdState.value)
            .map { it.generationProgress }
            .distinctUntilChanged()
            .collect(::emit)
    }

    override suspend fun continueGeneration() {
        val board = board()
        if (!board.generation.enabled || board.generationProgress.isReady) return
        BoardGenerationCoordinator.continueGeneration(board.id)
    }

    override suspend fun restartGeneration() {
        val board = board()
        if (!board.generation.enabled) return
        BoardGenerationCoordinator.restartGeneration(board.id)
    }

    override suspend fun makePlayer(
        uuid: String,
        color: Long,
        card: PlayerCard,
    ): Player {
        val board = board()
        check(board.generationProgress.isPlayable) { "Board generation is not ready to play" }
        if (board.generation.enabled) {
            check(board.generatedProfessions.any { profession -> board.matches(profession, card) }) {
                "Unknown generated profession"
            }
        }
        uuidStateProvider.value = uuid
        connectionIdentified(uuid)
        val newPlayer = Player(
            id = playerId,
            boardId = board.id,
            attrs = PlayerAttributes(color = color),
            card = card,
            config = (board.generatedBalance?.playerConfig() ?: Config()).withEconomyIndex(board.economy),
            businesses = listOf(
                Business(
                    type = BusinessType.WORK,
                    name = card.profession,
                    price = 0,
                    profit = card.salary
                )
            )
        )
        Storage.newPlayer(newPlayer)
        getGlobalEventBus(board.id).emit(GlobalEvent.PlayerChanged(newPlayer))
        updateBoard { copy(playerIds = playerIds + playerId) }
        grantSalary()
        invalidateNextPlayer(board.activePlayerId)
        return newPlayer
    }

    override suspend fun getPlayer(): Player = player()

    override suspend fun executeCommand(envelope: GameCommandEnvelope): GameCommandResponse {
        val currentSnapshot = StorageGameRepository.load(boardIdState.value)
            ?: error("Board not found: ${boardIdState.value}")
        if (envelope.boardId != currentSnapshot.board.id ||
            envelope.playerId != playerId ||
            envelope.command == GameCommand.CompleteRoll ||
            envelope.command == GameCommand.AdvanceTurn ||
            envelope.command is GameCommand.MoveTo ||
            envelope.command is GameCommand.StartCard
        ) {
            return GameCommandResponse(
                status = GameCommandStatus.REJECTED,
                snapshot = currentSnapshot,
                rejection = GameCommandRejection.COMMAND_NOT_AVAILABLE,
            )
        }

        val execution = gameApplicationService.execute(envelope)
            ?: error("Board not found: ${envelope.boardId}")
        if (envelope.command is GameCommand.RollDice &&
            execution is GameExecution.Applied &&
            execution.snapshot.board.diceRolling
        ) {
            scheduleRollCompletion(envelope.boardId, envelope.commandId)
        }
        publish(execution)
        return execution.toResponse()
    }

    private fun scheduleRollCompletion(boardId: String, commandId: String) {
        instanceScope.launch {
            delay(ROLL_COMPLETION_DELAY)
            completePendingRoll(boardId, commandId)
        }
    }

    private suspend fun completePendingRoll(boardId: String, commandId: String) {
        var snapshot = StorageGameRepository.load(boardId) ?: return
        if (!snapshot.board.diceRolling) return
        var attempt = 0
        while (attempt < 2) {
            val execution = gameApplicationService.execute(
                GameCommandEnvelope(
                    commandId = if (attempt == 0) "$commandId:complete" else "$commandId:complete:retry",
                    boardId = boardId,
                    playerId = snapshot.board.activePlayerId,
                    expectedRevision = snapshot.board.revision,
                    command = GameCommand.CompleteRoll,
                ),
            ) ?: return
            when (execution) {
                is GameExecution.Rejected -> {
                    if (execution.reason != GameCommandRejection.REVISION_CONFLICT) return
                    val fresh = StorageGameRepository.load(boardId) ?: return
                    if (!fresh.board.diceRolling) return
                    snapshot = fresh
                    attempt += 1
                }

                is GameExecution.Duplicate -> return
                is GameExecution.Applied -> {
                    publish(execution, boardId)
                    return
                }
            }
        }
    }

    override suspend fun getLedger(): List<LedgerEntry> = Storage.ledger(boardIdState.value)

    override suspend fun updateAttributes(attrs: PlayerAttributes) {
        updatePlayer { copy(attrs = attrs) }
    }

    override fun eventsObserve(): Flow<Event> = eventBus

    override suspend fun getPlayers(): List<Player> = Storage.players(boardIdState.value)

    override suspend fun getBoard(): Board = board()

    override suspend fun sendMoney(receiverId: String, amount: Long) {
        globalEventBus.emit(GlobalEvent.SendMoney(playerId, receiverId, amount))
        updatePlayer { minusCash(amount) }
    }

    override suspend fun sendMessage(text: String) {
        val message = text.trim().take(160)
        if (message.isNotEmpty()) {
            val speech = PlayerSpeech(message, clock.nowEpochMilliseconds() + SPEECH_LIFETIME_MS)
            updatePlayer { copy(speech = speech) }
        }
    }

    override suspend fun rollDice() {
        executeCommand(
            compatibilityEnvelope(
                GameCommand.RollDice(Uuid.random().toString()),
            ),
        )
    }

    override suspend fun takeCard(cardType: BoardCardType) {
        if (cardType !in board().activeDeckTypes()) return
        if (cardType == BoardCardType.Deputy) {
            buyDeputy()
            return
        }
        val trackId = player().location.trackId
        val currentBoard = board()
        val preparedBoard = currentBoard.prepareCardDeck(cardType, trackId)
        if (preparedBoard != currentBoard) {
            updateBoard { prepareCardDeck(cardType, trackId) }
        }
        val card = random.choose(preparedBoard.availableCardIds(cardType, trackId)) ?: return
        selectCard(card, cardType)
    }

    override suspend fun buyCorruptBusiness(card: BoardCard.Chance.CorruptBusiness) {
        val player = player()
        val board = board()
        val canAfford = if (card.oneTimeProfit > 0) {
            board.canMakeVoluntaryPurchase(player, card.price)
        } else {
            board.canBuyBusiness(player, card.price)
        }
        if (!board.isResolvingCard(BoardCardType.Chance) ||
            player.deputies < card.deputies ||
            !canAfford
        ) return
        updatePlayer(LedgerReason.CORRUPTION) {
            val hired = copy(deputies = deputies - card.deputies)
            if (card.oneTimeProfit > 0) {
                hired.minusCash(card.price).plusCash(card.oneTimeProfit)
            } else {
                hired.copy(
                    businesses = businesses + Business(
                        type = BusinessType.CORRUPTION,
                        name = card.description.take(CORRUPT_NAME_LENGTH),
                        price = card.price,
                        profit = card.profit,
                    )
                ).minusCash(card.price)
            }
        }
        nextPlayer()
    }

    override suspend fun buyCorruptLand(card: BoardCard.Chance.CorruptLand) {
        val player = player()
        val board = board()
        if (!board.isResolvingCard(BoardCardType.Chance) ||
            player.deputies < card.deputies ||
            !board.canMakeVoluntaryPurchase(player, card.price)
        ) return
        updatePlayer(LedgerReason.CORRUPTION) {
            copy(
                deputies = deputies - card.deputies,
                landList = landList + Land(
                    name = card.description.take(CORRUPT_NAME_LENGTH),
                    area = card.area,
                    price = card.price,
                    corrupt = true,
                ),
            ).minusCash(card.price)
        }
        nextPlayer()
    }

    override suspend fun reelection() {
        val board = board()
        board.players().filter { it.deputies > 0 }.forEach { player ->
            publishPlayerChange(player.copy(deputies = 0))
        }
        nextPlayer()
    }

    override suspend fun skipDeputies() {
        if (board().activePlayerId != playerId) return
        nextPlayer()
    }

    override suspend fun buyDeputy() {
        val board = board()
        if (!board.isResolvingCard(BoardCardType.Deputy) &&
            BoardCardType.Deputy !in board.canTakeCard
        ) return
        val player = player()
        val deputyPrice = board.economy.indexPrice(player.config.deputyCardPrice)
        if (!board.canMakeVoluntaryPurchase(player, deputyPrice)) return
        updateBoard { discardPileB() }
        val preparedBoard = board()
        val cardId = random.choose(preparedBoard.cards[BoardCardType.Deputy].orEmpty()) ?: return
        updatePlayer(LedgerReason.CORRUPTION) {
            val hired = if (preparedBoard.deputyIsCorrupt(cardId)) deputies + 1 else deputies
            copy(deputies = hired).minusCash(deputyPrice)
        }
        selectCard(cardId, BoardCardType.Deputy)
    }

    private suspend fun selectCard(cardId: Int, cardType: BoardCardType) {
        updateBoard { takeFromDeck(cardId, cardType) }
        val link = CardLink(cardType, cardId)
        val definition = board().cardOrNull(link)?.toCardDefinition(link) ?: return
        val execution = gameApplicationService.execute(
            compatibilityEnvelope(GameCommand.StartCard(definition)),
        ) ?: return
        publish(execution)
    }

    override suspend fun selectCardByNo(cardId: Int, cardType: BoardCardType) {
        val board = board()
        if (board.containsCard(cardId, cardType)) {
            selectCard(cardId, cardType)
        }
    }

    override suspend fun debugMoveToAndSelectCard(cardId: Int, cardType: BoardCardType) {
        val board = board()
        if (!board.canRoll || board.activePlayerId != playerId) return
        if (!board.containsCard(cardId, cardType)) return
        val currentPlayer = player()
        val position = board.placesOf(currentPlayer.location).nearestPlacePosition(
            currentPosition = currentPlayer.location.position,
            cardType = cardType,
        ) ?: return
        processNewPosition(position)
        selectCard(cardId, cardType)
    }

    override suspend fun next() {
        executeCommand(compatibilityEnvelope(GameCommand.EndTurn("legacy.next")))
    }

    private suspend fun compatibilityEnvelope(command: GameCommand): GameCommandEnvelope {
        val currentBoard = board()
        return GameCommandEnvelope(
            commandId = Uuid.random().toString(),
            boardId = currentBoard.id,
            playerId = playerId,
            expectedRevision = currentBoard.revision,
            command = command,
        )
    }

    private suspend fun publish(execution: GameExecution, boardId: String = boardIdState.value) {
        if (execution is GameExecution.Applied) publish(execution.result, boardId)
    }

    private suspend fun publish(result: RuleResult, boardId: String = boardIdState.value) {
        publishGlobalEvents(result, boardId)
        result.notices.forEach { notice ->
            when (notice) {
                is PresentationNotice.BankruptBusiness -> eventBus.emit(Event.BankruptBusiness(notice.business))
                is PresentationNotice.PlayerHadBaby,
                is PresentationNotice.PlayerDivorced,
                is PresentationNotice.PlayerMarried -> Unit

                is PresentationNotice.Resignation -> eventBus.emit(Event.Resignation(notice.business))
                PresentationNotice.DreamOffered -> eventBus.emit(Event.DreamOffered)
                is PresentationNotice.TaxInspectionPaid -> eventBus.emit(Event.TaxInspectionPaid(notice.amount))
                is PresentationNotice.CashSubtracted -> eventBus.emit(Event.SubCash(notice.amount))
                is PresentationNotice.DepositWithdrawn -> eventBus.emit(Event.DepositWithdraw(notice.amount))
                is PresentationNotice.LoanAdded -> eventBus.emit(Event.LoanAdded(notice.amount))
                is PresentationNotice.PlayerBankrupt -> eventBus.emit(
                    Event.PlayerBankrupt(notice.liquidatedValue, notice.repaidDebt, notice.remainingDebt),
                )
            }
        }
    }

    private fun GameExecution.toResponse(): GameCommandResponse = when (this) {
        is GameExecution.Applied -> GameCommandResponse(GameCommandStatus.APPLIED, snapshot)
        is GameExecution.Duplicate -> GameCommandResponse(GameCommandStatus.DUPLICATE, snapshot)
        is GameExecution.Rejected -> GameCommandResponse(GameCommandStatus.REJECTED, snapshot, reason)
    }

    private suspend fun invalidateNextPlayer(activePlayerId: String) {
        val board = board()
        val active = Storage.getPlayerOrNull(activePlayerId)
        if (activePlayerId.isEmpty() || active == null || !active.isActiveOn(board)) {
            nextPlayer()
        }
    }

    private suspend fun recoverStuckTurn() {
        val current = board()
        if (current.activePlayerId != playerId) return
        val recovery = current.stuckTurnRecovery(Storage.getPlayerOrNull(current.activePlayerId))
        val command = recovery.command() ?: return
        LOGGER.warn("Recovering stuck turn on board ${current.id} for $playerId with $recovery")
        val execution = gameApplicationService.execute(
            GameCommandEnvelope(
                commandId = Uuid.random().toString(),
                boardId = current.id,
                playerId = current.activePlayerId,
                expectedRevision = current.revision,
                command = command,
            ),
        ) ?: return
        publish(execution)
    }

    private suspend fun nextPlayer() {
        val execution = gameApplicationService.execute(
            compatibilityEnvelope(GameCommand.AdvanceTurn),
        ) ?: return
        publish(execution)
    }

    override suspend fun takeSalary() {
        if (player().salaryPosition == null) return
        grantSalary()
    }

    private suspend fun grantSalary() {
        updatePlayer(LedgerReason.SALARY) {
            val cashFlow = cashFlow()
            (if (cashFlow >= 0) {
                plusCash(cashFlow)
            } else {
                minusCash(cashFlow.absoluteValue)
            }).copy(salaryPosition = null)
        }
    }

    private suspend fun buyBusiness(business: Business, doNext: suspend () -> Unit = {}) {
        val buyer = player()
        val currentBusiness = buyer.businesses
        when (buyer.careerChoiceFor(business)) {
            CareerChoice.DISMISSAL -> if (business.fromAuction) {
                updatePlayer {
                    copy(businesses = currentBusiness.filter { it.type == BusinessType.WORK } + business)
                        .minusCash(business.price)
                }
                currentBusiness.find { it.type == BusinessType.WORK }?.let { work ->
                    eventBus.emit(Event.Fired(work))
                }
                doNext()
            } else {
                eventBus.emit(Event.ConfirmDismissal(business))
            }

            CareerChoice.SELL_ALL -> eventBus.emit(Event.ConfirmSellingAllBusiness(business))

            null -> {
                updatePlayer {
                    copy(businesses = currentBusiness + business)
                        .minusCash(business.price)
                }
                doNext()
            }
        }
    }

    override suspend fun buyBusiness(business: Business) {
        val board = board()
        if (board.partnershipOffer != null ||
            !board.isResolvingCard(
                BoardCardType.SmallBusiness,
                BoardCardType.MediumBusiness,
                BoardCardType.BigBusiness,
            ) || !board.canBuyBusiness(player(), business.price)
        ) return
        buyBusiness(business) { nextPlayer() }
    }

    override suspend fun dismissalConfirmed(business: Business) {
        val board = board()
        if (board.partnershipOffer != null ||
            !board.isResolvingCard(
                BoardCardType.SmallBusiness,
                BoardCardType.MediumBusiness,
                BoardCardType.BigBusiness,
            ) || !board.canBuyBusiness(player(), business.price)
        ) return
        updatePlayer {
            val newBusinesses = businesses.filter { it.type != BusinessType.WORK } + business
            copy(businesses = newBusinesses).minusCash(business.price)
        }
        nextPlayer()
    }

    override suspend fun sellingAllBusinessConfirmed(business: Business) {
        val board = board()
        if (board.partnershipOffer != null ||
            !board.isResolvingCard(
                BoardCardType.SmallBusiness,
                BoardCardType.MediumBusiness,
                BoardCardType.BigBusiness,
            ) || !board.canBuyBusiness(player(), business.price)
        ) return
        updatePlayer {
            val refund = businesses.sumOf { it.price }
            copy(businesses = listOf(business))
                .plusCash(refund)
                .minusCash(business.price)
        }
        nextPlayer()
    }

    private suspend fun processNewPosition(newPosition: Int) {
        val execution = gameApplicationService.execute(
            compatibilityEnvelope(GameCommand.MoveTo(newPosition)),
        ) ?: return
        publish(execution)
    }

    override suspend fun minusCash(price: Long) {
        updatePlayer { minusCash(price) }
    }

    override suspend fun payExpenses(card: BoardCard.Expenses) {
        val currentBoard = board()
        val currentPlayer = player()
        if (!currentBoard.isActivePlayer(currentPlayer) || !currentBoard.isResolvingCard(BoardCardType.Expenses)) return
        if (!currentPlayer.mustPay(card)) {
            nextPlayer()
            return
        }
        updatePlayer(LedgerReason.EXPENSE) {
            val expense = expenseAfterPets(card.price)
            expense.player.minusCash(expense.amount)
        }
        nextPlayer()
    }

    private suspend fun updateBoard(change: suspend Board.() -> Board) {
        val id = boardIdState.value
        boardMutex(id).withLock {
            Storage.updateBoard(board().change())
        }
    }

    private suspend fun updatePlayer(
        reason: LedgerReason = LedgerReason.OTHER,
        change: suspend Player.() -> Player,
    ) {
        val id = playerId
        var updatedPlayer: Player? = null
        playerMutex(id).withLock {
            val currentBoard = Storage.getBoardOrNull(boardIdState.value) ?: return@withLock
            if (id !in currentBoard.playerIds) return@withLock
            val previousPlayer = Storage.getPlayerOrNull(id) ?: return@withLock
            val changed = previousPlayer.change()
            val newPlayer = changed.withRecentChanges(previousPlayer)
            Storage.updatePlayer(newPlayer)
            updatedPlayer = newPlayer
        }
        updatedPlayer?.let { player ->
            getGlobalEventBus(player.boardId).emit(GlobalEvent.PlayerChanged(player))
            Storage.appendLedger(player, reason, board().economy)
            checkVictory(player)
        }
    }

    private suspend fun checkVictory(player: Player) {
        checkVictory(boardIdState.value, player)
    }

    private fun Player.plusCash(value: Long): Player {
        return withFinancialAccount(sharedMoneyService.addCash(financialAccount(), value))
    }

    private suspend fun Player.minusCash(
        value: Long,
        isFundBuy: Boolean = false,
        debtKind: DebtKind = DebtKind.CREDIT_LINE,
    ): Player {
        val board = board()
        if (value == 0L) return this
        eventBus.emit(Event.SubCash(value))
        val result = sharedMoneyService.pay(
            account = financialAccount(),
            amount = value,
            policy = PaymentPolicy(
                useFunds = !isFundBuy && config.hasFunds,
                loanLimit = board.loanLimit,
                creditRatePercent = (debtRateFor(debtKind, config.loadRate) + board.economy.macroCycle.loanRateDeltaPercent)
                    .coerceAtLeast(1),
                debtId = debtIdFor(debtKind),
                debtKind = debtKind,
            ),
        )
        val usedFunds = result.events.any { it is PaymentEvent.FundsWithdrawn }
        result.events.forEach { paymentEvent ->
            when (paymentEvent) {
                is PaymentEvent.DepositWithdrawn -> if (!usedFunds && result.account.loan == loan) {
                    eventBus.emit(Event.DepositWithdraw(paymentEvent.amount))
                }

                is PaymentEvent.LoanAdded -> if (!usedFunds) {
                    eventBus.emit(Event.LoanAdded(paymentEvent.amount))
                }

                is PaymentEvent.LoanLimitExceeded,
                is PaymentEvent.FundsWithdrawn -> Unit
            }
        }
        return withFinancialAccount(result.account).settleBankruptcy(board)
    }

    private suspend fun Player.settleBankruptcy(board: Board): Player {
        if (!isOverLoanLimit(board.loanLimit)) return this
        val outcome = liquidatedForBankruptcy()
        eventBus.emit(
            Event.PlayerBankrupt(outcome.liquidatedValue, outcome.repaidDebt, outcome.remainingDebt),
        )
        return outcome.player
    }

    override suspend fun buyThing(card: BoardCard.Shopping) {
        val board = board()
        val price = player().shoppingPrice(card.price)
        if (!board.isResolvingCard(BoardCardType.Shopping) ||
            !board.canMakeVoluntaryPurchase(player(), price)
        ) return
        buyShopping(card.shopType, card.petSpecies, price)
        nextPlayer()
    }

    private suspend fun buyShopping(shopType: ShopType, species: PetSpecies?, price: Long) {
        updatePlayer(LedgerReason.CONSUMER_PURCHASE) {
            val updated = when (shopType) {
                ShopType.AUTO -> copy(cars = cars + 1)
                ShopType.HOUSE -> copy(cottage = cottage + 1)
                ShopType.APARTMENT -> copy(apartment = apartment + 1)
                ShopType.YACHT -> copy(yacht = yacht + 1)
                ShopType.FLY -> copy(flight = flight + 1)
                ShopType.ANIMAL -> withPet(species ?: PetSpecies.CAT)
            }
            val debtKind = when (shopType) {
                ShopType.HOUSE, ShopType.APARTMENT -> DebtKind.MORTGAGE
                else -> DebtKind.CONSUMER
            }
            updated.minusCash(price, debtKind = debtKind)
        }
    }

    override suspend fun changePosition(position: Int) {
        processNewPosition(position)
    }

    override suspend fun debugChangePosition(location: PlayerLocation) {
        val position = location.position.coerceIn(0, board().placesOf(location.trackId).lastIndex)
        if (location.trackId != player().location.trackId) {
            updatePlayer {
                copy(location = PlayerLocation(position = position, trackId = location.trackId))
            }
        }
        processNewPosition(position)
    }

    override suspend fun debugUpdatePlayer(values: DebugPlayerValues) {
        updatePlayer {
            withDebugValues(values)
        }
    }

    private suspend fun buyEstate(estate: Estate, doNext: suspend () -> Unit = {}) {
        updatePlayer {
            copy(estateList = estateList + estate).minusCash(estate.price, debtKind = DebtKind.MORTGAGE)
        }
        doNext()
    }

    override suspend fun buyEstate(estate: Estate) {
        val board = board()
        if (!board.isResolvingCard(BoardCardType.Chance) ||
            !board.canMakeVoluntaryPurchase(player(), estate.price)
        ) return
        buyEstate(estate) { nextPlayer() }
    }

    private suspend fun buyLand(land: Land, doNext: suspend () -> Unit = {}) {
        updatePlayer {
            copy(landList = landList + land).minusCash(land.price, debtKind = DebtKind.MORTGAGE)
        }
        doNext()
    }

    override suspend fun buyLand(land: Land) {
        val board = board()
        if (!board.isResolvingCard(BoardCardType.Chance) ||
            !board.canMakeVoluntaryPurchase(player(), land.price)
        ) return
        buyLand(land) { nextPlayer() }
    }

    override suspend fun randomJob(card: BoardCard.Chance.RandomJob) {
        updatePlayer(LedgerReason.SALARY) { plusCash(card.profit) }
        nextPlayer()
    }

    override suspend fun investInScam(card: BoardCard.Chance.Scam) {
        val currentBoard = board()
        val currentPlayer = player()
        if (!currentBoard.isActivePlayer(currentPlayer)) return
        if (!currentBoard.isResolvingCard(BoardCardType.Chance)) return
        if (!currentBoard.canMakeVoluntaryPurchase(currentPlayer, card.price)) return

        val reason = if (card.venture) LedgerReason.RISK_INVESTMENT else LedgerReason.SCAM
        val paidOff = random.nextInt(0, 100) < card.successPercentage
        minusCash(card.price)
        if (paidOff) {
            updatePlayer(reason) { plusCash(card.promisedProfit) }
        }
        eventBus.emit(Event.ScamResolved(card.price, if (paidOff) card.promisedProfit else 0))
        nextPlayer()
    }

    override suspend fun declineScam() {
        val currentBoard = board()
        if (!currentBoard.isActivePlayer(player())) return
        if (!currentBoard.isResolvingCard(BoardCardType.Chance)) return
        nextPlayer()
    }

    override suspend fun applyMarketCrash(card: BoardCard.EventStore.MarketCrash) {
        val currentBoard = board()
        if (!currentBoard.isActivePlayer(player())) return
        if (!currentBoard.isResolvingCard(BoardCardType.EventStore)) return

        updateBoard {
            copy(economy = economy.withSectorDip(card.sector, card.sectorDropPercentage))
        }
        val updatedBoard = board()
        updatedBoard.players().forEach { holder ->
            if (holder.sharesList.isEmpty()) return@forEach
            val outcome = updatedBoard.applyMarketCrash(holder.sharesList, card)
            if (outcome.markdowns.isEmpty()) return@forEach
            val marked = holder.copy(sharesList = outcome.shares).withTrackedFinancialChanges(holder)
            publishPlayerChange(marked)
            Storage.appendLedger(marked, LedgerReason.MARKET_CRASH, updatedBoard.economy)
            globalEventBus.emit(GlobalEvent.MarketCrashed(holder.id, card.sector, outcome.lostValue))
        }
        nextPlayer()
    }

    private suspend fun purchaseShares(shares: Shares) {
        updatePlayer {
            copy(sharesList = sharesList + shares).minusCash(shares.price)
        }
    }

    override suspend fun buyShares(shares: Shares, totalCount: Long) {
        val currentBoard = board()
        val currentPlayer = player()
        require(currentBoard.activePlayerId == playerId) { "Only the active player can buy shares" }
        require(currentBoard.isResolvingCard(BoardCardType.Chance)) { "No share purchase is active" }
        val auction = currentBoard.auction as? Auction.SharesAuction
        val availableCount = auction?.shares?.count ?: currentBoard.sharesCount ?: totalCount
        require(shares.count in 1..availableCount) { "Invalid shares count" }
        require(currentBoard.canMakeVoluntaryPurchase(currentPlayer, shares.price)) { "Not enough available credit" }
        purchaseShares(shares)
        val remainingCount = availableCount - shares.count
        if (remainingCount == 0L) {
            nextPlayer()
            return
        }
        updateBoard {
            copy(
                sharesCount = remainingCount,
                auction = auction?.copy(shares = auction.shares.copy(count = remainingCount)) ?: this.auction,
                bidList = if (auction != null) bidList.filter { it.count <= remainingCount } else bidList,
            )
        }
    }

    override suspend fun extendBusiness(
        business: Business,
        card: BoardCard.EventStore.BusinessExtending
    ) {
        updatePlayer {
            val extendedBusiness = business.copy(extentions = business.extentions + card.profit)
            copy(businesses = businesses.replace(business, extendedBusiness))
        }
        nextPlayer()
    }

    override suspend fun sellLands(area: Long, priceOfUnit: Long) {
        if (area <= 0 || priceOfUnit <= 0) return
        val currentBoard = board()
        updatePlayer(LedgerReason.MARKET_SALE) {
            val regularLands = landList.filterNot(currentBoard::isCorruptLand)
            val totalArea = regularLands.sumOf { it.area }
            if (totalArea >= area) {
                var remainder = area
                val updatedLands = landList.toMutableList()
                regularLands.forEach { land ->
                    if (remainder == 0L) return@forEach
                    updatedLands.remove(land)
                    if (land.area <= remainder) {
                        remainder -= land.area
                    } else {
                        updatedLands += land.copy(area = land.area - remainder)
                        remainder = 0
                    }
                }
                copy(landList = updatedLands).plusCash(area * priceOfUnit)
            } else {
                this
            }
        }
        updateBoard {
            copy(processedPlayerIds = processedPlayerIds + playerId)
        }
        passLand()
    }

    override suspend fun sellCorruptBusiness(business: Business, salePercentage: Long) {
        if (salePercentage !in 200..1_000) return
        val currentBoard = board()
        if (currentBoard.takenCard?.type != BoardCardType.EventStore || playerId in currentBoard.processedPlayerIds) return
        val ownedBusiness = player().businesses.firstOrNull { it == business && it.type == BusinessType.CORRUPTION }
            ?: return
        updatePlayer(LedgerReason.MARKET_SALE) {
            val updatedBusinesses = businesses.toMutableList().apply { remove(ownedBusiness) }
            copy(businesses = updatedBusinesses)
                .plusCash(ownedBusiness.price * salePercentage / 100)
        }
        updateBoard { copy(processedPlayerIds = processedPlayerIds + playerId) }
        passCorruptBusiness()
    }

    override suspend fun sellCorruptLands(area: Long, priceOfUnit: Long) {
        if (area <= 0 || priceOfUnit <= 0) return
        val currentBoard = board()
        if (currentBoard.takenCard?.type != BoardCardType.EventStore || playerId in currentBoard.processedPlayerIds) return
        val corruptLands = player().landList.filter(currentBoard::isCorruptLand)
        val corruptArea = corruptLands.sumOf { it.area }
        if (area > corruptArea) return
        updatePlayer(LedgerReason.MARKET_SALE) {
            var remainder = area
            val updatedLands = landList.toMutableList()
            corruptLands.forEach { land ->
                if (remainder == 0L) return@forEach
                updatedLands.remove(land)
                if (land.area <= remainder) {
                    remainder -= land.area
                } else {
                    updatedLands += land.copy(area = land.area - remainder, corrupt = true)
                    remainder = 0
                }
            }
            copy(landList = updatedLands).plusCash(area * priceOfUnit)
        }
        updateBoard { copy(processedPlayerIds = processedPlayerIds + playerId) }
        passCorruptLand()
    }

    override suspend fun sellShares(
        card: BoardCard.EventStore.Shares,
        count: Long
    ) {
        val board = board()
        val activeCard = board.generatedShareEventOrNull()
        if (activeCard != null && activeCard.sharesType != card.sharesType) return
        val resolvedCard = activeCard ?: card
        val ownedCount = player().sharesList
            .filter { it.type == resolvedCard.sharesType }
            .sumOf { it.count }
        if (count <= 0 || count > ownedCount) return
        if (resolvedCard.forcedSale && count != ownedCount) return
        updatePlayer(LedgerReason.MARKET_SALE) {
            var resultList = sharesList.toMutableList()
            val sharesByType = resultList.filter { it.type == resolvedCard.sharesType }
            var needToSell = count
            var index = 0
            while (needToSell != 0L && index < sharesByType.size) {
                val shares = sharesByType[index]
                if (needToSell < shares.count) {
                    resultList = resultList.replace(
                        shares,
                        shares.copy(count = shares.count - needToSell)
                    ).toMutableList()
                    break
                } else if (needToSell == shares.count) {
                    resultList.remove(shares)
                    break
                } else {
                    resultList.remove(shares)
                    needToSell -= shares.count
                    index += 1
                }
            }
            copy(sharesList = resultList).plusCash(count * resolvedCard.price)
        }
        updateBoard {
            copy(processedPlayerIds = processedPlayerIds + playerId)
        }
        passShares(resolvedCard.sharesType)
    }

    override suspend fun sellEstate(
        card: List<Estate>,
        price: Long
    ) {
        updatePlayer(LedgerReason.MARKET_SALE) {
            copy(estateList = estateList - card.toSet()).plusCash(card.size * price)
        }
        updateBoard {
            copy(processedPlayerIds = processedPlayerIds + playerId)
        }
        passEstate()
    }

    override suspend fun passLand() {
        val initialBoard = board()
        if (player().landList.any { !initialBoard.isCorruptLand(it) }) {
            updateBoard { copy(processedPlayerIds = processedPlayerIds + playerId) }
        }
        val currentBoard = board()
        val owners = currentBoard.activePlayers(currentBoard.players())
            .filter { current -> current.landList.any { !currentBoard.isCorruptLand(it) } }
            .map { it.id }
            .toSet()
        if (marketEventIsComplete(currentBoard.processedPlayerIds, owners)) {
            nextPlayer()
        }
    }

    override suspend fun passCorruptBusiness() {
        completeOptionalMarketEvent { current ->
            current.businesses.any { it.type == BusinessType.CORRUPTION }
        }
    }

    override suspend fun passCorruptLand() {
        val currentBoard = board()
        completeOptionalMarketEvent { current -> current.landList.any(currentBoard::isCorruptLand) }
    }

    private suspend fun completeOptionalMarketEvent(ownsRelevantAsset: (Player) -> Boolean) {
        if (ownsRelevantAsset(player())) {
            updateBoard { copy(processedPlayerIds = processedPlayerIds + playerId) }
        }
        val currentBoard = board()
        val owners = currentBoard.activePlayers(currentBoard.players())
            .filter(ownsRelevantAsset)
            .map { it.id }
            .toSet()
        if (marketEventIsComplete(currentBoard.processedPlayerIds, owners)) {
            nextPlayer()
        }
    }

    override suspend fun passShares(sharesType: String) {
        val initialBoard = board()
        val activeCard = initialBoard.generatedShareEventOrNull()
        if (activeCard != null && activeCard.sharesType != sharesType) return
        val playerHasShares = player().sharesList.any { it.type == sharesType }
        if (activeCard?.forcedSale == true &&
            activeCard.sharesType == sharesType &&
            playerHasShares
        ) return
        if (playerHasShares) {
            updateBoard { copy(processedPlayerIds = processedPlayerIds + playerId) }
        }
        val currentBoard = board()
        val owners = currentBoard.activePlayers(currentBoard.players())
            .filter { current -> current.sharesList.any { it.type == sharesType } }
            .map { it.id }
            .toSet()
        if (marketEventIsComplete(currentBoard.processedPlayerIds, owners)) {
            nextPlayer()
        }
    }

    override suspend fun passEstate() {
        if (player().estateList.isNotEmpty()) {
            updateBoard { copy(processedPlayerIds = processedPlayerIds + playerId) }
        }
        val currentBoard = board()
        val owners = currentBoard.activePlayers(currentBoard.players()).filter { it.estateList.isNotEmpty() }
            .map { it.id }.toSet()
        if (marketEventIsComplete(currentBoard.processedPlayerIds, owners)) {
            nextPlayer()
        }
    }

    override suspend fun playHighRiskInvestment(stake: Long, guess: Int) {
        if (guess !in 1..6) return
        playInvestmentGame(stake, player().config.highRiskMultiplier, { dice -> dice == guess }) { outcome ->
            Event.HighRiskPlayed(outcome, guess)
        }
    }

    override suspend fun playMediumRiskInvestment(stake: Long, even: Boolean) {
        playInvestmentGame(stake, player().config.mediumRiskMultiplier, { dice -> (dice % 2 == 0) == even }) { outcome ->
            Event.MediumRiskPlayed(outcome, even)
        }
    }

    private suspend fun playInvestmentGame(
        stake: Long,
        multiplier: Long,
        isWin: (Int) -> Boolean,
        event: (InvestmentOutcome) -> Event,
    ) {
        val player = player()
        if (!canInvestOnSalary()) return
        if (!board().canMakeVoluntaryPurchase(player, stake)) return
        val dice = random.nextInt(1, 7)
        val payout = if (isWin(dice)) stake * multiplier else 0L
        updatePlayer {
            val afterStake = minusCash(stake)
            if (payout > 0) afterStake.plusCash(payout) else afterStake
        }
        consumeInvestment()
        eventBus.emit(event(InvestmentOutcome(dice = dice, stake = stake, payout = payout)))
    }

    private suspend fun consumeInvestment() {
        if (player().salaryPosition != null) grantSalary()
        updatePlayer { copy(investmentPosition = null) }
        nextPlayer()
    }

    private suspend fun canInvestOnSalary(): Boolean {
        val board = board()
        if (board.activePlayerId != playerId) return false
        val player = player()
        return player.investmentPosition != null && player.location.position == player.investmentPosition
    }

    override suspend fun investInFund(amount: Long) {
        val player = player()
        val salaryPosition = player.investmentPosition ?: return
        if (!canInvestOnSalary()) return
        if (!board().canBuyWithCashAndDeposit(player, amount)) return
        val rate = board().placesOf(player.location).fundRateAtSalary(
            salaryPosition,
            player.config.salaryFundRates,
        )
        updatePlayer(LedgerReason.FUND) {
            val sameRate = funds.find { it.rate == rate }
            val newFunds = if (sameRate != null) {
                funds.replace(sameRate, sameRate.copy(amount = sameRate.amount + amount))
            } else {
                funds + Fund(rate = rate, amount = amount)
            }
            copy(funds = newFunds).minusCash(amount, isFundBuy = true)
        }
        consumeInvestment()
    }

    override suspend fun capitalizeFunds() {
        val player = player()
        val capitalization = player.startCapitalization ?: return
        val rateOverride = if (capitalization.landed) player.config.fundStartRate else null
        val (newFunds, profit) = player.funds.capitalize(rateOverride, player.config.fundBaseRate)
        updatePlayer(LedgerReason.FUND) {
            copy(funds = newFunds, startCapitalization = null)
        }
        eventBus.emit(Event.FundsCapitalized(profit))
    }

    override suspend fun toDeposit(amount: Long) {
        updatePlayer(LedgerReason.DEPOSIT) {
            copy(deposit = deposit + amount).minusCash(amount)
        }
    }

    override suspend fun repayLoan(amount: Long) {
        val order = player().resolvedDebts().avalancheOrder().firstOrNull() ?: return
        repayDebt(order.id, amount)
    }

    override suspend fun repayDebt(debtId: String, amount: Long) {
        updatePlayer(LedgerReason.LOAN_REPAYMENT) {
            require(amount > 0) { "Repayment must be positive" }
            val debts = resolvedDebts()
            val debt = debts.firstOrNull { it.id == debtId } ?: error("Unknown debt: $debtId")
            require(amount <= debt.principal) { "Repayment exceeds the debt" }
            require(amount <= balance()) { "Not enough money for repayment" }
            withFinancialAccount(
                sharedMoneyService.repay(financialAccount(), debtId, amount),
            )
        }
    }

    override suspend fun advertiseAuction(auction: Auction) {
        val board = board()
        if (board.activePlayerId != playerId || board.partnershipOffer != null) return
        updateBoard {
            copy(auction = auction, bidList = emptyList())
        }
    }

    override suspend fun sellBid(bid: Bid) {
        val board = board()
        if (board.activePlayerId != playerId) return
        val auction = board.auction ?: return
        if (board.bidList.none { it.playerId == bid.playerId && it.bid == bid.bid && it.count == bid.count }) return
        if (auction is Auction.SharesAuction && auction.shares.count < bid.count) return
        val profit = auction.getProfit(bid)
        updatePlayer { plusCash(profit) }
        if (auction !is Auction.SharesAuction) {
            updateBoard {
                copy(auction = null, bidList = emptyList())
            }
            nextPlayer()
        } else {
            val remainingCount = auction.shares.count - bid.count
            if (remainingCount == 0L) {
                nextPlayer()
            } else {
                updateBoard {
                    copy(
                        auction = auction.copy(
                            shares = auction.shares.copy(count = remainingCount)
                        ),
                        bidList = bidList.filter { it.playerId != bid.playerId }
                    )
                }
            }
        }
        globalEventBus.emit(GlobalEvent.BidSelled(bid, auction))
    }

    override suspend fun makeBid(price: Long, count: Long) {
        val board = board()
        val auction = board.auction ?: return
        if (board.activePlayerId == playerId) return
        if (price <= 0) return
        if (auction is Auction.SharesAuction) {
            if (count <= 0 || count > auction.shares.count) return
        }
        val minBid = auction.minimumBid(board.bidList)
        if (price < minBid) return
        val player = player()
        if (auction is Auction.SharesAuction && count > Long.MAX_VALUE / price) return
        val totalPrice = if (auction is Auction.SharesAuction) price * count else price
        if (!player.isActiveOn(board) || !board.hasAvailableCredit(player, totalPrice)) return
        updateBoard {
            copy(bidList = bidList.filter { it.playerId != playerId } + Bid(playerId, price, count))
        }
    }

    override suspend fun enterOuterCircle() {
        val currentPlayer = player()
        val currentBoard = board()
        val transition = currentBoard.availableTransition(currentPlayer, currentBoard.canRoll) ?: return
        executeCommand(compatibilityEnvelope(GameCommand.EnterTransition(transition.id)))
    }

    override suspend fun buyDream() {
        val currentBoard = board()
        val currentPlayer = player()
        val dream = currentBoard.dreamForSaleTo(currentPlayer) ?: return
        var dreamClaimed = false
        updateBoard {
            if (dream.id !in purchasedDreamIds) {
                dreamClaimed = true
                copy(purchasedDreamIds = purchasedDreamIds + dream.id)
            } else {
                this
            }
        }
        if (!dreamClaimed) return
        updatePlayer {
            copy(purchasedDreamIds = purchasedDreamIds + dream.id).minusCash(dream.price)
        }
        nextPlayer()
    }

    override suspend fun selectDream(dreamId: String) {
        val currentBoard = board()
        val allowed = currentBoard.canSelectDream(
            dreamId = dreamId,
            playerId = playerId,
            players = Storage.players(currentBoard.id),
        )
        if (!allowed) return
        updatePlayer {
            copy(selectedDreamId = dreamId)
        }
    }

    private suspend fun buyLot(
        auction: Auction,
        bid: Bid
    ) {
        when (auction) {
            is Auction.BusinessAuction -> {
                val business = auction.business.copy(price = bid.bid, fromAuction = true)
                buyBusiness(business) {
                    LOGGER.info("Change ${this@RaceRatServiceImpl.hashCode()} auction is buying business")
                }
                eventBus.emit(Event.BidBusinessAuctionSuccessBuy)
            }

            is Auction.EstateAuction -> {
                buyEstate(auction.estate.copy(price = bid.bid)) {
                    LOGGER.info("Change ${this@RaceRatServiceImpl.hashCode()} auction is buying estate")
                }
                eventBus.emit(Event.BidEstateAuctionSuccessBuy)
            }

            is Auction.LandAuction -> {
                buyLand(auction.land.copy(price = bid.bid)) {
                    LOGGER.info("Change ${this@RaceRatServiceImpl.hashCode()} auction is buying land")
                }
                eventBus.emit(Event.BidLandAuctionSuccessBuy)
            }

            is Auction.SharesAuction -> {
                purchaseShares(auction.shares.copy(count = bid.count, buyPrice = bid.bid))
                eventBus.emit(Event.BidSharesAuctionSuccessBuy)
            }

            is Auction.ShoppingAuction -> {
                buyShopping(auction.shopType, auction.petSpecies, bid.bid)
                eventBus.emit(Event.BidShoppingAuctionSuccessBuy)
            }
        }
    }

    override suspend fun proposeTrade(buyerId: String, asset: TradeAsset, price: Long) {
        val boardId = boardIdState.value
        boardMutex(boardId).withLock {
            val currentBoard = Storage.getBoard(boardId)
            val seller = Storage.getPlayer(playerId)
            val validation = currentBoard.validateTradeProposal(seller, buyerId, asset, price)
            require(validation is TradeValidation.Valid) {
                (validation as TradeValidation.Invalid).reason
            }
            val offer = TradeOffer(
                id = Uuid.random().toString(),
                sellerId = seller.id,
                buyerId = buyerId,
                asset = asset,
                price = price,
                createdAtEpochMs = clock.nowEpochMilliseconds(),
            )
            Storage.updateBoard(
                currentBoard.copy(
                    tradeOffers = currentBoard.tradeOffers.filterNot {
                        it.sellerId == seller.id && it.buyerId == buyerId && it.asset == asset
                    } + offer,
                )
            )
        }
    }

    override suspend fun acceptTrade(offerId: String) {
        val boardId = boardIdState.value
        val settled = boardMutex(boardId).withLock {
            val currentBoard = Storage.getBoard(boardId)
            val offer = currentBoard.tradeOffers.firstOrNull { it.id == offerId } ?: return
            require(offer.buyerId == playerId) { "Only the buyer can accept this trade offer" }
            val seller = Storage.getPlayer(offer.sellerId)
            val buyer = Storage.getPlayer(offer.buyerId)
            val settlement = currentBoard.settleTrade(seller, buyer, offer)
            val updatedSeller = settlement.seller.withTrackedFinancialChanges(seller)
            val updatedBuyer = settlement.buyer.withTrackedFinancialChanges(buyer)
            Storage.updatePlayer(updatedSeller)
            Storage.updatePlayer(updatedBuyer)
            val latestBoard = Storage.getBoard(boardId)
            Storage.updateBoard(
                latestBoard.copy(
                    tradeOffers = latestBoard.tradeOffers.filterNot {
                        it.id == offerId || (it.sellerId == offer.sellerId && !updatedSeller.ownsTradeAsset(it.asset))
                    },
                )
            )
            SettledTrade(currentBoard.economy, listOf(updatedSeller, updatedBuyer))
        }
        val bus = getGlobalEventBus(boardId)
        settled.parties.forEach { party ->
            bus.emit(GlobalEvent.PlayerChanged(party))
            Storage.appendLedger(party, LedgerReason.TRANSFER, settled.economy)
        }
        settled.parties.forEach { party -> checkVictory(boardId, party) }
    }

    private class SettledTrade(val economy: EconomyIndex, val parties: List<Player>)

    override suspend fun declineTrade(offerId: String) {
        val boardId = boardIdState.value
        boardMutex(boardId).withLock {
            val currentBoard = Storage.getBoard(boardId)
            val offer = currentBoard.tradeOffers.firstOrNull { it.id == offerId } ?: return
            require(offer.buyerId == playerId || offer.sellerId == playerId) {
                "Only trade participants can decline or cancel an offer"
            }
            Storage.updateBoard(
                currentBoard.copy(
                    tradeOffers = currentBoard.tradeOffers.filterNot { it.id == offerId },
                )
            )
        }
    }

    override suspend fun addBot(profile: BotProfile): Player {
        val currentBoard = board()
        check(currentBoard.generationProgress.isPlayable) { "Board generation is not ready to play" }
        val existingPlayers = currentBoard.players()
        val usedColors = existingPlayers.map { it.attrs.color }.toSet()
        val color = pointerColors.firstOrNull { it !in usedColors }
            ?: pointerColors[existingPlayers.size % pointerColors.size]
        val botIndex = existingPlayers.count { it.botProfile == profile } + 1
        val label = when (profile) {
            BotProfile.CONSERVATIVE -> "🤖 Консерватор"
            BotProfile.SPECULATOR -> "🤖 Спекулянт"
        }
        val botName = if (botIndex == 1) label else "$label #$botIndex"
        val profession = currentBoard.generatedProfessions.takeIf { it.isNotEmpty() }?.let { list ->
            list[random.nextInt(0, list.size)]
        }
        val card = if (profession != null) {
            val localizedName = currentBoard.professionsFor(profession.gender)
                .firstOrNull { it.id == profession.id }?.name ?: profession.name
            PlayerCard(
                name = botName,
                profession = localizedName,
                salary = profession.salary,
                rent = profession.rent,
                food = profession.food,
                cloth = profession.cloth,
                transport = profession.transport,
                phone = profession.phone,
            )
        } else {
            PlayerCard(
                name = botName,
                profession = "Analyst",
                salary = 1_000,
                rent = 200,
                food = 150,
                cloth = 50,
                transport = 50,
                phone = 30,
            )
        }
        val botId = "bot-${Uuid.random()}"
        val baseBot = Player(
            id = botId,
            boardId = currentBoard.id,
            attrs = PlayerAttributes(color = color),
            card = card,
            config = (currentBoard.generatedBalance?.playerConfig() ?: Config()).withEconomyIndex(currentBoard.economy),
            businesses = listOf(
                Business(
                    type = BusinessType.WORK,
                    name = card.profession,
                    price = 0,
                    profit = card.salary,
                )
            ),
            selectedDreamId = currentBoard.dreams.firstOrNull()?.id,
            botProfile = profile,
        )
        val initialCash = baseBot.cashFlow().coerceAtLeast(card.salary)
        val bot = baseBot.copy(cash = initialCash)
        Storage.newPlayer(bot)
        getGlobalEventBus(currentBoard.id).emit(GlobalEvent.PlayerChanged(bot))
        updateBoard { copy(playerIds = playerIds + botId) }
        invalidateNextPlayer(currentBoard.activePlayerId)
        return bot
    }

    override suspend fun removeBot(botId: String) {
        val boardId = boardIdState.value
        val needsTurnAdvance = BotTurnRunner.withBoardLock(boardId) {
            boardMutex(boardId).withLock {
                playerMutex(botId).withLock {
                    val currentBoard = Storage.getBoard(boardId)
                    val target = Storage.getPlayerOrNull(botId)
                    if (target == null) {
                        if (botId !in currentBoard.playerIds) return@withLock false
                    } else {
                        require(target.isBot && target.boardId == boardId) { "Target player is not a bot on this board" }
                    }
                    val wasActive = currentBoard.activePlayerId == botId
                    val updated = currentBoard.withoutPlayer(botId)
                    Storage.updateBoardImmediate(updated)
                    Storage.removePlayer(botId)
                    LOGGER.info("Removed bot $botId from board $boardId (remaining=${updated.playerIds.size})")
                    wasActive
                }
            }.also {
                playerMutexes.remove(botId)
            }
        }
        if (needsTurnAdvance) {
            invalidateNextPlayer("")
        }
    }

    override suspend fun rebirth(): Board {
        val boardId = boardIdState.value
        val targetId = playerId
        val (updatedBoard, needsTurnAdvance) = BotTurnRunner.withBoardLock(boardId) {
            boardMutex(boardId).withLock {
                playerMutex(targetId).withLock {
                    val currentBoard = Storage.getBoard(boardId)
                    val wasActive = currentBoard.activePlayerId == targetId
                    val updated = currentBoard.withoutPlayer(targetId)
                    Storage.updateBoardImmediate(updated)
                    Storage.removePlayer(targetId)
                    updated to wasActive
                }
            }.also {
                playerMutexes.remove(targetId)
            }
        }
        if (needsTurnAdvance) {
            invalidateNextPlayer("")
        }
        return Storage.getBoardOrNull(boardId) ?: updatedBoard
    }

    override suspend fun restartBoard() {
        val boardId = boardIdState.value
        boardMutex(boardId).withLock {
            val currentBoard = Storage.getBoard(boardId)
            val resetBoard = currentBoard.resetForRestart(
                random = kotlin.random.Random(clock.nowEpochMilliseconds()),
            )
            Storage.clearLedger(boardId)
            Storage.updateBoard(resetBoard)
            resetBoard.playerIds.forEach { pid ->
                val existing = Storage.getPlayerOrNull(pid) ?: return@forEach
                val resetPlayer = existing.resetForRestart(resetBoard)
                publishPlayerChange(resetPlayer)
            }
        }
        invalidateNextPlayer("")
    }

    private suspend fun Board.players(): List<Player> {
        return playerIds.mapNotNull { playerId -> Storage.getPlayerOrNull(playerId) }
    }
}

private val BOARD_DELETION_INACTIVITY = 7.days

internal fun Board.cloneWorld(
    newId: String,
    newName: String,
    createdAt: kotlinx.datetime.LocalDateTime,
    random: kotlin.random.Random = kotlin.random.Random.Default,
): Board {
    check(generation.enabled && generationProgress.isReady) {
        "Only completed generated worlds can be cloned"
    }
    val clonedCards = cards.mapValues { (type, deck) ->
        val cardIds = generatedCards[type]?.keys?.takeIf { it.isNotEmpty() }?.toList()
            ?: (deck + discard[type].orEmpty() + listOfNotNull(takenCard?.takeIf { it.type == type }?.id)).distinct()
        cardIds.shuffled(random)
    }
    return Board(
        id = newId,
        name = newName.trim().ifBlank { name },
        loanLimit = loanLimit,
        businessLimit = businessLimit,
        createDateTime = createdAt,
        cards = clonedCards,
        outerCircleConditions = outerCircleConditions,
        victoryConditions = victoryConditions,
        transportMovementBonusEnabled = transportMovementBonusEnabled,
        inflation = inflation,
        difficulty = difficulty,
        paceEstimate = paceEstimate,
        dreams = dreams,
        generation = generation,
        generatedCards = generatedCards,
        generatedProfessions = generatedProfessions,
        generatedPlaces = generatedPlaces,
        trackDefinitions = trackDefinitions,
        tracks = tracks,
        transitions = transitions,
        objectives = objectives,
        generatedTexts = generatedTexts,
        generationProgress = BoardGenerationProgress(
            stage = BoardGenerationStage.READY,
            completed = 1,
            total = 1,
            playable = true,
        ),
        generatedBalance = generatedBalance,
        contentPackVersions = contentPackVersions,
    )
}

internal fun Board.withoutPlayer(targetId: String): Board {
    val wasActive = activePlayerId == targetId
    return copy(
        revision = revision + 1,
        playerIds = playerIds - targetId,
        processedPlayerIds = processedPlayerIds - targetId,
        economyLapPlayerIds = economyLapPlayerIds - targetId,
        tradeOffers = tradeOffers.filterNot { it.sellerId == targetId || it.buyerId == targetId },
        bidList = bidList.filterNot { it.playerId == targetId },
        pendingInteractions = pendingInteractions.filterNot { it.playerId == targetId },
        auction = if (wasActive) null else auction,
        partnershipOffer = partnershipOffer?.takeUnless { it.ownerId == targetId || it.partnerId == targetId },
        activePlayerId = if (wasActive) "" else activePlayerId,
        canRoll = if (wasActive) true else canRoll,
        canTakeCard = if (wasActive) emptyList() else canTakeCard,
        takenCard = if (wasActive) null else takenCard,
        diceRolling = if (wasActive) false else diceRolling,
    )
}

internal fun Board.resetForRestart(
    random: kotlin.random.Random = kotlin.random.Random.Default,
): Board {
    val resetCards = cards.mapValues { (type, deck) ->
        val cardIds = generatedCards[type]?.keys?.takeIf { it.isNotEmpty() }?.toList()
            ?: (deck + discard[type].orEmpty() + listOfNotNull(takenCard?.takeIf { it.type == type }?.id)).distinct()
        cardIds.shuffled(random)
    }
    return copy(
        revision = revision + 1,
        cards = resetCards,
        discard = emptyMap(),
        dice = 1,
        diceRolling = false,
        canRoll = true,
        canTakeCard = emptyList(),
        takenCard = null,
        activeCardDefinitionId = null,
        pendingInteractions = emptyList(),
        sharesCount = null,
        auction = null,
        bidList = emptyList(),
        processedPlayerIds = emptySet(),
        tradeOffers = emptyList(),
        partnershipOffer = null,
        purchasedDreamIds = emptySet(),
        winnerId = null,
        moveCount = 0,
        economy = EconomyIndex(),
        economyLapPlayerIds = emptySet(),
        activePlayerId = "",
    )
}

internal fun Player.resetForRestart(board: Board): Player {
    val base = Player(
        id = id,
        boardId = board.id,
        attrs = attrs,
        card = card,
        config = (board.generatedBalance?.playerConfig() ?: Config()).withEconomyIndex(EconomyIndex()),
        businesses = listOf(
            Business(
                type = BusinessType.WORK,
                name = card.profession,
                price = 0,
                profit = card.salary,
            )
        ),
        isInactive = isInactive,
        selectedDreamId = selectedDreamId?.takeIf { id -> board.dreams.any { it.id == id } },
        botProfile = botProfile,
    )
    val initialCash = base.cashFlow().coerceAtLeast(card.salary)
    return base.copy(cash = initialCash)
}

internal suspend fun boardIdList(nowMillis: Long): List<BoardId> = Storage.boards().map { board ->
    val players = Storage.players(board.id)
    val active = players.count { !it.isInactive }
    val deletableAfter = board.allInactiveSinceEpochMs
        ?.takeIf { active == 0 }
        ?.plus(BOARD_DELETION_INACTIVITY.inWholeMilliseconds)
    BoardId(
        id = board.id,
        name = board.name,
        createDateTime = board.createDateTime,
        activePlayerCount = active,
        inactivePlayerCount = players.size - active,
        deletableAfterEpochMs = deletableAfter,
        canDelete = deletableAfter != null && nowMillis >= deletableAfter,
        canClone = board.generation.enabled && board.generationProgress.isReady,
        difficulty = board.difficulty,
        paceEstimate = board.paceEstimate,
    )
}

internal suspend fun publishPlayerChange(player: Player) {
    Storage.updatePlayer(player)
    getGlobalEventBus(player.boardId).emit(GlobalEvent.PlayerChanged(player))
}

internal suspend fun publishGlobalEvents(result: RuleResult, boardId: String) {
    val boardBus = getGlobalEventBus(boardId)
    result.events.forEach { domainEvent ->
        when (domainEvent) {
            is DomainEvent.PlayerChanged -> {
                boardBus.emit(GlobalEvent.PlayerChanged(domainEvent.player))
                checkVictory(boardId, domainEvent.player)
            }

            is DomainEvent.EconomyPeriodAdvanced ->
                boardBus.emit(GlobalEvent.EconomyPeriodAdvanced(domainEvent.index))

            is DomainEvent.CardOptionsOpened,
            is DomainEvent.DiceRolled,
            is DomainEvent.PaymentApplied,
            is DomainEvent.PlayerMoved,
            is DomainEvent.TurnAdvanced -> Unit
        }
    }
    result.notices.forEach { notice ->
        when (notice) {
            is PresentationNotice.PlayerHadBaby ->
                boardBus.emit(GlobalEvent.PlayerHadBaby(notice.playerId, notice.babies))

            is PresentationNotice.PlayerDivorced ->
                boardBus.emit(GlobalEvent.PlayerDivorced(notice.playerId))

            is PresentationNotice.PlayerMarried ->
                boardBus.emit(GlobalEvent.PlayerMarried(notice.playerId))

            is PresentationNotice.BankruptBusiness,
            is PresentationNotice.Resignation,
            PresentationNotice.DreamOffered,
            is PresentationNotice.TaxInspectionPaid,
            is PresentationNotice.CashSubtracted,
            is PresentationNotice.DepositWithdrawn,
            is PresentationNotice.LoanAdded,
            is PresentationNotice.PlayerBankrupt -> Unit
        }
    }
}

internal suspend fun checkVictory(boardId: String, player: Player) {
    val board = Storage.getBoardOrNull(boardId) ?: return
    if (!board.hasCompletedObjective(player)) return
    if (board.winnerId != null) return
    var becameWinner = false
    boardMutex(boardId).withLock {
        val current = Storage.getBoardOrNull(boardId) ?: return
        if (current.winnerId == null) {
            becameWinner = true
            Storage.updateBoard(current.copy(winnerId = player.id))
        }
    }
    if (becameWinner) {
        getGlobalEventBus(boardId).emit(GlobalEvent.PlayerWon(player.id, player.card.name))
    }
}

internal suspend fun recoverStuckRolls(graceMillis: Long, nowMillis: Long) {
    val boards = Storage.boards()
    stuckRollCandidates.keys.retainAll(boards.mapTo(mutableSetOf()) { it.id })
    boards.forEach { board ->
        val current = Storage.getBoardOrNull(board.id) ?: return@forEach
        if (current.stuckTurnRecovery() != StuckTurnRecovery.COMPLETE_ROLL) {
            stuckRollCandidates.remove(current.id)
            return@forEach
        }
        val candidate = stuckRollCandidates[current.id]
        if (candidate == null || candidate.revision != current.revision) {
            stuckRollCandidates[current.id] = StuckRollCandidate(current.revision, nowMillis)
            return@forEach
        }
        if (nowMillis - candidate.since < graceMillis) return@forEach
        stuckRollCandidates.remove(current.id)
        LOGGER.warn("Watchdog completing stuck roll on board ${current.id} at revision ${current.revision}")
        val execution = sharedGameApplicationService.execute(
            GameCommandEnvelope(
                commandId = Uuid.random().toString(),
                boardId = current.id,
                playerId = current.activePlayerId,
                expectedRevision = current.revision,
                command = GameCommand.CompleteRoll,
            ),
        ) ?: return@forEach
        if (execution is GameExecution.Applied) publishGlobalEvents(execution.result, current.id)
    }
}

private data class StuckRollCandidate(val revision: Long, val since: Long)

private val stuckRollCandidates = ConcurrentHashMap<String, StuckRollCandidate>()

suspend fun nextPlayer(board: Board) {
    val (updatedBoard, nextPlayerId, nextPlayerInRest) = boardMutex(board.id).withLock {
        val currentBoard = Storage.getBoardOrNull(board.id) ?: return
        val activePlayers = currentBoard.activePlayers(Storage.players(currentBoard.id))
        if (activePlayers.isEmpty()) return
        val chosenNextId = currentBoard.nextActivePlayer(activePlayers)?.id ?: return
        Storage.getPlayerOrNull(currentBoard.activePlayerId)?.let { outgoing ->
            if (outgoing.investmentPosition != null) {
                publishPlayerChange(outgoing.copy(investmentPosition = null))
            }
        }
        val next = currentBoard.discardPileB().copy(
            activePlayerId = chosenNextId,
            moveCount = currentBoard.moveCount + 1,
            canRoll = true,
            diceRolling = false,
            takenCard = null,
            activeCardDefinitionId = null,
            pendingInteractions = emptyList(),
            sharesCount = null,
            canTakeCard = emptyList(),
            auction = null,
            bidList = emptyList()
        )
        Storage.updateBoard(next)
        val inRest = activePlayers.find { it.id == chosenNextId }?.inRest ?: 0
        Triple(next, chosenNextId, inRest)
    }
    if (nextPlayerInRest > 0) {
        val player = Storage.getPlayerOrNull(nextPlayerId) ?: return
        publishPlayerChange(player.copy(inRest = (player.inRest - 1).coerceAtLeast(0)))
        nextPlayer(updatedBoard)
    }
}

internal fun Board.takeFromDeck(cardId: Int, cardType: BoardCardType): Board {
    val newCards = cards.toMutableMap()
    newCards[cardType] = newCards[cardType].orEmpty() - cardId
    return copy(
        cards = newCards,
        takenCard = CardLink(cardType, cardId),
        sharesCount = null,
        canTakeCard = emptyList(),
        processedPlayerIds = emptySet(),
    )
}

internal fun Board.availableCardIds(cardType: BoardCardType, layer: BoardLayer): List<Int> {
    return availableCardIds(cardType, layer.trackId)
}

internal fun Board.prepareCardDeck(cardType: BoardCardType, layer: BoardLayer): Board {
    return prepareCardDeck(cardType, layer.trackId)
}

internal fun Board.availableCardIds(cardType: BoardCardType, trackId: TrackId): List<Int> {
    return cards[cardType].orEmpty().filter { cardId -> cardIsAvailable(cardType, cardId, trackId) }
}

internal fun Board.prepareCardDeck(cardType: BoardCardType, trackId: TrackId): Board {
    if (availableCardIds(cardType, trackId).isNotEmpty()) return this
    val recyclable = discard[cardType].orEmpty().filter { cardId ->
        cardIsAvailable(cardType, cardId, trackId)
    }
    if (recyclable.isEmpty()) return this
    val recyclableIds = recyclable.toSet()
    return copy(
        cards = cards + (cardType to (cards[cardType].orEmpty() + recyclable)),
        discard = discard + (cardType to discard[cardType].orEmpty().filterNot(recyclableIds::contains)),
    )
}

private fun Board.cardIsAvailable(cardType: BoardCardType, cardId: Int, trackId: TrackId): Boolean {
    if (cardType !in activeDeckTypes()) return false
    val generatedDeck = generatedCards[cardType]
    val corruptionContent = when (generatedDeck?.get(cardId)) {
        is BoardCard.Chance.CorruptBusiness,
        is BoardCard.Chance.CorruptLand,
        is BoardCard.EventStore.Reelection,
        is BoardCard.EventStore.CorruptBusiness,
        is BoardCard.EventStore.CorruptLand -> true

        null -> generatedDeck == null && cardId in LEGACY_OUTER_ONLY_CARD_IDS[cardType].orEmpty()
        else -> false
    }
    if (!hasFeature(StandardFeatures.Corruption) && corruptionContent) return false
    if (trackId != CoreTrackIds.Inner || cardType !in LEGACY_OUTER_ONLY_CARD_IDS) return true
    return when (generatedDeck?.get(cardId)) {
        is BoardCard.Chance.CorruptBusiness,
        is BoardCard.Chance.CorruptLand,
        is BoardCard.EventStore.Reelection,
        is BoardCard.EventStore.CorruptBusiness,
        is BoardCard.EventStore.CorruptLand -> false

        null -> generatedDeck != null || cardId !in LEGACY_OUTER_ONLY_CARD_IDS.getValue(cardType)
        else -> true
    }
}

internal fun Board.discardPileB(): Board {
    val card = takenCard ?: return this
    val newDiscard = discard.toMutableMap()
    newDiscard[card.type] = newDiscard[card.type].orEmpty() + card.id
    val newCards = cards.toMutableMap()
    newCards[card.type] = newCards[card.type].orEmpty() - card.id
    return copy(
        discard = newDiscard,
        cards = newCards,
        takenCard = null,
        sharesCount = null,
    ).invalidateDecks()
}

private fun Board.invalidateDecks(): Board {
    val newDiscard = discard.toMutableMap()
    val newCards = cards.mapValues { (type, list) ->
        list.ifEmpty {
            val recycled = newDiscard[type].orEmpty()
            newDiscard[type] = emptyList()
            recycled
        }
    }
    return copy(cards = newCards, discard = newDiscard)
}

internal fun Player.withRecentChanges(previous: Player): Player {
    return copy(
        lastTotals = appendRecentChange(lastTotals, previous.total(), total()),
        lastCashFlows = appendRecentChange(lastCashFlows, previous.cashFlow(), cashFlow()),
        lastLoans = appendRecentChange(lastLoans, previous.loan, loan),
    )
}

private const val MAX_WORLD_FIELD_LENGTH = 60
private const val MAX_WORLD_PROMPT_LENGTH = 240

private fun String.sanitizedWorldField(): String =
    filterNot(Char::isISOControl).trim().take(MAX_WORLD_FIELD_LENGTH).trim()

private fun String.sanitizedWorldPrompt(): String =
    map { if (it.isISOControl()) ' ' else it }.joinToString("")
        .replace(Regex("\\s+"), " ")
        .trim()
        .take(MAX_WORLD_PROMPT_LENGTH)
        .trim()

internal fun Board.differsOnlyByGenerationProgress(previous: Board): Boolean =
    previous.copy(generationProgress = generationProgress) == this &&
            previous.generationProgress.isReady == generationProgress.isReady &&
            previous.generationProgress.isPlayable == generationProgress.isPlayable &&
            previous.generationProgress.isFailed == generationProgress.isFailed

private fun Board.generatedShareEventOrNull(): BoardCard.EventStore.Shares? {
    val link = takenCard?.takeIf { it.type == BoardCardType.EventStore } ?: return null
    return generatedCards[link.type]?.get(link.id) as? BoardCard.EventStore.Shares
}

private fun Board.containsCard(cardId: Int, cardType: BoardCardType): Boolean {
    val knownCardIds = cards[cardType].orEmpty() +
            discard[cardType].orEmpty() +
            listOfNotNull(takenCard?.takeIf { it.type == cardType }?.id)
    return cardId in knownCardIds
}

private fun Board.matches(profession: ProfessionCard, card: PlayerCard): Boolean {
    val names = generatedTexts.values.mapNotNull { texts -> texts.professions[profession.id] }
    return card.profession in names &&
            profession.gender == card.gender &&
            profession.salary == card.salary &&
            profession.rent == card.rent &&
            profession.food == card.food &&
            profession.cloth == card.cloth &&
            profession.transport == card.transport &&
            profession.phone == card.phone
}
