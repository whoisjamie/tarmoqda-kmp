package uz.tarmoqda.feature.notifications.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.database.CachedNotificationPageEntity
import uz.tarmoqda.core.database.CachedNotificationsDao
import uz.tarmoqda.core.database.OfflineSyncManager
import uz.tarmoqda.core.database.PendingMutationDao
import uz.tarmoqda.core.database.PendingMutationEntity
import uz.tarmoqda.feature.notifications.domain.NotificationsRepository
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

class OfflineNotificationsRepositoryTest {

    @Test
    fun `failed notification mutations are reported and never queued as success`() = runTest {
        val pendingDao = RecordingNotificationsPendingDao()
        val repository = OfflineNotificationsRepository(
            remote = FailingNotificationsRepository(),
            dao = InMemoryNotificationsDao(),
            syncManager = OfflineSyncManager(pendingDao, backgroundScope),
            now = { 1_000L },
        )

        assertEquals(
            DataError.Network.OFFLINE,
            assertIs<Result.Failure<DataError.Network>>(repository.markRead("u1", listOf("n1"))).error,
        )
        assertEquals(
            DataError.Network.OFFLINE,
            assertIs<Result.Failure<DataError.Network>>(repository.delete("u1", "n1")).error,
        )
        assertEquals(
            DataError.Network.OFFLINE,
            assertIs<Result.Failure<DataError.Network>>(repository.deleteMany("u1", listOf("n1", "n2"))).error,
        )
        assertEquals(0, pendingDao.insertCount)
    }
}

private class FailingNotificationsRepository : NotificationsRepository {
    override suspend fun list(accountId: String, unreadOnly: Boolean, page: Int, limit: Int) =
        Result.Failure(DataError.Network.OFFLINE)

    override suspend fun markRead(accountId: String, ids: List<String>) =
        Result.Failure(DataError.Network.OFFLINE)

    override suspend fun delete(accountId: String, id: String) =
        Result.Failure(DataError.Network.OFFLINE)

    override suspend fun deleteMany(accountId: String, ids: List<String>) =
        Result.Failure(DataError.Network.OFFLINE)
}

private class InMemoryNotificationsDao : CachedNotificationsDao {
    private val rows = mutableListOf<CachedNotificationPageEntity>()

    override suspend fun allPages(accountId: String) = rows.filter { it.accountId == accountId }

    override suspend fun page(accountId: String, unreadOnly: Boolean, page: Int) =
        rows.firstOrNull { it.accountId == accountId && it.unreadOnly == unreadOnly && it.page == page }

    override suspend fun upsert(entity: CachedNotificationPageEntity) {
        rows.removeAll {
            it.accountId == entity.accountId && it.unreadOnly == entity.unreadOnly && it.page == entity.page
        }
        rows += entity
    }

    override suspend fun clear(accountId: String) {
        rows.removeAll { it.accountId == accountId }
    }

    override suspend fun clearAll() {
        rows.clear()
    }
}

private class RecordingNotificationsPendingDao : PendingMutationDao {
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
