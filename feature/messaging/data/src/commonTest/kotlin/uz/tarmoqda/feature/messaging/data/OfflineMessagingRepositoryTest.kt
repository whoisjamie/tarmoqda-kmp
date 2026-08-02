package uz.tarmoqda.feature.messaging.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.database.CachedConversationsDao
import uz.tarmoqda.core.database.CachedConversationsEntity
import uz.tarmoqda.core.database.OfflineSyncManager
import uz.tarmoqda.core.database.PendingMutationDao
import uz.tarmoqda.core.database.PendingMutationEntity
import uz.tarmoqda.feature.messaging.domain.MessagingRepository
import uz.tarmoqda.feature.messaging.domain.MessagePage
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class OfflineMessagingRepositoryTest {

    @Test
    fun `failed conversation toggles are reported and never queued as success`() = runTest {
        val pendingDao = RecordingMessagingPendingDao()
        val repository = OfflineMessagingRepository(
            remote = FailingMessagingRepository(),
            dao = InMemoryConversationsDao(),
            syncManager = OfflineSyncManager(pendingDao, backgroundScope),
            now = { 1_000L },
        )

        assertEquals(
            DataError.Network.OFFLINE,
            assertIs<Result.Failure<DataError.Network>>(repository.toggleArchive("u1", "c1")).error,
        )
        assertEquals(
            DataError.Network.OFFLINE,
            assertIs<Result.Failure<DataError.Network>>(repository.toggleMute("u1", "c1")).error,
        )
        assertEquals(0, pendingDao.insertCount)
    }
}

private class FailingMessagingRepository : MessagingRepository {
    override suspend fun conversations(accountId: String) =
        Result.Failure(DataError.Network.OFFLINE)

    override suspend fun history(accountId: String, conversationId: String, before: Long?, limit: Int): Result<MessagePage, DataError.Network> =
        Result.Failure(DataError.Network.OFFLINE)

    override suspend fun send(accountId: String, conversationId: String, text: String) =
        Result.Failure(DataError.Network.OFFLINE)

    override suspend fun markRead(accountId: String, conversationId: String) =
        Result.Failure(DataError.Network.OFFLINE)

    override suspend fun toggleArchive(accountId: String, conversationId: String) =
        Result.Failure(DataError.Network.OFFLINE)

    override suspend fun toggleMute(accountId: String, conversationId: String) =
        Result.Failure(DataError.Network.OFFLINE)

    override suspend fun unreadCounts(accountId: String) =
        Result.Failure(DataError.Network.OFFLINE)
}

private class InMemoryConversationsDao : CachedConversationsDao {
    private val rows = mutableMapOf<String, CachedConversationsEntity>()

    override suspend fun get(accountId: String) = rows[accountId]

    override suspend fun upsert(entity: CachedConversationsEntity) {
        rows[entity.accountId] = entity
    }

    override suspend fun clear(accountId: String) {
        rows.remove(accountId)
    }

    override suspend fun clearAll() {
        rows.clear()
    }
}

private class RecordingMessagingPendingDao : PendingMutationDao {
    private val pendingCount = MutableStateFlow(0)
    var insertCount = 0

    override suspend fun getPending(accountId: String) = emptyList<PendingMutationEntity>()
    override suspend fun getPendingAll() = emptyList<PendingMutationEntity>()
    override fun observePendingCount(): Flow<Int> = pendingCount
    override suspend fun insert(entity: PendingMutationEntity) {
        insertCount++
    }
    override suspend fun delete(id: Long) = Unit
    override suspend fun clear(accountId: String) = Unit
    override suspend fun clearAll() = Unit
}
