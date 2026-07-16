package uz.tarmoqda.core.database

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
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
 * Shared synchronization manager that processes queued pending mutations when online.
 * Uses Room database to persist mutations across app launches.
 */
class OfflineSyncManager(
    private val database: TarmoqdaDatabase
) {
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())
    private val syncChannel = Channel<Unit>(Channel.CONFLATED)
    private val delegates = mutableMapOf<String, OfflineSyncDelegate>()
    private val mutex = Mutex()

    init {
        scope.launch {
            // Process queue on manager startup
            processQueue()
            // Listen for sync triggers
            for (trigger in syncChannel) {
                processQueue()
            }
        }
    }

    /**
     * Registers a delegate handler for a specific mutation type.
     */
    fun registerDelegate(delegate: OfflineSyncDelegate) {
        delegates[delegate.type] = delegate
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
        val dao = database.pendingMutationDao()
        // Get all pending mutations across all accounts (or active user session)
        // Order by creation time to preserve user action sequence
        val pending = dao.getPending("") // empty accountId or query all by getting all and filtering
        
        // Since getPending(accountId) gets per account, we can query all by adding a query or using accountId.
        // Let's implement a query in Dao to get ALL pending mutations for queue processing.
        val mutations = dao.getPendingAll()
        
        for (mutation in mutations) {
            val delegate = delegates[mutation.type]
            if (delegate == null) {
                // If no delegate is registered, we skip/remove it to prevent blocking the queue
                dao.delete(mutation.id)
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
                        // Terminal failure (bad request, unauthorized, etc.) - remove to prevent queue blocking
                        dao.delete(mutation.id)
                    }
                }
            }
        }
    }

    private fun DataError.Network.isTransient(): Boolean =
        this == DataError.Network.OFFLINE || this == DataError.Network.TIMEOUT || this == DataError.Network.SERVER
}

// Extension to PendingMutationDao to query all items
// Let's add @Query("SELECT * FROM pending_mutations ORDER BY createdAtEpochMillis ASC") in PendingMutationDao.
