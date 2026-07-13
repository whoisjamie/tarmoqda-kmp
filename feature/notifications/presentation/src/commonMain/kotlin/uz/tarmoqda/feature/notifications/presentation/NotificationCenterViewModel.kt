package uz.tarmoqda.feature.notifications.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.notifications.domain.*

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
) { val unreadCount get() = items.count { !it.read } }

class NotificationCenterViewModel(private val accountId: String, private val repository: NotificationsRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(NotificationCenterState())
    val state = mutableState.asStateFlow()
    init { refresh() }

    fun setUnreadOnly(value: Boolean) { if (value != mutableState.value.unreadOnly) { mutableState.value = NotificationCenterState(unreadOnly = value); refresh() } }
    fun refresh() { viewModelScope.launch { val previous = mutableState.value; mutableState.value = previous.copy(loading = previous.items.isEmpty(), refreshing = previous.items.isNotEmpty(), error = null, paginationError = null); when (val result = repository.list(accountId, previous.unreadOnly, 1, 20)) { is Result.Success -> mutableState.value = previous.copy(items = result.data.data.items, loading = false, refreshing = false, page = result.data.data.page, hasMore = result.data.data.hasMore, offline = result.data.fromCache, stale = result.data.isStale, error = null, paginationError = null); is Result.Failure -> mutableState.value = previous.copy(loading = false, refreshing = false, error = result.error) } } }
    fun loadMore() { val current = mutableState.value; if (current.loading || current.loadingMore || !current.hasMore) return; viewModelScope.launch { mutableState.value = current.copy(loadingMore = true, paginationError = null); when (val result = repository.list(accountId, current.unreadOnly, current.page + 1, 20)) { is Result.Success -> { val merged = (current.items + result.data.data.items).associateBy(AppNotification::id).values.toList(); mutableState.value = current.copy(items = merged, loadingMore = false, page = result.data.data.page, hasMore = result.data.data.hasMore, offline = current.offline || result.data.fromCache, stale = current.stale || result.data.isStale) }; is Result.Failure -> mutableState.value = current.copy(loadingMore = false, paginationError = result.error) } } }
    fun markAllRead() = markRead(mutableState.value.items.filterNot(AppNotification::read).map(AppNotification::id))
    fun markRead(ids: List<String>) { if (ids.isEmpty()) return; val set = ids.toSet(); val previousReadById = mutableState.value.items.filter { it.id in set }.associate { it.id to it.read }; mutableState.update { it.copy(items = it.items.map { n -> if (n.id in set) n.copy(read = true) else n }, mutationError = null) }; viewModelScope.launch { val result = repository.markRead(accountId, ids); if (result is Result.Failure) mutableState.update { state -> state.copy(items = state.items.map { n -> if (n.id in set) n.copy(read = previousReadById[n.id] ?: n.read) else n }, mutationError = result.error) } } }
    fun delete(id: String) { val index = mutableState.value.items.indexOfFirst { it.id == id }; if (index == -1) return; val removed = mutableState.value.items[index]; mutableState.update { it.copy(items = it.items.filterNot { n -> n.id == id }, mutationError = null) }; viewModelScope.launch { val result = repository.delete(accountId, id); if (result is Result.Failure) mutableState.update { state -> if (state.items.any { it.id == id }) state else state.copy(items = state.items.toMutableList().apply { add(index.coerceAtMost(size), removed) }, mutationError = result.error) } } }
    fun clearMutationError() { mutableState.value = mutableState.value.copy(mutationError = null) }
}
