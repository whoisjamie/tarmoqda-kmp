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
import uz.tarmoqda.feature.notifications.domain.NotificationsRepository

/** Lightweight indicators and activity counts shown on the Home screen. */
data class HomeSummaryState(
    val unreadNotifications: Int = 0,
    val unreadMessages: Int = 0,
    val activeApplications: Int = 0,
    val upcomingInterviews: Int = 0,
)

/**
 * Loads lightweight counts for the Home header and its Applications/Interviews quick actions.
 *
 * Refresh is triggered by the Home destination each time it (re)enters composition, so counts
 * update after the user returns from any of the four destinations this summarizes. Every count
 * is fetched independently and failures are silent — this is best-effort decoration and must
 * never surface errors on Home.
 */
class HomeSummaryViewModel(
    private val accountId: String,
    private val notificationsRepository: NotificationsRepository,
    private val messagingRepository: MessagingRepository,
    private val applicationsRepository: ApplicationsRepository,
    private val interviewsRepository: InterviewsRepository,
    private val nowEpochMillis: () -> Long,
) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeSummaryState())
    val state = mutableState.asStateFlow()

    fun refresh() {
        // Both badges read from the backend's lightweight combined polling endpoint
        // (GET /messaging) rather than a full paginated notification-center query or a full
        // conversation list fetch — this screen only ever needs the two counts.
        viewModelScope.launch {
            val notifications = notificationsRepository.unreadCount(accountId)
            if (notifications is Result.Success) {
                mutableState.value = mutableState.value.copy(unreadNotifications = notifications.data)
            }
        }
        viewModelScope.launch {
            val messages = messagingRepository.unreadMessagesCount(accountId)
            if (messages is Result.Success) {
                mutableState.value = mutableState.value.copy(unreadMessages = messages.data)
            }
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
        }
        viewModelScope.launch {
            val interviews = interviewsRepository.mine(accountId)
            if (interviews is Result.Success) {
                val now = nowEpochMillis()
                val upcoming = interviews.data.items.count { it.bucket(now) == InterviewBucket.UPCOMING }
                mutableState.value = mutableState.value.copy(upcomingInterviews = upcoming)
            }
        }
    }
}
