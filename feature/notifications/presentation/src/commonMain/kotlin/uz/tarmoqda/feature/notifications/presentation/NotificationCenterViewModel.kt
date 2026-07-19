package uz.tarmoqda.feature.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.notifications.domain.*

/**
 * UI State for the Notification Center screen.
 */
data class NotificationCenterState(
    val items: List<AppNotification> = emptyList(),
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val page: Int = 0,
    val hasMore: Boolean = true,
    val unreadOnly: Boolean = false,
    val offline: Boolean = false,
    val stale: Boolean = false,
    val error: DataError.Network? = null,
    val paginationError: DataError.Network? = null,
    val mutationError: DataError.Network? = null,
) { 
    /** The unread notification count. */
    val unreadCount get() = items.count { !it.read } 
}

/**
 * ViewModel managing paginated push notifications.
 *
 * Implements optimistic mutations (mark as read, delete notification) and rollbacks if the remote HTTP call fails.
 */
class NotificationCenterViewModel(
    private val accountId: String, 
    private val repository: NotificationsRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(NotificationCenterState())
    val state = mutableState.asStateFlow()
    
    init { 
        refresh() 
    }

    /** Switches between viewing all notifications or only unread ones. */
    fun setUnreadOnly(value: Boolean) { 
        if (value != mutableState.value.unreadOnly) { 
            mutableState.value = NotificationCenterState(unreadOnly = value)
            refresh() 
        } 
    }

    /** Refreshes notification listings. */
    fun refresh() { 
        viewModelScope.launch { 
            val previous = mutableState.value
            mutableState.value = previous.copy(
                loading = previous.items.isEmpty(), 
                refreshing = previous.items.isNotEmpty(), 
                error = null, 
                paginationError = null
            )
            when (val result = repository.list(accountId, previous.unreadOnly, 1, 20)) { 
                is Result.Success -> mutableState.value = previous.copy(
                    items = result.data.data.items, 
                    loading = false, 
                    refreshing = false, 
                    page = result.data.data.page, 
                    hasMore = result.data.data.hasMore, 
                    offline = result.data.fromCache, 
                    stale = result.data.isStale, 
                    error = null, 
                    paginationError = null
                )
                is Result.Failure -> mutableState.value = previous.copy(
                    loading = false, 
                    refreshing = false, 
                    error = result.error
                ) 
            } 
        } 
    }

    /** Loads next page of paginated notifications. */
    fun loadMore() { 
        val current = mutableState.value
        if (current.loading || current.loadingMore || !current.hasMore) return
        viewModelScope.launch { 
            mutableState.value = current.copy(loadingMore = true, paginationError = null)
            when (val result = repository.list(accountId, current.unreadOnly, current.page + 1, 20)) { 
                is Result.Success -> { 
                    val merged = (current.items + result.data.data.items).associateBy(AppNotification::id).values.toList()
                    mutableState.value = current.copy(
                        items = merged, 
                        loadingMore = false, 
                        page = result.data.data.page, 
                        hasMore = result.data.data.hasMore, 
                        offline = current.offline || result.data.fromCache, 
                        stale = current.stale || result.data.isStale
                    ) 
                }
                is Result.Failure -> mutableState.value = current.copy(
                    loadingMore = false, 
                    paginationError = result.error
                ) 
            } 
        } 
    }

    /** Convenience action to mark all notifications as read. */
    fun markAllRead() = markRead(mutableState.value.items.filterNot(AppNotification::read).map(AppNotification::id))

    /** Optimistically marks specified notifications as read, rolling back on error. */
    fun markRead(ids: List<String>) { 
        if (ids.isEmpty()) return
        val set = ids.toSet()
        val previousReadById = mutableState.value.items.filter { it.id in set }.associate { it.id to it.read }
        // Optimistic UI state update
        mutableState.update { it.copy(
            items = it.items.map { n -> if (n.id in set) n.copy(read = true) else n }, 
            mutationError = null
        ) }
        viewModelScope.launch { 
            val result = repository.markRead(accountId, ids)
            if (result is Result.Failure) {
                // Rollback to original state on network failure
                mutableState.update { state -> 
                    state.copy(
                        items = state.items.map { n -> if (n.id in set) n.copy(read = previousReadById[n.id] ?: n.read) else n }, 
                        mutationError = result.error
                    ) 
                }
            }
        } 
    }

    /** Optimistically deletes a notification, rolling back on error. */
    fun delete(id: String) { 
        val index = mutableState.value.items.indexOfFirst { it.id == id }
        if (index == -1) return
        val removed = mutableState.value.items[index]
        // Optimistic UI state delete
        mutableState.update { it.copy(
            items = it.items.filterNot { n -> n.id == id }, 
            mutationError = null
        ) }
        viewModelScope.launch { 
            val result = repository.delete(accountId, id)
            if (result is Result.Failure) {
                // Rollback and insert notification back at its previous position on error
                mutableState.update { state -> 
                    if (state.items.any { it.id == id }) state 
                    else state.copy(
                        items = state.items.toMutableList().apply { add(index.coerceAtMost(size), removed) }, 
                        mutationError = result.error
                    ) 
                }
            }
        } 
    }

    /**
     * Optimistically deletes every already-read notification with a single bulk request,
     * rolling the list back on error. Read items are the safe bulk target: deleting them
     * cannot discard anything the user hasn't seen yet.
     */
    fun clearRead() {
        val current = mutableState.value
        val read = current.items.filter(AppNotification::read)
        if (read.isEmpty()) return
        val ids = read.map(AppNotification::id)
        mutableState.update { it.copy(items = it.items.filterNot(AppNotification::read), mutationError = null) }
        viewModelScope.launch {
            val result = repository.deleteMany(accountId, ids)
            if (result is Result.Failure) {
                mutableState.update { it.copy(items = current.items, mutationError = result.error) }
            }
        }
    }

    fun clearMutationError() {
        mutableState.value = mutableState.value.copy(mutationError = null)
    }
}

