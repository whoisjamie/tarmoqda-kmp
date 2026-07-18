package uz.tarmoqda.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.messaging.domain.MessagingRepository
import uz.tarmoqda.feature.notifications.domain.NotificationsRepository

/** Unread indicators shown on the Home screen's notification and message entry points. */
data class HomeBadgesState(val unreadNotifications: Int = 0, val unreadMessages: Int = 0)

/**
 * Loads lightweight unread counts for the Home header.
 *
 * Refresh is triggered by the Home destination each time it (re)enters composition, so counts
 * update after the user returns from the notification center or a chat. Failures are silent —
 * badges are best-effort decoration and must never surface errors on Home.
 */
class HomeBadgesViewModel(
    private val accountId: String,
    private val notificationsRepository: NotificationsRepository,
    private val messagingRepository: MessagingRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(HomeBadgesState())
    val state = mutableState.asStateFlow()

    fun refresh() {
        viewModelScope.launch {
            // limit matches the notification center's page size so the shared offline cache
            // entry stays interchangeable between this count query and the full list screen.
            val notifications = notificationsRepository.list(accountId, unreadOnly = true, page = 1, limit = 20)
            if (notifications is Result.Success) {
                mutableState.value = mutableState.value.copy(unreadNotifications = notifications.data.data.total)
            }
        }
        viewModelScope.launch {
            val conversations = messagingRepository.conversations(accountId)
            if (conversations is Result.Success) {
                mutableState.value = mutableState.value.copy(
                    unreadMessages = conversations.data.items.filterNot { it.archived }.sumOf { it.unreadCount },
                )
            }
        }
    }
}
