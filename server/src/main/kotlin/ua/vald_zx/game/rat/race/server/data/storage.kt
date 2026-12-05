package ua.vald_zx.game.rat.race.server.data

import com.mongodb.kotlin.client.coroutine.MongoDatabase
import io.ktor.util.logging.KtorSimpleLogger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ua.vald_zx.game.rat.race.card.shared.Board
import ua.vald_zx.game.rat.race.card.shared.EconomyIndex
import ua.vald_zx.game.rat.race.card.shared.LedgerEntry
import ua.vald_zx.game.rat.race.card.shared.LedgerReason
import ua.vald_zx.game.rat.race.card.shared.Player
import ua.vald_zx.game.rat.race.card.shared.isBot
import ua.vald_zx.game.rat.race.card.shared.MAX_LEDGER_ENTRIES
import ua.vald_zx.game.rat.race.card.shared.ledgerEntry
import ua.vald_zx.game.rat.race.card.shared.sameFinancialStateAs
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Clock

import kotlin.time.Duration.Companion.seconds
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
object Storage {
    private val log = KtorSimpleLogger("Storage")
    private val db: MongoDatabase by lazy { connectToDatabase() }
    private val persistenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val boardsFlow = MutableSharedFlow<List<Board>>(
        replay = 1,
        extraBufferCapacity = 1,
        onBufferOverflow = BufferOverflow.DROP_OLDEST,
    )
    private val players: MutableMap<String, MutableStateFlow<Player>> = ConcurrentHashMap()
    private val boards: MutableMap<String, MutableStateFlow<Board>> = ConcurrentHashMap()

    private val playersLock = Mutex()
    private val boardsLock = Mutex()
    private val ledgerLock = Mutex()
    private val ledgers: MutableMap<String, MutableList<LedgerEntry>> = mutableMapOf()

    private val playerWriteQueue = WriteBehindQueue<Player>(persistenceScope) { db.updatePlayer(it) }
    private val boardWriteQueue = WriteBehindQueue<Board>(persistenceScope) { db.updateBoard(it) }

    private suspend fun getPlayerStateOrNull(id: String): MutableStateFlow<Player>? {
        players[id]?.let { return it }
        return playersLock.withLock {
            players[id]?.let { return it }
            val player = db.getPlayer(id) ?: return null
            MutableStateFlow(player).also { players[id] = it }
        }
    }

    private suspend fun getBoardStateOrNull(id: String): MutableStateFlow<Board>? {
        boards[id]?.let { return it }
        return boardsLock.withLock {
            boards[id]?.let { return it }
            val board = db.getBoard(id) ?: return null
            MutableStateFlow(board).also { boards[id] = it }
        }
    }

    suspend fun getPlayerOrNull(id: String): Player? = getPlayerStateOrNull(id)?.value

    suspend fun getBoardOrNull(id: String): Board? = getBoardStateOrNull(id)?.value

    suspend fun getPlayer(id: String): Player =
        getPlayerOrNull(id) ?: error("Player not found: $id")

    suspend fun getBoard(id: String): Board =
        getBoardOrNull(id) ?: error("Board not found: $id")

    suspend fun updatePlayer(player: Player) {
        cachePlayer(player)
        playerWriteQueue.enqueue(player.id, player)
        recalculateBoardActivity(player.boardId)
    }

    suspend fun appendLedger(player: Player, reason: LedgerReason, economy: EconomyIndex) {
        val entry = ledgerLock.withLock {
            val log = ledgers.getOrPut(player.boardId) { mutableListOf() }
            if (log.size >= MAX_LEDGER_ENTRIES) return@withLock null
            val entry = player.ledgerEntry(
                sequence = log.size.toLong(),
                atEpochMs = Clock.System.now().toEpochMilliseconds(),
                reason = reason,
                economy = economy,
            )
            if (log.lastOrNull()?.sameFinancialStateAs(entry) == true) return@withLock null
            log += entry
            entry
        } ?: return
        persistenceScope.launch {
            runCatching { db.appendLedger(player.boardId, listOf(entry)) }
                .onFailure { log.warn("Ledger append failed: ${it.message}") }
        }
    }

    suspend fun ledger(boardId: String): List<LedgerEntry> {
        ledgerLock.withLock { ledgers[boardId] }?.takeIf { it.isNotEmpty() }?.let { return it.toList() }
        val stored = runCatching { db.ledger(boardId) }.getOrDefault(emptyList())
        if (stored.isNotEmpty()) {
            ledgerLock.withLock { ledgers[boardId] = stored.toMutableList() }
        }
        return stored
    }

    suspend fun clearLedger(boardId: String) {
        ledgerLock.withLock { ledgers.remove(boardId) }
        persistenceScope.launch {
            runCatching { db.removeLedger(boardId) }
                .onFailure { log.warn("Ledger clear failed: ${it.message}") }
        }
    }

    private fun cachePlayer(player: Player) {
        val state = players[player.id]
        if (state != null) state.value = player
        else players[player.id] = MutableStateFlow(player)
    }

    private fun cacheBoard(board: Board) {
        val state = boards[board.id]
        if (state != null) state.value = board
        else boards[board.id] = MutableStateFlow(board)
    }

    private suspend fun recalculateBoardActivity(boardId: String) {
        val state = boards[boardId] ?: return
        val board = state.value
        val humans = board.playerIds.mapNotNull { getPlayerOrNull(it) }.filterNot { it.isBot }
        val allInactive = humans.isEmpty() || humans.all { it.isInactive }
        val now = Clock.System.now().toEpochMilliseconds()
        val latest = state.value
        val updated = when {
            allInactive && latest.allInactiveSinceEpochMs == null ->
                latest.copy(allInactiveSinceEpochMs = now)

            !allInactive && latest.allInactiveSinceEpochMs != null ->
                latest.copy(allInactiveSinceEpochMs = null)

            else -> null
        }
        if (updated != null) updateBoard(updated) else updateBoardList()
    }

    suspend fun players(boardId: String): List<Player> {
        val board = getBoardOrNull(boardId) ?: return emptyList()
        return board.playerIds.mapNotNull { playerId -> getPlayerOrNull(playerId) }
    }

    suspend fun removeBoard(boardId: String) {
        getBoardOrNull(boardId)?.playerIds?.forEach { playerId -> removePlayer(playerId) }
        boardWriteQueue.cancel(boardId)
        boards.remove(boardId)
        runCatching { db.removeBoard(boardId) }
            .onFailure { log.error("Failed to remove board $boardId", it) }
        updateBoardList()
    }

    suspend fun removePlayer(playerId: String) {
        playerWriteQueue.cancel(playerId)
        players.remove(playerId)
        runCatching { db.removePlayer(playerId) }
            .onFailure { log.error("Failed to remove player $playerId", it) }
    }

    private fun updateBoardList() {
        boardsFlow.tryEmit(boards.values.map { it.value })
    }

    suspend fun updateBoard(board: Board) {
        cacheBoard(board)
        boardWriteQueue.enqueue(board.id, board)
        updateBoardList()
    }

    suspend fun updateBoardImmediate(board: Board) {
        cacheBoard(board)
        boardWriteQueue.cancel(board.id)
        runCatching { db.updateBoard(board) }
            .onFailure {
                log.error("Failed immediate board persist for ${board.id}, queueing retry", it)
                boardWriteQueue.enqueue(board.id, board)
            }
        updateBoardList()
    }

    suspend fun boards(): List<Board> {
        if (boards.isEmpty()) {
            boardsLock.withLock {
                if (boards.isEmpty()) {
                    db.boards().forEach { board ->
                        boards[board.id] = MutableStateFlow(board)
                    }
                    updateBoardList()
                }
            }
        }
        return boards.values.map { it.value }
    }

    fun observeBoards(): Flow<List<Board>> = boardsFlow

    suspend fun observeBoard(id: String): Flow<Board> =
        getBoardStateOrNull(id) ?: error("Board not found: $id")

    suspend fun newBoard(board: Board) {
        val initialized =
            if (board.allInactiveSinceEpochMs == null) {
                board.copy(allInactiveSinceEpochMs = Clock.System.now().toEpochMilliseconds())
            } else board
        cacheBoard(initialized)
        updateBoardList()
        boardWriteQueue.enqueue(initialized.id, initialized)
    }

    suspend fun newPlayer(player: Player) {
        cachePlayer(player)
        playerWriteQueue.enqueue(player.id, player)
    }

    suspend fun flushPendingWrites() {
        playerWriteQueue.flush()
        boardWriteQueue.flush()
    }

    suspend fun writeBacklog(): WriteBacklog =
        playerWriteQueue.backlog() + boardWriteQueue.backlog()

    private class WriteBehindQueue<T>(
        private val scope: CoroutineScope,
        private val write: suspend (T) -> Unit,
    ) {
        private val lock = Mutex()
        private val pending = mutableMapOf<String, T>()
        private val workers = mutableMapOf<String, Job>()
        private val undelivered = mutableMapOf<String, T>()

        suspend fun backlog(): WriteBacklog = lock.withLock {
            WriteBacklog(pending = pending.size, undelivered = undelivered.size)
        }

        suspend fun enqueue(key: String, value: T) {
            lock.withLock {
                pending[key] = value
                if (workers[key]?.isActive != true) {
                    workers[key] = scope.launch { drain(key) }
                }
            }
        }

        suspend fun cancel(key: String) {
            val worker = lock.withLock {
                pending.remove(key)
                undelivered.remove(key)
                workers.remove(key)
            }
            worker?.cancelAndJoin()
        }

        private suspend fun drain(key: String) {
            while (true) {
                val value = lock.withLock {
                    val next = pending.remove(key)
                    if (next == null) {
                        workers.remove(key)
                        return
                    }
                    next
                }
                persist(key, value)
            }
        }

        private suspend fun persist(key: String, value: T) {
            var attempt = 0
            while (true) {
                val result = runCatching { write(value) }
                if (result.isSuccess) {
                    lock.withLock { undelivered.remove(key) }
                    return
                }
                attempt += 1
                if (attempt >= RETRY_LIMIT) {
                    val backlog = lock.withLock {
                        undelivered[key] = value
                        undelivered.size
                    }
                    LOG.error(
                        "Giving up persisting $key after $attempt attempts, held for retry ($backlog undelivered)",
                        result.exceptionOrNull(),
                    )
                    return
                }
                LOG.warn("Persist attempt $attempt failed for $key, retrying", result.exceptionOrNull())
                delay(RETRY_DELAY)
            }
        }

        suspend fun flush() {
            val activeWorkers = lock.withLock { workers.values.toList() }
            activeWorkers.joinAll()
            val leftovers = lock.withLock {
                val snapshot = undelivered.toMap() + pending.toMap()
                pending.clear()
                snapshot
            }
            leftovers.forEach { (key, value) -> persist(key, value) }
        }

        private companion object {
            val LOG = KtorSimpleLogger("Storage.WriteBehind")
            const val RETRY_LIMIT = 5
            val RETRY_DELAY = 2.seconds
        }
    }
}

data class WriteBacklog(val pending: Int, val undelivered: Int) {
    operator fun plus(other: WriteBacklog): WriteBacklog =
        WriteBacklog(pending + other.pending, undelivered + other.undelivered)
}
