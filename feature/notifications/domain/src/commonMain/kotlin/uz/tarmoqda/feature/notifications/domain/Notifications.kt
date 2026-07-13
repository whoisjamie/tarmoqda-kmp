package uz.tarmoqda.feature.notifications.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.model.PageData

sealed interface NotificationDestination {
    data class Conversation(val id: String) : NotificationDestination
    data class Job(val id: String) : NotificationDestination
    data class Application(val id: String?) : NotificationDestination
    data class Interview(val id: String?) : NotificationDestination
}

data class AppNotification(
    val id: String,
    val type: String?,
    val title: String?,
    val body: String?,
    val read: Boolean,
    val createdAtEpochMillis: Long?,
    val conversationId: String?,
    val applicationId: String?,
    val postId: String?,
    val interviewId: String?,
) {
    val destination: NotificationDestination? get() = when {
        conversationId.isSafeId() -> NotificationDestination.Conversation(conversationId!!)
        postId.isSafeId() -> NotificationDestination.Job(postId!!)
        applicationId.isSafeId() -> NotificationDestination.Application(applicationId)
        interviewId.isSafeId() -> NotificationDestination.Interview(interviewId)
        type == "stage_change" -> NotificationDestination.Application(null)
        type?.startsWith("interview") == true -> NotificationDestination.Interview(null)
        else -> null
    }
}

private fun String?.isSafeId() = this != null && length in 1..128 && all { it.isLetterOrDigit() || it == '-' || it == '_' }
data class NotificationPage(val data: PageData<AppNotification>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

interface NotificationsRepository {
    suspend fun list(accountId: String, unreadOnly: Boolean, page: Int, limit: Int): Result<NotificationPage, DataError.Network>
    suspend fun markRead(accountId: String, ids: List<String>): Result<Unit, DataError.Network>
    suspend fun delete(accountId: String, id: String): Result<Unit, DataError.Network>
}
