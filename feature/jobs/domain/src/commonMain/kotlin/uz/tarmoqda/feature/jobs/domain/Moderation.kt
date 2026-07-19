package uz.tarmoqda.feature.jobs.domain

import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result

/**
 * What a report is filed against. [code] is the backend's numeric `targetType`
 * (1=Post, 2=Conversation, 3=Client, 4=Business); the job-seeker app only
 * reports the two public content types it can browse.
 */
enum class ReportTarget(val code: Int) { JOB(1), COMPANY(4) }

/** Report categories with the backend's numeric `category` codes. */
enum class ReportCategory(val code: Int) { SPAM(1), SCAM(2), INAPPROPRIATE(3), DUPLICATE(4), OTHER(5) }

/**
 * Files abuse reports against public content via the backend's moderation
 * endpoint (`POST /open/report`). Unauthenticated; the backend rate-limits
 * per device/IP, surfaced as [DataError.Network.RATE_LIMITED].
 */
interface ModerationRepository {
    /**
     * Submits a report.
     *
     * @param reason Optional free-text detail; trimmed, max 1000 chars.
     */
    suspend fun report(target: ReportTarget, targetId: String, category: ReportCategory, reason: String?): Result<Unit, DataError.Network>
}
