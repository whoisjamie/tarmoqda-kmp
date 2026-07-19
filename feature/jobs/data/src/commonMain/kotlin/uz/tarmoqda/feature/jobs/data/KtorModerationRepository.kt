package uz.tarmoqda.feature.jobs.data

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.jobs.domain.ModerationRepository
import uz.tarmoqda.feature.jobs.domain.ReportCategory
import uz.tarmoqda.feature.jobs.domain.ReportTarget

@Serializable private data class ReportBody(val targetId: String, val targetType: Int, val category: Int, val reason: String? = null)

/**
 * [ModerationRepository] backed by the backend's public moderation endpoint.
 *
 * Fire-and-forget by design: reports are not cached or queued offline — a
 * failed submission is surfaced to the user for an explicit retry instead of
 * silently re-reporting later.
 */
class KtorModerationRepository(private val client: HttpClient) : ModerationRepository {
    override suspend fun report(target: ReportTarget, targetId: String, category: ReportCategory, reason: String?): Result<Unit, DataError.Network> = request {
        if (!targetId.isSafeReportId()) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val normalized = reason?.trim()?.takeIf(String::isNotEmpty)
        if (normalized != null && normalized.length > 1_000) return@request Result.Failure(DataError.Network.BAD_REQUEST)
        val response = client.post("open/report") {
            contentType(ContentType.Application.Json)
            setBody(ReportBody(targetId, target.code, category.code, normalized))
        }
        if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
    }

    private suspend fun <T> request(block: suspend () -> Result<T, DataError.Network>) = try { block() } catch (cancelled: CancellationException) { throw cancelled } catch (_: HttpRequestTimeoutException) { Result.Failure(DataError.Network.TIMEOUT) } catch (_: IOException) { Result.Failure(DataError.Network.OFFLINE) } catch (_: kotlinx.serialization.SerializationException) { Result.Failure(DataError.Network.SERIALIZATION) } catch (_: Throwable) { Result.Failure(DataError.Network.UNKNOWN) }
}

private fun HttpResponse.error() = when (status.value) { 400 -> DataError.Network.BAD_REQUEST; 401 -> DataError.Network.UNAUTHORIZED; 403 -> DataError.Network.FORBIDDEN; 404 -> DataError.Network.NOT_FOUND; 409 -> DataError.Network.CONFLICT; 429 -> DataError.Network.RATE_LIMITED; in 500..599 -> DataError.Network.SERVER; else -> DataError.Network.UNKNOWN }
private fun String.isSafeReportId() = length in 1..128 && all { it.isLetterOrDigit() || it == '-' || it == '_' }
