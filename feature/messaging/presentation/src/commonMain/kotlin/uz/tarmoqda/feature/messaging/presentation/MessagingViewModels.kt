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

/**
 * UI State for the candidate's conversation inbox screen.
 */
data class ConversationsState(
    val items: List<Conversation> = emptyList(), 
    val loading: Boolean = true, 
    val refreshing: Boolean = false, 
    val showArchived: Boolean = false, 
    val offline: Boolean = false, 
    val stale: Boolean = false, 
    val error: DataError.Network? = null, 
    val mutationError: DataError.Network? = null, 
    val confirmArchiveId: String? = null
) { 
    /** Filters visible conversations according to the active tab (inbox vs archive). */
    val visible get() = items.filter { it.archived == showArchived } 
}

/**
 * ViewModel managing the conversations inbox list.
 *
 * Supports tab switching between active/archived messages and optimistic archiving.
 */
class ConversationsViewModel(
    private val accountId: String, 
    private val repository: MessagingRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(ConversationsState())
    val state = mutableState.asStateFlow()

    init { 
        refresh() 
    }

    /** Refreshes conversations from cache/server. */
    fun refresh() { 
        viewModelScope.launch { 
            val old = mutableState.value
            mutableState.value = old.copy(
                loading = old.items.isEmpty(), 
                refreshing = old.items.isNotEmpty(), 
                error = null
            )
            when (val result = repository.conversations(accountId)) { 
                is Result.Success -> mutableState.value = old.copy(
                    items = result.data.items, 
                    loading = false, 
                    refreshing = false, 
                    offline = result.data.fromCache, 
                    stale = result.data.isStale, 
                    error = null
                )
                is Result.Failure -> mutableState.value = old.copy(
                    loading = false, 
                    refreshing = false, 
                    error = result.error
                ) 
            } 
        } 
    }

    fun showArchived(value: Boolean) { 
        mutableState.value = mutableState.value.copy(showArchived = value) 
    }

    fun requestArchive(id: String) { 
        mutableState.value = mutableState.value.copy(confirmArchiveId = id) 
    }

    fun cancelArchive() { 
        mutableState.value = mutableState.value.copy(confirmArchiveId = null) 
    }

    /** Optimistically archives a conversation and rollbacks if the remote operation fails. */
    fun confirmArchive() { 
        val id = mutableState.value.confirmArchiveId ?: return
        // Optimistic UI state toggle
        mutableState.update { it.copy(
            items = it.items.map { c -> if (c.id == id) c.copy(archived = !c.archived) else c }, 
            confirmArchiveId = null, 
            mutationError = null
        ) }
        viewModelScope.launch { 
            val result = repository.toggleArchive(accountId, id)
            if (result is Result.Failure) {
                // Rollback on remote error
                mutableState.update { it.copy(
                    items = it.items.map { c -> if (c.id == id) c.copy(archived = !c.archived) else c }, 
                    mutationError = result.error
                ) }
            }
        } 
    }

    /**
     * Optimistically toggles mute for a conversation and rolls back on remote failure.
     *
     * Unlike archiving there is no confirmation dialog: muting is instantly reversible
     * from the same button and has no destructive effect.
     */
    fun toggleMute(id: String) {
        mutableState.update { it.copy(
            items = it.items.map { c -> if (c.id == id) c.copy(muted = !c.muted) else c },
            mutationError = null
        ) }
        viewModelScope.launch {
            val result = repository.toggleMute(accountId, id)
            if (result is Result.Failure) {
                mutableState.update { it.copy(
                    items = it.items.map { c -> if (c.id == id) c.copy(muted = !c.muted) else c },
                    mutationError = result.error
                ) }
            }
        }
    }

    fun clearMutationError() {
        mutableState.value = mutableState.value.copy(mutationError = null)
    }
}

/**
 * UI State for the chat session screen.
 */
data class ChatState(
    val conversation: Conversation? = null,
    val messages: List<ChatMessage> = emptyList(),
    val draft: String = "",
    val loading: Boolean = true,
    val offline: Boolean = false,
    val stale: Boolean = false,
    val error: DataError.Network? = null,
    val readError: DataError.Network? = null,
    /** Whether older messages exist before the oldest item currently in [messages]. */
    val hasOlder: Boolean = false,
    val loadingOlder: Boolean = false,
)

/**
 * ViewModel managing the active chat session (messages list, input draft, message submission).
 *
 * Implements offline-first messaging safety features:
 * - Assigns temporary local keys (e.g. `local-timestamp-seq`) to optimistically add messages in PENDING state.
 * - Handles asynchronous API callbacks to mark sent messages as acknowledged/SENT.
 * - Supports manual message retry or cancel on network dropouts.
 */
class ChatViewModel(
    private val accountId: String, 
    private val conversationId: String, 
    private val repository: MessagingRepository, 
    private val now: () -> Long
) : ViewModel() {
    private val mutableState = MutableStateFlow(ChatState())
    val state = mutableState.asStateFlow()
    
    private var sequence = 0L
    private val deliveries = mutableMapOf<String, Job>()

    init { 
        load() 
    }

    /** Loads message history and automatically marks incoming messages as read. */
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
                    // Prefer the paginated thread; fall back to the single lastMessage seed if the
                    // history call itself fails so the screen isn't left completely empty.
                    val history = repository.history(accountId, conversationId, before = null, limit = 50)
                    val seed = when (history) {
                        is Result.Success -> history.data.messages.map { it.toChatMessage(accountId) }
                        is Result.Failure -> conversation.lastMessage?.let {
                            listOf(ChatMessage(it.id, it.id, it.text, it.senderId == accountId, it.sentAtEpochMillis, DeliveryState.SENT))
                        }.orEmpty()
                    }
                    val current = mutableState.value
                    val localMessages = current.messages.filter { it.delivery != DeliveryState.SENT }
                    val mergedMessages = (seed + localMessages).distinctBy { it.serverId ?: it.stableKey }
                    mutableState.value = ChatState(
                        conversation = conversation,
                        messages = mergedMessages,
                        draft = current.draft,
                        loading = false,
                        offline = result.data.fromCache,
                        stale = result.data.isStale,
                        hasOlder = (history as? Result.Success)?.data?.hasMore ?: false,
                    )
                    // Mark as read asynchronously
                    val read = repository.markRead(accountId, conversationId)
                    if (read is Result.Failure) {
                        mutableState.value = mutableState.value.copy(readError = read.error)
                    }
                }
                is Result.Failure -> mutableState.value = ChatState(loading = false, error = result.error)
            }
        }
    }

    /** Fetches the page of messages older than the oldest one currently loaded and prepends it. */
    fun loadOlder() {
        val current = mutableState.value
        if (current.loadingOlder || !current.hasOlder) return
        val before = current.messages.firstOrNull()?.sentAtEpochMillis ?: return
        mutableState.value = current.copy(loadingOlder = true)
        viewModelScope.launch {
            when (val result = repository.history(accountId, conversationId, before = before, limit = 50)) {
                is Result.Success -> mutableState.update {
                    val older = result.data.messages.map { message -> message.toChatMessage(accountId) }
                    it.copy(
                        messages = (older + it.messages).distinctBy { message -> message.serverId ?: message.stableKey },
                        hasOlder = result.data.hasMore,
                        loadingOlder = false,
                    )
                }
                is Result.Failure -> mutableState.update { it.copy(loadingOlder = false) }
            }
        }
    }

    /** Updates the chat draft field, capping lengths to 4000 characters. */
    fun draft(value: String) { 
        if (value.length <= 4_000) {
            mutableState.value = mutableState.value.copy(draft = value) 
        }
    }

    /** Optimistically appends the drafted text and initiates transmission. */
    fun send() { 
        val text = mutableState.value.draft.trim()
        if (text.isEmpty()) return
        val key = "local-${now()}-${sequence++}"
        val local = ChatMessage(key, null, text, true, now(), DeliveryState.PENDING)
        mutableState.value = mutableState.value.copy(
            messages = mutableState.value.messages + local, 
            draft = ""
        )
        deliver(key) 
    }

    /** Retries delivery of a failed message. */
    fun retry(key: String) { 
        if (deliveries[key]?.isActive == true) return
        mutableState.value = mutableState.value.copy(
            messages = mutableState.value.messages.map { if (it.stableKey == key) it.copy(delivery = DeliveryState.PENDING) else it }
        )
        deliver(key) 
    }

    /** Cancels a pending message delivery job and deletes it from the UI list. */
    fun cancel(key: String) { 
        deliveries.remove(key)?.cancel()
        mutableState.value = mutableState.value.copy(
            messages = mutableState.value.messages.filterNot { it.stableKey == key }
        )
    }

    /** Asynchronously submits the pending message to the network. */
    private fun deliver(key: String) {
        val local = mutableState.value.messages.firstOrNull { it.stableKey == key } ?: return
        deliveries[key] = viewModelScope.launch {
            when (val result = repository.send(accountId, conversationId, local.text)) {
                is Result.Success -> {
                    val acknowledged = ChatMessage(
                        stableKey = key, 
                        serverId = result.data.id, 
                        text = result.data.text, 
                        mine = true, 
                        sentAtEpochMillis = result.data.sentAtEpochMillis ?: local.sentAtEpochMillis, 
                        delivery = DeliveryState.SENT
                    )
                    // Replace the optimistic placeholder with the acknowledged record
                    mutableState.value = mutableState.value.copy(
                        messages = mutableState.value.messages.filterNot { it.serverId == result.data.id && it.stableKey != key }
                            .map { if (it.stableKey == key) acknowledged else it }
                    )
                }
                is Result.Failure -> {
                    // Update state to failed so the user can retry or cancel
                    mutableState.value = mutableState.value.copy(
                        messages = mutableState.value.messages.map { if (it.stableKey == key) it.copy(delivery = DeliveryState.FAILED) else it }
                    )
                }
            }
            deliveries.remove(key)
        }
    }
}

private fun Message.toChatMessage(accountId: String) = ChatMessage(id, id, text, senderId == accountId, sentAtEpochMillis, DeliveryState.SENT)
