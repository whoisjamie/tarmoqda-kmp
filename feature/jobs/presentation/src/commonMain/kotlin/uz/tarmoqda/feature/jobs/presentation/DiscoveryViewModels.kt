package uz.tarmoqda.feature.jobs.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job as CoroutineJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.jobs.domain.Company
import uz.tarmoqda.feature.jobs.domain.CompanyFilters
import uz.tarmoqda.feature.jobs.domain.CompanySnapshot
import uz.tarmoqda.feature.jobs.domain.Job
import uz.tarmoqda.feature.jobs.domain.JobDiscoveryRepository
import kotlin.time.Duration.Companion.milliseconds

data class RecommendedState(val jobs: List<Job> = emptyList(), val loading: Boolean = true, val offline: Boolean = false, val needsProfile: Boolean = false, val error: DataError.Network? = null)
class RecommendedJobsViewModel(private val accountId: String, private val repository: JobDiscoveryRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(RecommendedState())
    val state = mutableState.asStateFlow()
    init { load() }
    fun load() { viewModelScope.launch { mutableState.update { it.copy(loading = true, error = null) }; when (val result = repository.recommended(accountId)) {
        is Result.Success -> mutableState.value = RecommendedState(result.data.data.items, false, result.data.fromCache)
        is Result.Failure -> mutableState.value = RecommendedState(loading = false, needsProfile = result.error == DataError.Network.BAD_REQUEST, error = result.error.takeUnless { it == DataError.Network.BAD_REQUEST })
    } } }
}

data class SavedJobsState(val jobs: List<Job> = emptyList(), val page: Int = 0, val hasMore: Boolean = true, val loading: Boolean = true, val loadingMore: Boolean = false, val offline: Boolean = false, val error: DataError.Network? = null, val mutationJobId: String? = null)
class SavedJobsViewModel(private val accountId: String, private val repository: JobDiscoveryRepository, private val openJob: (String) -> Unit) : ViewModel() {
    private val mutableState = MutableStateFlow(SavedJobsState())
    val state = mutableState.asStateFlow()
    init { load(false) }
    fun retry() = load(false)
    fun loadMore() = load(true)
    fun open(id: String) = openJob(id)
    fun remove(id: String) { if (mutableState.value.mutationJobId != null) return; val previous = mutableState.value.jobs; mutableState.update { it.copy(jobs = it.jobs.filterNot { job -> job.id == id }, mutationJobId = id) }; viewModelScope.launch { when (val result = repository.setSaved(accountId, id, false)) {
        is Result.Success -> mutableState.update { it.copy(mutationJobId = null) }
        is Result.Failure -> mutableState.update { it.copy(jobs = previous, mutationJobId = null, error = result.error) }
    } } }
    private fun load(more: Boolean) { if (more && (!mutableState.value.hasMore || mutableState.value.loadingMore)) return; viewModelScope.launch { val page = if (more) mutableState.value.page + 1 else 1; mutableState.update { if (more) it.copy(loadingMore = true) else it.copy(loading = true, error = null) }; when (val result = repository.saved(accountId, page, 20)) {
        is Result.Success -> mutableState.update { current -> val data = result.data.data; current.copy(jobs = (if (more) current.jobs + data.items else data.items).distinctBy(Job::id), page = data.page, hasMore = data.hasMore, loading = false, loadingMore = false, offline = result.data.fromCache) }
        is Result.Failure -> mutableState.update { it.copy(loading = false, loadingMore = false, error = result.error) }
    } } }
}

data class CompanyState(val snapshot: CompanySnapshot? = null, val loading: Boolean = true, val error: DataError.Network? = null)
class CompanyViewModel(private val companyId: String, private val repository: JobDiscoveryRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(CompanyState())
    val state = mutableState.asStateFlow()
    init { load() }
    fun load() { viewModelScope.launch { mutableState.update { it.copy(loading = true, error = null) }; mutableState.value = when (val result = repository.company(companyId)) { is Result.Success -> CompanyState(result.data, false); is Result.Failure -> CompanyState(loading = false, error = result.error) } } }
}

/** UI state for the company search screen. Region/industry filters are not yet exposed — see [CompanyFilters]. */
data class CompanySearchState(
    val query: String = "",
    val companies: List<Company> = emptyList(),
    val page: Int = 0,
    val hasMore: Boolean = true,
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val isOffline: Boolean = false,
    val error: DataError.Network? = null,
    val loadMoreError: DataError.Network? = null,
)

sealed interface CompanySearchAction {
    /** Triggered on typing inside the search text field. Runs a debounced search query. */
    data class QueryChanged(val value: String) : CompanySearchAction

    /** Retries a failed initial load. */
    data object Retry : CompanySearchAction

    /** Requests the next page of paginated results. */
    data object LoadMore : CompanySearchAction

    /** Opens the selected company's profile. */
    data class OpenCompany(val id: String) : CompanySearchAction
}

/**
 * ViewModel for the public company search screen (`/open/biz/search`).
 *
 * Implements the same 350ms debounce window on text input as [JobSearchViewModel] to avoid
 * spamming the backend search API. Loads an empty query on init, matching the backend's
 * behavior of returning all verified companies when no search term is given.
 */
class CompanySearchViewModel(
    private val repository: JobDiscoveryRepository,
    private val onOpenCompany: (String) -> Unit,
) : ViewModel() {
    private val mutableState = MutableStateFlow(CompanySearchState())
    val state = mutableState.asStateFlow()
    private var searchJob: CoroutineJob? = null

    init { search(loadMore = false) }

    fun onAction(action: CompanySearchAction) {
        when (action) {
            is CompanySearchAction.QueryChanged -> {
                mutableState.update { it.copy(query = action.value) }
                searchJob?.cancel()
                searchJob = viewModelScope.launch { delay(350.milliseconds); search(loadMore = false) }
            }
            CompanySearchAction.Retry -> search(loadMore = false)
            CompanySearchAction.LoadMore -> search(loadMore = true)
            is CompanySearchAction.OpenCompany -> onOpenCompany(action.id)
        }
    }

    private fun search(loadMore: Boolean) {
        if (loadMore && (!mutableState.value.hasMore || mutableState.value.isLoadingMore)) return
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val requestQuery = mutableState.value.query
            val page = if (loadMore) mutableState.value.page + 1 else 1
            mutableState.update { if (loadMore) it.copy(isLoadingMore = true, loadMoreError = null) else it.copy(isLoading = true, error = null) }
            when (val result = repository.searchCompanies(CompanyFilters(requestQuery), page, 20)) {
                is Result.Success -> mutableState.update { current ->
                    // Avoid updating the UI if the user kept typing while this request was flying.
                    if (current.query != requestQuery) current
                    else {
                        val data = result.data.data
                        current.copy(
                            companies = (if (loadMore) current.companies + data.items else data.items).distinctBy(Company::id),
                            page = data.page,
                            hasMore = data.hasMore,
                            isLoading = false,
                            isLoadingMore = false,
                            isOffline = result.data.fromCache,
                        )
                    }
                }
                is Result.Failure -> mutableState.update {
                    if (loadMore) it.copy(isLoadingMore = false, loadMoreError = result.error)
                    else it.copy(isLoading = false, error = result.error)
                }
            }
        }
    }
}
