package uz.tarmoqda.feature.interviews.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result

enum class InterviewType(val wire: String) { PHONE("phone"), VIDEO("video"), IN_PERSON("in_person"), UNKNOWN("unknown"); companion object { fun from(value: String?) = entries.firstOrNull { it.wire == value } ?: UNKNOWN } }
enum class InterviewStatus(val wire: String) { SCHEDULED("scheduled"), COMPLETED("completed"), CANCELLED("cancelled"), NO_SHOW("no_show"), UNKNOWN("unknown"); companion object { fun from(value: String?) = entries.firstOrNull { it.wire == value } ?: UNKNOWN } }
enum class InterviewBucket { UPCOMING, PAST, CANCELLED }
data class InterviewCompany(val id: String?, val name: String, val logoUrl: String? = null)
data class Interview(val id: String, val title: String, val type: InterviewType, val status: InterviewStatus, val scheduledAtEpochMillis: Long, val durationMinutes: Int?, val location: String?, val interviewer: String?, val postTitle: String?, val company: InterviewCompany?) {
    fun bucket(nowEpochMillis: Long) = if (status == InterviewStatus.CANCELLED) InterviewBucket.CANCELLED else if (status == InterviewStatus.COMPLETED || status == InterviewStatus.NO_SHOW || scheduledAtEpochMillis + (durationMinutes ?: 60).coerceAtLeast(1) * 60_000L < nowEpochMillis) InterviewBucket.PAST else InterviewBucket.UPCOMING
    val safeWebLink get() = location?.trim()?.takeIf { type == InterviewType.VIDEO && (it.startsWith("https://") || it.startsWith("http://")) && !it.contains(' ') }
    val safePhone get() = location?.filter { it.isDigit() || it == '+' }?.takeIf { type == InterviewType.PHONE && it.count(Char::isDigit) in 7..15 }
    val safeAddress get() = location?.trim()?.takeIf { type == InterviewType.IN_PERSON && it.length in 3..300 }
}
data class InterviewSnapshot(val items: List<Interview>, val fromCache: Boolean = false, val cachedAtEpochMillis: Long? = null, val isStale: Boolean = false)
interface InterviewsRepository { suspend fun mine(accountId: String): Result<InterviewSnapshot, DataError.Network> }
