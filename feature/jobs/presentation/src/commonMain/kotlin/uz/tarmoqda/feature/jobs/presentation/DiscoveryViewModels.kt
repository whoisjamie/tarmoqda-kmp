package uz.tarmoqda.feature.jobs.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.jobs.domain.CompanySnapshot
import uz.tarmoqda.feature.jobs.domain.Job
import uz.tarmoqda.feature.jobs.domain.JobDiscoveryRepository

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
