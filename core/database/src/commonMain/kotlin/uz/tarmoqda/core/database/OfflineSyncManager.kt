package uz.tarmoqda.core.database

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.common.DataError

/**
 * Delegate interface for executing offline mutations.
 * Feature modules implement this to inject logic into the shared sync queue
 * without coupling the database module to specific features.
 */
interface OfflineSyncDelegate {
    val type: String
    suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network>
}

/**
 * Compatibility manager for mutation rows persisted by earlier builds.
 *
 * Current feature repositories do not enqueue new remote mutations because the verified backend
 * contracts do not provide idempotency keys or an explicit accepted-pending response. Existing
 * rows are still drained safely across app launches instead of being abandoned or deleted.
 */
class OfflineSyncManager(
    private val dao: PendingMutationDao,
    scope: CoroutineScope = CoroutineScope(Dispatchers.Default + SupervisorJob())
) {
    private val syncChannel = Channel<Unit>(Channel.CONFLATED)
    private val delegates = MutableStateFlow<Map<String, OfflineSyncDelegate>>(emptyMap())
    private val mutex = Mutex()

    /** Number of legacy persisted mutations still waiting for confirmed synchronization. */
    val pendingCount: Flow<Int> = dao.observePendingCount()

    init {
        scope.launch {
            for (trigger in syncChannel) {
                processQueue()
            }
        }
        // A conflated startup signal and delegate-registration signals collapse into one pass,
        // avoiding duplicate attempts while dependency injection is still constructing features.
        triggerSync()
    }

    /**
     * Registers a delegate handler for a specific mutation type and retries any persisted work
     * that may have been loaded before feature wiring completed.
     */
    fun registerDelegate(delegate: OfflineSyncDelegate) {
        delegates.update { current -> current + (delegate.type to delegate) }
        triggerSync()
    }

    /**
     * Triggers a sync iteration to process any pending items in the queue.
     */
    fun triggerSync() {
        syncChannel.trySend(Unit)
    }

    /**
     * Sequentially executes all pending mutations in the database.
     * Stops and schedules a retry if a transient network error (e.g. OFFLINE, TIMEOUT) is encountered.
     */
    private suspend fun processQueue() = mutex.withLock {
        val mutations = dao.getPendingAll()
        
        for (mutation in mutations) {
            val delegate = delegates.value[mutation.type]
            if (delegate == null) {
                // Feature repositories are registered lazily. Retain unknown work so startup
                // ordering or a temporarily unavailable feature cannot destroy user intent.
                continue
            }

            when (val result = delegate.execute(mutation.accountId, mutation.targetId)) {
                is Result.Success -> {
                    dao.delete(mutation.id)
                }
                is Result.Failure -> {
                    if (result.error.isTransient()) {
                        // Halt queue processing and keep the item to retry later
                        break
                    } else {
                        // A failed mutation is still user data. Keep it visible in pendingCount
                        // and continue with independent work instead of silently discarding it.
                        continue
                    }
                }
            }
        }
    }

    private fun DataError.Network.isTransient(): Boolean =
        this == DataError.Network.OFFLINE || this == DataError.Network.TIMEOUT || this == DataError.Network.SERVER
}
