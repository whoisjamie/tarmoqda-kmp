package uz.tarmoqda.feature.interviews.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result

/**
 * Interview meeting format.
 *
 * Maps to backend wire values; unknown formats fall back to [UNKNOWN].
 */
enum class InterviewType(val wire: String) { PHONE("phone"), VIDEO("video"), IN_PERSON("in_person"), UNKNOWN("unknown"); companion object { fun from(value: String?) = entries.firstOrNull { it.wire == value } ?: UNKNOWN } }

/**
 * Lifecycle status of an interview.
 *
 * Maps to backend wire values; unrecognized statuses fall back to [UNKNOWN].
 */
enum class InterviewStatus(val wire: String) { SCHEDULED("scheduled"), COMPLETED("completed"), CANCELLED("cancelled"), NO_SHOW("no_show"), UNKNOWN("unknown"); companion object { fun from(value: String?) = entries.firstOrNull { it.wire == value } ?: UNKNOWN } }

/**
 * Temporal/status classification used for grouping interviews in the UI.
 *
 * - [UPCOMING]: Scheduled and not yet past the end time.
 * - [PAST]: Completed, no-show, or the scheduled time window has elapsed.
 * - [CANCELLED]: Explicitly cancelled by the employer.
 */
enum class InterviewBucket { UPCOMING, PAST, CANCELLED }

/**
 * Minimal company information associated with an interview.
 *
 * @property id Backend company identifier; nullable when the company is anonymized.
 * @property name Display name of the company.
 * @property logoUrl Optional URL for the company logo image.
 */
data class InterviewCompany(val id: String?, val name: String, val logoUrl: String? = null)

/**
 * Domain model representing a scheduled interview for the candidate.
 *
 * Interviews are always tied to a job application and may include meeting details,
 * interviewer info, and company context.
 *
 * @property id Server-assigned stable identifier.
 * @property title Interview title — falls back to the job post title or "Interview".
 * @property type Meeting format (phone, video, in-person).
 * @property status Current lifecycle status.
 * @property scheduledAtEpochMillis Start time as epoch milliseconds; always > 0 after mapping.
 * @property durationMinutes Expected duration; `null` when the backend doesn't specify.
 * @property location Raw location string — URL for video, phone number for phone, address for in-person.
 * @property interviewer Name of the interviewer, if known.
 * @property postTitle Title of the related job post.
 * @property company Associated [InterviewCompany], if available.
 */
data class Interview(val id: String, val title: String, val type: InterviewType, val status: InterviewStatus, val scheduledAtEpochMillis: Long, val durationMinutes: Int?, val location: String?, val interviewer: String?, val postTitle: String?, val company: InterviewCompany?) {
    /**
     * Classifies this interview into a temporal/status [InterviewBucket].
     *
     * Cancelled interviews always go to [InterviewBucket.CANCELLED].
     * Otherwise, the interview is [PAST][InterviewBucket.PAST] if it has completed,
     * was a no-show, or its scheduled window has elapsed; otherwise [UPCOMING][InterviewBucket.UPCOMING].
     *
     * @param nowEpochMillis Current time for comparison. Duration defaults to 60 min if unspecified.
     */
    fun bucket(nowEpochMillis: Long) = if (status == InterviewStatus.CANCELLED) InterviewBucket.CANCELLED else if (status == InterviewStatus.COMPLETED || status == InterviewStatus.NO_SHOW || scheduledAtEpochMillis + (durationMinutes ?: 60).coerceAtLeast(1) * 60_000L < nowEpochMillis) InterviewBucket.PAST else InterviewBucket.UPCOMING

    /** Returns a validated HTTPS/HTTP URL for video interviews, or `null` if the location is invalid or not a video type. */
    val safeWebLink get() = location?.trim()?.takeIf { type == InterviewType.VIDEO && (it.startsWith("https://") || it.startsWith("http://")) && !it.contains(' ') }

    /** Returns a sanitized phone number (digits and '+' only) for phone interviews, or `null` if invalid. Requires 7–15 digits. */
    val safePhone get() = location?.filter { it.isDigit() || it == '+' }?.takeIf { type == InterviewType.PHONE && it.count(Char::isDigit) in 7..15 }

    /** Returns a validated address string for in-person interviews, or `null` if too short/long or wrong type. */
    val safeAddress get() = location?.trim()?.takeIf { type == InterviewType.IN_PERSON && it.length in 3..300 }
}

/**
 * A point-in-time snapshot of the candidate's interviews with offline-first metadata.
 *
 * @property items Interviews sorted by scheduled time ascending.
 * @property fromCache `true` when served from the local Room cache.
 * @property cachedAtEpochMillis Timestamp of the cache row; `null` for fresh data.
 * @property isStale `true` when cache age exceeds the freshness threshold (default: 10 min).
 */
data class InterviewSnapshot(val items: List<Interview>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)

/**
 * Repository contract for the interviews feature.
 *
 * Blank [accountId] returns [DataError.Network.UNAUTHORIZED].
 * Implementations follow offline-first: network-first with Room cache fallback.
 */
interface InterviewsRepository { suspend fun mine(accountId: String): Result<InterviewSnapshot, DataError.Network> }
