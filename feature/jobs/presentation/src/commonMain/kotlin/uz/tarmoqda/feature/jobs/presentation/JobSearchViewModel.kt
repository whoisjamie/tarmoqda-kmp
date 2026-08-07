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
import kotlin.time.Duration.Companion.milliseconds

/**
 * UI State representation for the Job Search screen.
 *
 * Supports tracking pagination (page, hasMore), status flags (isLoading, isLoadingMore),
 * connection indicators (isOffline, isStale, lastUpdatedEpochMillis), and error channels.
 */
data class JobSearchState(
    val filters: JobFilters = JobFilters(), 
    val jobs: List<uz.tarmoqda.feature.jobs.domain.Job> = emptyList(), 
    val total: Int = 0, 
    val page: Int = 0, 
    val hasMore: Boolean = true, 
    val isLoading: Boolean = false, 
    val isRefreshing: Boolean = false, 
    val isLoadingMore: Boolean = false, 
    val isOffline: Boolean = false, 
    val isStale: Boolean = false, 
    val lastUpdatedEpochMillis: Long? = null, 
    val error: DataError.Network? = null, 
    val loadMoreError: DataError.Network? = null
)

/**
 * Candidate actions on the Job Search dashboard.
 */
sealed interface JobSearchAction { 
    /** Triggered on typing inside the search text field. Runs a debounced search query. */
    data class QueryChanged(val value: String) : JobSearchAction
    
    /**
     * Triggered when filters (experience, location, salary) are customized.
     * [debounce] delays the search like text input — used by the salary fields,
     * where every typed digit would otherwise fire a request.
     */
    data class FiltersChanged(val value: JobFilters, val debounce: Boolean = false) : JobSearchAction
    
    /** Manual request to refresh search results. */
    data object Search : JobSearchAction
    
    /** Requests the next page of paginated results. */
    data object LoadMore : JobSearchAction
    
    /** Retries a failed initial load search query. */
    data object Retry : JobSearchAction
    
    /**
     * Pull-to-refresh. Re-runs the current query but reports [JobSearchState.isRefreshing] instead
     * of [JobSearchState.isLoading], so the rows already on screen stay put under the indicator.
     */
    data object Refresh : JobSearchAction
    
    /** Opens details for the selected job. */
    data class OpenJob(val id: String) : JobSearchAction 
}

/**
 * ViewModel managing job discoveries and filters.
 *
 * Implements a 350ms debounce window on text query inputs to avoid spamming the backend search API.
 * Tracks stale/cached status details returned by the repository to show warning chips.
 */
class JobSearchViewModel(
    private val repository: JobsRepository, 
    private val onOpenJob: (String) -> Unit = {}
) : ViewModel() {
    private val mutableState = MutableStateFlow(JobSearchState())
    val state = mutableState.asStateFlow()
    
    private var searchJob: Job? = null

    init { 
        search(false) 
    }

    fun onAction(action: JobSearchAction) = when (action) {
        is JobSearchAction.QueryChanged -> { 
            mutableState.update { it.copy(filters = it.filters.copy(query = action.value)) }
            searchJob?.cancel() 
            // Debounce input to prevent network overload
            searchJob = viewModelScope.launch { 
                delay(350.milliseconds)
                search(false) 
            } 
        }
        is JobSearchAction.FiltersChanged -> {
            mutableState.update { it.copy(filters = action.value) }
            searchJob?.cancel()
            if (action.debounce) {
                searchJob = viewModelScope.launch {
                    delay(350.milliseconds)
                    search(false)
                }
            } else {
                search(false)
            }
        }
        JobSearchAction.Search, JobSearchAction.Retry -> search(false)
        JobSearchAction.Refresh -> search(false, refreshing = mutableState.value.jobs.isNotEmpty())
        JobSearchAction.LoadMore -> search(true)
        is JobSearchAction.OpenJob -> onOpenJob(action.id)
    }

    /**
     * Executes the search operation via the repository.
     * @param loadMore True when pulling the next paginated page of results.
     */
    private fun search(loadMore: Boolean, refreshing: Boolean = false) {
        if (loadMore && (!mutableState.value.hasMore || mutableState.value.isLoadingMore)) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val requestFilters = mutableState.value.filters
            val page = if (loadMore) mutableState.value.page + 1 else 1
            mutableState.update { 
                when {
                    loadMore -> it.copy(isLoadingMore = true, loadMoreError = null)
                    refreshing -> it.copy(isRefreshing = true, error = null, loadMoreError = null)
                    else -> it.copy(isLoading = true, error = null, loadMoreError = null)
                }
            }
            when (val result = repository.search(requestFilters, page, 20)) {
                is Result.Success -> mutableState.update { current ->
                    val pageData = result.data.data
                    // Avoid updating the UI if the user altered the filters/query while this request was flying
                    if (current.filters != requestFilters) current 
                    else current.copy(
                        jobs = (if (loadMore) current.jobs + pageData.items else pageData.items).distinctBy { it.id }, 
                        total = pageData.total, 
                        page = pageData.page, 
                        hasMore = pageData.hasMore, 
                        isLoading = false, 
                        isRefreshing = false, 
                        isLoadingMore = false, 
                        isOffline = result.data.fromCache, 
                        isStale = result.data.isStale, 
                        lastUpdatedEpochMillis = result.data.cachedAtEpochMillis
                    )
                }
                is Result.Failure -> mutableState.update { 
                    if (loadMore) it.copy(isLoadingMore = false, loadMoreError = result.error) 
                    else it.copy(isLoading = false, isRefreshing = false, error = result.error) 
                }
            }
        }
    }
}

