package uz.tarmoqda.feature.messaging.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.messaging.domain.*

data class ConversationsState(val items: List<Conversation> = emptyList(), val loading: Boolean = true, val refreshing: Boolean = false, val showArchived: Boolean = false, val offline: Boolean = false, val stale: Boolean = false, val error: DataError.Network? = null, val mutationError: DataError.Network? = null, val confirmArchiveId: String? = null) { val visible get() = items.filter { it.archived == showArchived } }
class ConversationsViewModel(private val accountId: String, private val repository: MessagingRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(ConversationsState()); val state = mutableState.asStateFlow(); init { refresh() }
    fun refresh() { viewModelScope.launch { val old = mutableState.value; mutableState.value = old.copy(loading = old.items.isEmpty(), refreshing = old.items.isNotEmpty(), error = null); when (val result = repository.conversations(accountId)) { is Result.Success -> mutableState.value = old.copy(items = result.data.items, loading = false, refreshing = false, offline = result.data.fromCache, stale = result.data.isStale, error = null); is Result.Failure -> mutableState.value = old.copy(loading = false, refreshing = false, error = result.error) } } }
    fun showArchived(value: Boolean) { mutableState.value = mutableState.value.copy(showArchived = value) }
    fun requestArchive(id: String) { mutableState.value = mutableState.value.copy(confirmArchiveId = id) }
    fun cancelArchive() { mutableState.value = mutableState.value.copy(confirmArchiveId = null) }
    fun confirmArchive() { val id = mutableState.value.confirmArchiveId ?: return; mutableState.update { it.copy(items = it.items.map { c -> if (c.id == id) c.copy(archived = !c.archived) else c }, confirmArchiveId = null, mutationError = null) }; viewModelScope.launch { val result = repository.toggleArchive(accountId, id); if (result is Result.Failure) mutableState.update { it.copy(items = it.items.map { c -> if (c.id == id) c.copy(archived = !c.archived) else c }, mutationError = result.error) } } }
    fun clearMutationError() { mutableState.value = mutableState.value.copy(mutationError = null) }
}

data class ChatState(val conversation: Conversation? = null, val messages: List<ChatMessage> = emptyList(), val draft: String = "", val loading: Boolean = true, val offline: Boolean = false, val stale: Boolean = false, val error: DataError.Network? = null, val readError: DataError.Network? = null)
class ChatViewModel(private val accountId: String, private val conversationId: String, private val repository: MessagingRepository, private val now: () -> Long) : ViewModel() {
    private val mutableState = MutableStateFlow(ChatState())
    val state = mutableState.asStateFlow()
    private var sequence = 0L
    private val deliveries = mutableMapOf<String, Job>()
    init { load() }
    fun load() {
        viewModelScope.launch {
            mutableState.value = mutableState.value.copy(loading = true, error = null)
            when (val result = repository.conversations(accountId)) {
                is Result.Success -> {
                    val conversation = result.data.items.firstOrNull { it.id == conversationId }
                    if (conversation == null) {
                        mutableState.value = ChatState(loading = false, error = DataError.Network.NOT_FOUND)
                        return@launch
                    }
                    val seed = conversation.lastMessage?.let {
                        listOf(ChatMessage(it.id, it.id, it.text, it.senderId == accountId, it.sentAtEpochMillis, DeliveryState.SENT))
                    }.orEmpty()
                    val current = mutableState.value
                    mutableState.value = ChatState(conversation, current.messages.ifEmpty { seed }, current.draft, loading = false, offline = result.data.fromCache, stale = result.data.isStale)
                    val read = repository.markRead(accountId, conversationId)
                    if (read is Result.Failure) mutableState.value = mutableState.value.copy(readError = read.error)
                }
                is Result.Failure -> mutableState.value = ChatState(loading = false, error = result.error)
            }
        }
    }
    fun draft(value: String) { if (value.length <= 4_000) mutableState.value = mutableState.value.copy(draft = value) }
    fun send() { val text = mutableState.value.draft.trim(); if (text.isEmpty()) return; val key = "local-${now()}-${sequence++}"; val local = ChatMessage(key, null, text, true, now(), DeliveryState.PENDING); mutableState.value = mutableState.value.copy(messages = mutableState.value.messages + local, draft = ""); deliver(key) }
    fun retry(key: String) { if (deliveries[key]?.isActive == true) return; mutableState.value = mutableState.value.copy(messages = mutableState.value.messages.map { if (it.stableKey == key) it.copy(delivery = DeliveryState.PENDING) else it }); deliver(key) }
    fun cancel(key: String) { deliveries.remove(key)?.cancel(); mutableState.value = mutableState.value.copy(messages = mutableState.value.messages.filterNot { it.stableKey == key }) }
    private fun deliver(key: String) {
        val local = mutableState.value.messages.firstOrNull { it.stableKey == key } ?: return
        deliveries[key] = viewModelScope.launch {
            when (val result = repository.send(accountId, conversationId, local.text)) {
                is Result.Success -> {
                    val acknowledged = ChatMessage(key, result.data.id, result.data.text, true, result.data.sentAtEpochMillis ?: local.sentAtEpochMillis, DeliveryState.SENT)
                    mutableState.value = mutableState.value.copy(messages = mutableState.value.messages.filterNot { it.serverId == result.data.id && it.stableKey != key }.map { if (it.stableKey == key) acknowledged else it })
                }
                is Result.Failure -> mutableState.value = mutableState.value.copy(messages = mutableState.value.messages.map { if (it.stableKey == key) it.copy(delivery = DeliveryState.FAILED) else it })
            }
            deliveries.remove(key)
        }
    }
}
