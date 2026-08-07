package uz.tarmoqda.feature.applications.presentation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.applications.domain.*

/**
 * UI State for the applications list.
 */
data class ApplicationsState(
    val items: List<Application> = emptyList(), 
    val stage: ApplicationStage? = null, 
    val page: Int = 0, 
    val hasMore: Boolean = true, 
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val loadingMore: Boolean = false,
    val offline: Boolean = false,
    val stale: Boolean = false,
    val error: DataError.Network? = null,
    val paginationError: DataError.Network? = null
)

/**
 * ViewModel managing the dashboard of job applications submitted by the candidate.
 *
 * Supports stage filtering, pagination, and caching indicators.
 */
class ApplicationsViewModel(
    private val accountId: String, 
    private val repository: ApplicationsRepository, 
    private val openDetail: (String) -> Unit
) : ViewModel() {
    private val mutableState = MutableStateFlow(ApplicationsState())
    val state = mutableState.asStateFlow()

    init { 
        load(false) 
    }

    /** Filters applications by [stage] (e.g. Applied, Interview, Offer). */
    fun select(stage: ApplicationStage?) { 
        if (stage == mutableState.value.stage) return
        mutableState.update { ApplicationsState(stage = stage) }
        load(false) 
    }

    fun retry() = load(false)
    fun loadMore() = load(true)
    fun open(id: String) = openDetail(id)

    /**
     * Reloads the first page while keeping the current rows visible.
     *
     * Distinct from [retry] only in which flag it raises: pull-to-refresh has its own indicator, so
     * the list must not collapse into the initial-load skeleton underneath it.
     */
    fun refresh() {
        if (mutableState.value.refreshing) return
        load(more = false, refreshing = mutableState.value.items.isNotEmpty())
    }

    /** Performs the remote/local list retrieval. */
    private fun load(more: Boolean, refreshing: Boolean = false) {
        if (more && (!mutableState.value.hasMore || mutableState.value.loadingMore)) return
        viewModelScope.launch {
            val stage = mutableState.value.stage
            val page = if (more) mutableState.value.page + 1 else 1
            mutableState.update {
                when {
                    more -> it.copy(loadingMore = true, paginationError = null)
                    refreshing -> it.copy(refreshing = true, error = null)
                    else -> it.copy(loading = true, error = null)
                }
            }
            when (val result = repository.list(accountId, stage, page, 20)) { 
                is Result.Success -> mutableState.update { current -> 
                    if (current.stage != stage) current 
                    else current.copy(
                        items = (if (more) current.items + result.data.data.items else result.data.data.items).distinctBy(Application::id), 
                        page = result.data.data.page, 
                        hasMore = result.data.data.hasMore,
                        loading = false,
                        refreshing = false,
                        loadingMore = false,
                        offline = result.data.fromCache,
                        stale = result.data.isStale
                    )
                }
                is Result.Failure -> mutableState.update {
                    if (more) it.copy(loadingMore = false, paginationError = result.error)
                    else it.copy(loading = false, refreshing = false, error = result.error)
                }
            } 
        } 
    }
}

/**
 * UI State for checking details and withdrawing an application.
 */
data class ApplicationDetailState(
    val application: Application? = null, 
    val loading: Boolean = true, 
    val withdrawing: Boolean = false, 
    val confirmWithdrawal: Boolean = false, 
    val withdrawn: Boolean = false, 
    val error: DataError.Network? = null, 
    val mutationError: DataError.Network? = null
)

/**
 * ViewModel managing the details page of a single submitted job application.
 *
 * Implements stage history navigation, message access links, and withdrawing applications safely.
 */
class ApplicationDetailViewModel(
    private val accountId: String, 
    private val applicationId: String, 
    private val repository: ApplicationsRepository
) : ViewModel() {
    private val mutableState = MutableStateFlow(ApplicationDetailState())
    val state = mutableState.asStateFlow()

    init { 
        load() 
    }

    /** Loads detail attributes from cache/server. */
    fun load() { 
        viewModelScope.launch { 
            mutableState.update { it.copy(loading = true, error = null) }
            mutableState.value = when (val result = repository.detail(accountId, applicationId)) { 
                is Result.Success -> ApplicationDetailState(application = result.data, loading = false)
                is Result.Failure -> ApplicationDetailState(loading = false, error = result.error) 
            } 
        } 
    }

    /** Displays the confirmation dialog for withdrawal. */
    fun requestWithdraw() { 
        if (mutableState.value.application?.stage?.canWithdraw == true) {
            mutableState.update { it.copy(confirmWithdrawal = true) } 
        }
    }

    fun dismissWithdraw() = mutableState.update { it.copy(confirmWithdrawal = false) }

    /** Confirms withdrawal and updates remote status. */
    fun confirmWithdraw() { 
        val app = mutableState.value.application ?: return
        if (!app.stage.canWithdraw || mutableState.value.withdrawing) return
        mutableState.update { it.copy(confirmWithdrawal = false, withdrawing = true, mutationError = null) }
        viewModelScope.launch { 
            when (val result = repository.withdraw(accountId, app.id, app.stage)) { 
                is Result.Success -> mutableState.update { 
                    it.copy(withdrawing = false, withdrawn = true, application = app.copy(stage = ApplicationStage.WITHDRAWN)) 
                }
                is Result.Failure -> mutableState.update { 
                    it.copy(withdrawing = false, mutationError = result.error) 
                } 
            } 
        } 
    }
}

/** Questionnaire/Screening structure for a job application. */
data class ApplyQuestion(val text: String, val required: Boolean)

/** UI State for submitting a job application. */
data class ApplyState(
    val eligible: Boolean, 
    val questions: List<ApplyQuestion>, 
    val answers: Map<String, String> = emptyMap(), 
    val submitting: Boolean = false, 
    val submitted: Boolean = false, 
    val applicationId: String? = null, 
    val error: DataError.Network? = null
)

/**
 * ViewModel handling job application submissions and screening answer validations.
 */
class ApplyViewModel(
    private val accountId: String,
    private val jobId: String,
    eligible: Boolean,
    questions: List<ApplyQuestion>,
    private val repository: ApplicationsRepository,
    private val savedStateHandle: SavedStateHandle,
) : ViewModel() {
    private val mutableState = MutableStateFlow(ApplyState(eligible, questions))
    val state = mutableState.asStateFlow()

    init {
        // Screening answers are keyed by question index so in-progress input
        // survives Android process death mid-application.
        val restored = questions.withIndex().mapNotNull { (index, question) ->
            savedStateHandle.get<String>(answerKey(index))?.let { question.text to it }
        }.toMap()
        if (restored.isNotEmpty()) mutableState.update { it.copy(answers = restored) }
    }

    /** Logs or clears answers locally for a question field. */
    fun answer(question: String, value: String) {
        mutableState.update { it.copy(answers = it.answers + (question to value), error = null) }
        val index = mutableState.value.questions.indexOfFirst { it.text == question }
        if (index >= 0) savedStateHandle[answerKey(index)] = value
    }

    private fun answerKey(index: Int) = "apply.answer.$index"

    /** Submits screening answers and initiates remote application processing. */
    fun submit() { 
        val current = mutableState.value
        // Validate required questionnaire inputs
        if (!current.eligible || current.submitting || current.submitted || 
            current.questions.any { it.required && current.answers[it.text].isNullOrBlank() }) { 
            if (current.eligible) {
                mutableState.update { it.copy(error = DataError.Network.BAD_REQUEST) }
            }
            return 
        }
        mutableState.update { it.copy(submitting = true, error = null) }
        viewModelScope.launch { 
            val screeningAnswers = current.questions.mapNotNull { q -> 
                current.answers[q.text]?.trim()?.takeIf(String::isNotBlank)?.let { ScreeningAnswer(q.text, it) } 
            }
            when (val result = repository.submit(accountId, SubmitApplication(jobId, screeningAnswers))) { 
                is Result.Success -> mutableState.update { 
                    it.copy(submitting = false, submitted = true, applicationId = result.data?.id) 
                }
                is Result.Failure -> mutableState.update { 
                    it.copy(submitting = false, error = result.error) 
                } 
            } 
        } 
    }
}

