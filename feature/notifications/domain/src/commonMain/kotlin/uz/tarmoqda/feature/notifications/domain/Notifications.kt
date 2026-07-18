package uz.tarmoqda.feature.notifications.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.model.PageData

/**
 * Resolved in-app navigation target for a notification.
 *
 * The [AppNotification.destination] property applies an allowlist of safe IDs
 * to determine which sub-type to return. This ensures only validated identifiers
 * are used for deep-link navigation, preventing path-traversal and injection attacks.
 *
 * @see AppNotification.destination
 */
sealed interface NotificationDestination {
    /** Navigate to a specific messaging conversation. */
    data class Conversation(val id: String) : NotificationDestination
    /** Navigate to a job post detail. */
    data class Job(val id: String) : NotificationDestination
    /** Navigate to an application detail, or the applications list if [id] is null. */
    data class Application(val id: String?) : NotificationDestination
    /** Navigate to an interview detail, or the interviews list if [id] is null. */
    data class Interview(val id: String?) : NotificationDestination
}

/**
 * Domain model for an in-app notification.
 *
 * Notifications may reference related entities (conversation, job post, application,
 * interview) via optional ID fields. The [destination] property resolves these into
 * a type-safe [NotificationDestination] using safe-ID validation.
 *
 * @property id Server-assigned stable identifier.
 * @property type Backend notification type string (e.g. "stage_change", "interview_scheduled").
 * @property title Human-readable title; may be null for system notifications.
 * @property body Notification body text.
 * @property read Whether the user has marked this notification as read.
 * @property createdAtEpochMillis Server creation timestamp; null if omitted by backend.
 * @property conversationId Optional associated conversation for messaging notifications.
 * @property applicationId Optional associated application for stage-change notifications.
 * @property postId Optional associated job post.
 * @property interviewId Optional associated interview.
 */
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
    /**
     * Resolves the notification to a navigation destination using a priority-based strategy:
     * 1. Conversation ID (if safe)
     * 2. Job post ID (if safe)
     * 3. Application ID (if safe)
     * 4. Interview ID (if safe)
     * 5. Fallback based on [type] string for generic stage/interview notifications.
     *
     * Returns `null` when no valid destination can be determined.
     */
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

// Safe ID validation: 1–128 alphanumeric chars, hyphens, or underscores.
// Rejects path-traversal sequences and overly long identifiers.
private fun String?.isSafeId() = this != null && length in 1..128 && all { it.isLetterOrDigit() || it == '-' || it == '_' }

/**
 * A paginated page of notifications with offline-first cache metadata.
 *
 * @property data The paginated notification items with standard pagination info.
 * @property fromCache `true` when this page was served from the local Room cache.
 * @property cachedAtEpochMillis Epoch timestamp of the cache row; `null` for fresh data.
 * @property isStale `true` when the cache age exceeds the freshness threshold.
 */
data class NotificationPage(val data: PageData<AppNotification>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

/**
 * Repository contract for the notifications feature.
 *
 * All methods require a validated [accountId]; blank values return [DataError.Network.UNAUTHORIZED].
 * Implementations follow the offline-first pattern: network-first with Room cache fallback
 * for listing. Mutations (mark-read, delete) are online-only.
 */
interface NotificationsRepository {
    /**
     * Fetches a page of notifications.
     *
     * @param unreadOnly When `true`, only unread notifications are returned.
     * @param page 1-based page number.
     * @param limit Items per page (1–100).
     */
    suspend fun list(accountId: String, unreadOnly: Boolean, page: Int, limit: Int): Result<NotificationPage, DataError.Network>

    /**
     * Marks the specified notifications as read.
     *
     * @param ids List of notification IDs; all must pass safe-ID validation.
     */
    suspend fun markRead(accountId: String, ids: List<String>): Result<Unit, DataError.Network>

    /** Deletes a single notification by [id]. */
    suspend fun delete(accountId: String, id: String): Result<Unit, DataError.Network>

    /**
     * Lightweight unread-notification count for frequent polling (e.g. Home badges).
     *
     * Unlike [list], this hits the backend's purpose-built combined polling endpoint — a single,
     * uncomputed, unpaginated call — rather than a full paginated notification-center query.
     */
    suspend fun unreadCount(accountId: String): Result<Int, DataError.Network>
}
