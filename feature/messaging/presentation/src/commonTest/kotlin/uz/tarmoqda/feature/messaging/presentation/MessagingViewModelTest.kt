package uz.tarmoqda.feature.messaging.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.*
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.messaging.domain.*
import kotlin.test.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class MessagingViewModelTest {
    @Test fun `failed message preserves text and retry requires server acknowledgement`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try { val repository = FakeMessaging(); val viewModel = ChatViewModel("u1", "c1", repository) { 1000L }; advanceUntilIdle(); viewModel.draft(" Hello "); viewModel.send(); advanceUntilIdle(); val failed = viewModel.state.value.messages.last(); assertEquals(DeliveryState.FAILED, failed.delivery); assertEquals("Hello", failed.text); repository.failSend = false; viewModel.retry(failed.stableKey); advanceUntilIdle(); val sent = viewModel.state.value.messages.last(); assertEquals(DeliveryState.SENT, sent.delivery); assertEquals("server-1", sent.serverId) } finally { Dispatchers.resetMain() }
    }
    @Test fun `archive failure restores exact conversation`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try { val repository = FakeMessaging().apply { failArchive = true }; val viewModel = ConversationsViewModel("u1", repository); advanceUntilIdle(); viewModel.requestArchive("c1"); viewModel.confirmArchive(); advanceUntilIdle(); assertFalse(viewModel.state.value.items.single().archived); assertEquals(DataError.Network.OFFLINE, viewModel.state.value.mutationError) } finally { Dispatchers.resetMain() }
    }
    @Test fun `mute toggles optimistically and rolls back on failure`() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler)); try {
            val repository = FakeMessaging()
            val viewModel = ConversationsViewModel("u1", repository); advanceUntilIdle()
            viewModel.toggleMute("c1"); advanceUntilIdle()
            assertTrue(viewModel.state.value.items.single().muted)
            repository.failMute = true
            viewModel.toggleMute("c1"); advanceUntilIdle()
            assertTrue(viewModel.state.value.items.single().muted) // rolled back to previous muted state
            assertEquals(DataError.Network.OFFLINE, viewModel.state.value.mutationError)
        } finally { Dispatchers.resetMain() }
    }
}
private class FakeMessaging : MessagingRepository {
    var failSend = true; var failArchive = false; var failMute = false
    private val conversation = Conversation("c1", null, "Employer", Message("m0", "Previous", "employer", 1L), 1, false, false, emptyList())
    override suspend fun conversations(accountId: String) = Result.Success(ConversationSnapshot(listOf(conversation)))
    override suspend fun history(accountId: String, conversationId: String, before: Long?, limit: Int) = Result.Success(MessagePage(listOf(conversation.lastMessage!!), 1, false))
    override suspend fun send(accountId: String, conversationId: String, text: String): Result<Message, DataError.Network> = if (failSend) Result.Failure(DataError.Network.OFFLINE) else Result.Success(Message("server-1", text.trim(), accountId, 2L))
    override suspend fun markRead(accountId: String, conversationId: String) = Result.Success(Unit)
    override suspend fun toggleArchive(accountId: String, conversationId: String) = if (failArchive) Result.Failure(DataError.Network.OFFLINE) else Result.Success(Unit)
    override suspend fun toggleMute(accountId: String, conversationId: String) = if (failMute) Result.Failure(DataError.Network.OFFLINE) else Result.Success(Unit)
    override suspend fun unreadCounts(accountId: String) = Result.Success(UnreadCounts(0, 0))
}
