package uz.tarmoqda.feature.jobs.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.jobs.domain.*

data class JobSearchState(val filters: JobFilters = JobFilters(), val jobs: List<uz.tarmoqda.feature.jobs.domain.Job> = emptyList(), val total: Int = 0, val page: Int = 0, val hasMore: Boolean = true, val isLoading: Boolean = false, val isLoadingMore: Boolean = false, val isOffline: Boolean = false, val isStale: Boolean = false, val lastUpdatedEpochMillis: Long? = null, val error: DataError.Network? = null, val loadMoreError: DataError.Network? = null)
sealed interface JobSearchAction { data class QueryChanged(val value: String) : JobSearchAction; data class FiltersChanged(val value: JobFilters) : JobSearchAction; data object Search : JobSearchAction; data object LoadMore : JobSearchAction; data object Retry : JobSearchAction; data class OpenJob(val id: String) : JobSearchAction }
class JobSearchViewModel(private val repository: JobsRepository, private val onOpenJob: (String) -> Unit = {}) : ViewModel() {
    private val mutableState = MutableStateFlow(JobSearchState())
    val state = mutableState.asStateFlow()
    private var searchJob: Job? = null
    init { search(false) }
    fun onAction(action: JobSearchAction) = when (action) {
        is JobSearchAction.QueryChanged -> { mutableState.update { it.copy(filters = it.filters.copy(query = action.value)) }; searchJob?.cancel(); searchJob = viewModelScope.launch { delay(350); search(false) } }
        is JobSearchAction.FiltersChanged -> { mutableState.update { it.copy(filters = action.value) }; search(false) }
        JobSearchAction.Search, JobSearchAction.Retry -> search(false)
        JobSearchAction.LoadMore -> search(true)
        is JobSearchAction.OpenJob -> onOpenJob(action.id)
    }
    private fun search(loadMore: Boolean) {
        if (loadMore && (!mutableState.value.hasMore || mutableState.value.isLoadingMore)) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val requestFilters = mutableState.value.filters
            val page = if (loadMore) mutableState.value.page + 1 else 1
            mutableState.update { if (loadMore) it.copy(isLoadingMore = true, loadMoreError = null) else it.copy(isLoading = true, error = null, loadMoreError = null) }
            when (val result = repository.search(requestFilters, page, 20)) {
                is Result.Success -> mutableState.update { current ->
                    val pageData = result.data.data
                    if (current.filters != requestFilters) current else current.copy(jobs = (if (loadMore) current.jobs + pageData.items else pageData.items).distinctBy { it.id }, total = pageData.total, page = pageData.page, hasMore = pageData.hasMore, isLoading = false, isLoadingMore = false, isOffline = result.data.fromCache, isStale = result.data.isStale, lastUpdatedEpochMillis = result.data.cachedAtEpochMillis)
                }
                is Result.Failure -> mutableState.update { if (loadMore) it.copy(isLoadingMore = false, loadMoreError = result.error) else it.copy(isLoading = false, error = result.error) }
            }
        }
    }
}
