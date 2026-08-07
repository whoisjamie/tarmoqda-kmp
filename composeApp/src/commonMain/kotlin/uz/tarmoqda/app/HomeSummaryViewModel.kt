package uz.tarmoqda.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.applications.domain.ApplicationsRepository
import uz.tarmoqda.feature.interviews.domain.InterviewBucket
import uz.tarmoqda.feature.interviews.domain.InterviewsRepository
import uz.tarmoqda.feature.messaging.domain.MessagingRepository

/** Lightweight indicators and activity counts shown on the Home screen. */
data class HomeSummaryState(
    val unreadNotifications: Int = 0,
    val unreadMessages: Int = 0,
    val activeApplications: Int = 0,
    val upcomingInterviews: Int = 0,
    val isRefreshing: Boolean = false,
)

/**
 * Loads lightweight counts for the Home header and its Applications/Interviews quick actions.
 *
 * Refresh is triggered by the Home destination each time it (re)enters composition, so counts
 * update after the user returns from any of the four destinations this summarizes. Each source
 * is fetched independently and failures are silent — this is best-effort decoration and must
 * never surface errors on Home.
 */
class HomeSummaryViewModel(
    private val accountId: String,
    private val messagingRepository: MessagingRepository,
    private val applicationsRepository: ApplicationsRepository,
    private val interviewsRepository: InterviewsRepository,
    private val nowEpochMillis: () -> Long,
) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeSummaryState())
    val state = mutableState.asStateFlow()

    /** Counts still in flight for the current refresh. Only touched from `viewModelScope` (main). */
    private var outstanding = 0

    /**
     * Refreshes all counts and reports progress via [HomeSummaryState.isRefreshing].
     *
     * [visible] is what pull-to-refresh passes: the indicator must stay up until every source has
     * answered. The automatic refresh on entering Home passes false, since a spinner appearing on
     * its own each time the tab is opened would be noise.
     */
    fun refresh(visible: Boolean = false) {
        if (visible) {
            if (mutableState.value.isRefreshing) return
            outstanding = 3
            mutableState.value = mutableState.value.copy(isRefreshing = true)
        }
        // Both badges come from one call to the backend's lightweight combined polling endpoint
        // (GET /messaging), which returns unread conversations and unread notifications together —
        // fetching them separately would hit the same endpoint twice per refresh.
        viewModelScope.launch {
            val counts = messagingRepository.unreadCounts(accountId)
            if (counts is Result.Success) {
                mutableState.value = mutableState.value.copy(
                    unreadNotifications = counts.data.notifications,
                    unreadMessages = counts.data.messages,
                )
            }
            settle(visible)
        }
        viewModelScope.launch {
            // No lightweight "count only" contract exists for applications, so this reads one
            // bounded page (the backend's declared max) and counts non-terminal stages
            // client-side, rather than the client/dashboard endpoint (whose totalApplications
            // counts every stage, including hired/rejected/withdrawn) or four separate
            // per-stage calls just to sum an exact total for a decorative stat.
            val applications = applicationsRepository.list(accountId, stage = null, page = 1, limit = 100)
            if (applications is Result.Success) {
                val active = applications.data.data.items.count { it.stage.isActive }
                mutableState.value = mutableState.value.copy(activeApplications = active)
            }
            settle(visible)
        }
        viewModelScope.launch {
            val interviews = interviewsRepository.mine(accountId)
            if (interviews is Result.Success) {
                val now = nowEpochMillis()
                val upcoming = interviews.data.items.count { it.bucket(now) == InterviewBucket.UPCOMING }
                mutableState.value = mutableState.value.copy(upcomingInterviews = upcoming)
            }
            settle(visible)
        }
    }

    private fun settle(visible: Boolean) {
        if (!visible) return
        outstanding -= 1
        if (outstanding <= 0) mutableState.value = mutableState.value.copy(isRefreshing = false)
    }
}
