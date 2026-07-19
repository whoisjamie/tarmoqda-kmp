package uz.tarmoqda.feature.notifications.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import uz.tarmoqda.core.common.*
import uz.tarmoqda.core.model.PageData
import uz.tarmoqda.feature.notifications.domain.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class NotificationCenterViewModelTest {
    @Test fun `pagination deduplicates and mutation failure rolls back`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try {
            val repository = FakeNotifications(); val viewModel = NotificationCenterViewModel("u1", repository); advanceUntilIdle()
            viewModel.loadMore(); advanceUntilIdle(); assertEquals(listOf("a", "b", "c"), viewModel.state.value.items.map { it.id })
            repository.failMutations = true; viewModel.markRead(listOf("a")); advanceUntilIdle(); assertFalse(viewModel.state.value.items.first().read); assertNotNull(viewModel.state.value.mutationError)
            viewModel.delete("a"); advanceUntilIdle(); assertEquals(listOf("a", "b", "c"), viewModel.state.value.items.map { it.id })
        } finally { Dispatchers.resetMain() }
    }
    @Test fun `clearRead bulk-deletes only read items and rolls back on failure`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try {
            val repository = FakeNotifications(readIds = setOf("a")); val viewModel = NotificationCenterViewModel("u1", repository); advanceUntilIdle()
            viewModel.clearRead(); advanceUntilIdle()
            assertEquals(listOf("a"), repository.bulkDeleted) // unread "b" must not be deleted
            assertEquals(listOf("b"), viewModel.state.value.items.map { it.id })
            viewModel.markRead(listOf("b")); advanceUntilIdle()
            repository.failMutations = true
            viewModel.clearRead(); advanceUntilIdle()
            assertEquals(listOf("b"), viewModel.state.value.items.map { it.id }) // rolled back
            assertNotNull(viewModel.state.value.mutationError)
        } finally { Dispatchers.resetMain() }
    }
}
private class FakeNotifications(private val readIds: Set<String> = emptySet()) : NotificationsRepository {
    var failMutations = false
    val bulkDeleted = mutableListOf<String>()
    override suspend fun list(accountId: String, unreadOnly: Boolean, page: Int, limit: Int): Result<NotificationPage, DataError.Network> { val ids = if (page == 1) listOf("a", "b") else listOf("b", "c"); return Result.Success(NotificationPage(PageData(ids.map(::notice), page, 2, 3, 2, page == 1))) }
    override suspend fun markRead(accountId: String, ids: List<String>) = if (failMutations) Result.Failure(DataError.Network.OFFLINE) else Result.Success(Unit)
    override suspend fun delete(accountId: String, id: String) = if (failMutations) Result.Failure(DataError.Network.OFFLINE) else Result.Success(Unit)
    override suspend fun deleteMany(accountId: String, ids: List<String>): Result<Unit, DataError.Network> { if (failMutations) return Result.Failure(DataError.Network.OFFLINE); bulkDeleted += ids; return Result.Success(Unit) }
    private fun notice(id: String) = AppNotification(id, null, null, null, id in readIds, null, null, null, null, null)
}
