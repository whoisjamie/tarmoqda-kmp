package uz.tarmoqda.core.database

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.common.DataError
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class OfflineSyncManagerTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var testScope: CoroutineScope
    private lateinit var fakeDao: FakePendingMutationDao
    private lateinit var syncManager: OfflineSyncManager

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeDao = FakePendingMutationDao()
        testScope = CoroutineScope(SupervisorJob() + testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        testScope.cancel()
        Dispatchers.resetMain()
    }

    @Test
    fun testSuccessfulExecutionRemovesMutationFromQueue() = runTest {
        var executedTargetId: String? = null
        var executedAccountId: String? = null
        
        // Prepare mutations in DB before creating the sync manager
        fakeDao.insert(PendingMutationEntity(id = 1L, accountId = "u1", type = "TEST_TYPE", targetId = "target_123", createdAtEpochMillis = 100L))

        // Create manager
        syncManager = OfflineSyncManager(fakeDao, testScope)
        
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "TEST_TYPE"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                executedAccountId = accountId
                executedTargetId = targetId
                return Result.Success(Unit)
            }
        })

        // Advance dispatcher to let the startup sync loop run
        advanceUntilIdle()

        assertEquals("u1", executedAccountId)
        assertEquals("target_123", executedTargetId)
        assertTrue(fakeDao.mutations.isEmpty(), "Mutation should be removed from the database on success")
    }

    @Test
    fun testTransientNetworkErrorHaltsQueueAndKeepsMutation() = runTest {
        var callCount = 0
        
        // Prepare mutations in DB before creating the sync manager
        fakeDao.insert(PendingMutationEntity(id = 1L, accountId = "u1", type = "TEST_TYPE", targetId = "target_123", createdAtEpochMillis = 100L))
        fakeDao.insert(PendingMutationEntity(id = 2L, accountId = "u1", type = "TEST_TYPE", targetId = "target_456", createdAtEpochMillis = 200L))

        // Create manager
        syncManager = OfflineSyncManager(fakeDao, testScope)

        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "TEST_TYPE"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                callCount++
                return Result.Failure(DataError.Network.OFFLINE)
            }
        })

        // Advance dispatcher to let the startup sync loop run
        advanceUntilIdle()

        assertEquals(1, callCount, "Should halt processing after first failure")
        assertEquals(2, fakeDao.mutations.size, "Both mutations should remain in the database on transient failure")
    }

    @Test
    fun testTerminalFailureRetainsMutationForVisibleRecovery() = runTest {
        var callCount = 0
        
        // Prepare mutations in DB before creating the sync manager
        fakeDao.insert(PendingMutationEntity(id = 1L, accountId = "u1", type = "TEST_TYPE", targetId = "target_123", createdAtEpochMillis = 100L))

        // Create manager
        syncManager = OfflineSyncManager(fakeDao, testScope)

        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "TEST_TYPE"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                callCount++
                return Result.Failure(DataError.Network.NOT_FOUND)
            }
        })

        // Advance dispatcher to let the startup sync loop run
        advanceUntilIdle()

        assertEquals(1, callCount)
        assertEquals(listOf(1L), fakeDao.mutations.map { it.id }, "Terminal failure must not discard user intent")
    }

    @Test
    fun testRetainsMutationWhenNoDelegateIsRegistered() = runTest {
        // Prepare mutations in DB before creating the sync manager
        fakeDao.insert(PendingMutationEntity(id = 1L, accountId = "u1", type = "UNKNOWN_TYPE", targetId = "target_123", createdAtEpochMillis = 100L))

        // Create manager
        syncManager = OfflineSyncManager(fakeDao, testScope)

        // Advance dispatcher to let the startup sync loop run
        advanceUntilIdle()

        assertEquals(listOf(1L), fakeDao.mutations.map { it.id }, "Startup ordering must not delete unhandled work")
    }

    @Test
    fun testRegisteringDelegateProcessesWorkRetainedDuringStartup() = runTest {
        fakeDao.insert(PendingMutationEntity(id = 1L, accountId = "u1", type = "LATE_TYPE", targetId = "target_123", createdAtEpochMillis = 100L))
        syncManager = OfflineSyncManager(fakeDao, testScope)

        advanceUntilIdle()
        assertEquals(listOf(1L), fakeDao.mutations.map { it.id })

        var callCount = 0
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "LATE_TYPE"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                callCount++
                return Result.Success(Unit)
            }
        })

        advanceUntilIdle()
        assertEquals(1, callCount)
        assertTrue(fakeDao.mutations.isEmpty())
    }

    @Test
    fun testTerminalFailureDoesNotBlockIndependentMutation() = runTest {
        fakeDao.insert(PendingMutationEntity(id = 1L, accountId = "u1", type = "FAIL_TYPE", targetId = "first", createdAtEpochMillis = 100L))
        fakeDao.insert(PendingMutationEntity(id = 2L, accountId = "u1", type = "SUCCESS_TYPE", targetId = "second", createdAtEpochMillis = 200L))
        syncManager = OfflineSyncManager(fakeDao, testScope)
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "FAIL_TYPE"
            override suspend fun execute(accountId: String, targetId: String) =
                Result.Failure(DataError.Network.BAD_REQUEST)
        })
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "SUCCESS_TYPE"
            override suspend fun execute(accountId: String, targetId: String) =
                Result.Success(Unit)
        })

        advanceUntilIdle()

        assertEquals(listOf(1L), fakeDao.mutations.map { it.id })
    }

    @Test
    fun testTriggerSyncManuallyRunsQueue() = runTest {
        var callCount = 0
        
        // Start manager first with empty database
        syncManager = OfflineSyncManager(fakeDao, testScope)
        
        syncManager.registerDelegate(object : OfflineSyncDelegate {
            override val type = "TEST_TYPE"
            override suspend fun execute(accountId: String, targetId: String): Result<Unit, DataError.Network> {
                callCount++
                return Result.Success(Unit)
            }
        })
        
        advanceUntilIdle()
        assertEquals(0, callCount, "Should not execute any delegate since DB was empty")

        // Now insert mutation and trigger sync manually
        fakeDao.insert(PendingMutationEntity(id = 1L, accountId = "u1", type = "TEST_TYPE", targetId = "target_123", createdAtEpochMillis = 100L))
        syncManager.triggerSync()
        
        advanceUntilIdle()
        assertEquals(1, callCount, "Manual trigger should execute queue")
        assertTrue(fakeDao.mutations.isEmpty())
    }
}

class FakePendingMutationDao : PendingMutationDao {
    val mutations = mutableListOf<PendingMutationEntity>()
    private val pendingCount = MutableStateFlow(0)

    override suspend fun getPending(accountId: String): List<PendingMutationEntity> {
        return mutations.filter { it.accountId == accountId }.sortedBy { it.createdAtEpochMillis }
    }

    override suspend fun getPendingAll(): List<PendingMutationEntity> {
        return mutations.sortedBy { it.createdAtEpochMillis }
    }

    override fun observePendingCount(): Flow<Int> = pendingCount.asStateFlow()

    override suspend fun insert(entity: PendingMutationEntity) {
        mutations.add(entity)
        pendingCount.value = mutations.size
    }

    override suspend fun delete(id: Long) {
        mutations.removeAll { it.id == id }
        pendingCount.value = mutations.size
    }

    override suspend fun clear(accountId: String) {
        mutations.removeAll { it.accountId == accountId }
        pendingCount.value = mutations.size
    }

    override suspend fun clearAll() {
        mutations.clear()
        pendingCount.value = mutations.size
    }
}
