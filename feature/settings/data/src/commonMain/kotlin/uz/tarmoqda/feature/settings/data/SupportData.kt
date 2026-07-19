package uz.tarmoqda.feature.settings.data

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
import kotlinx.serialization.SerializationException
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.settings.domain.SupportError
import uz.tarmoqda.feature.settings.domain.SupportField
import uz.tarmoqda.feature.settings.domain.SupportRepository

@Serializable private data class InquiryBody(val name: String, val email: String, val text: String)

private val inquiryEmailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

/**
 * [SupportRepository] backed by the backend's public contact endpoint.
 *
 * Validates locally before any network call so obviously invalid input never
 * consumes the endpoint's per-device rate-limit budget.
 */
class KtorSupportRepository(private val client: HttpClient) : SupportRepository {
    override suspend fun submitInquiry(name: String, email: String, text: String): EmptyResult<SupportError> {
        val trimmedName = name.trim()
        val trimmedEmail = email.trim()
        val trimmedText = text.trim()
        val invalid = buildSet {
            if (trimmedName.isEmpty() || trimmedName.length > 100) add(SupportField.NAME)
            if (!inquiryEmailPattern.matches(trimmedEmail)) add(SupportField.EMAIL)
            if (trimmedText.isEmpty() || trimmedText.length > 3_000) add(SupportField.TEXT)
        }
        if (invalid.isNotEmpty()) return Result.Failure(SupportError.Validation(invalid))
        return try {
            val response = client.post("open/contact") {
                contentType(ContentType.Application.Json)
                setBody(InquiryBody(trimmedName, trimmedEmail, trimmedText))
            }
            if (response.status.isSuccess()) Result.Success(Unit)
            else Result.Failure(SupportError.Data(response.error()))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: HttpRequestTimeoutException) {
            Result.Failure(SupportError.Data(DataError.Network.TIMEOUT))
        } catch (_: IOException) {
            Result.Failure(SupportError.Data(DataError.Network.OFFLINE))
        } catch (_: SerializationException) {
            Result.Failure(SupportError.Data(DataError.Network.SERIALIZATION))
        } catch (_: Throwable) {
            Result.Failure(SupportError.Data(DataError.Network.UNKNOWN))
        }
    }
}

private fun HttpResponse.error() = when (status.value) { 400 -> DataError.Network.BAD_REQUEST; 401 -> DataError.Network.UNAUTHORIZED; 403 -> DataError.Network.FORBIDDEN; 404 -> DataError.Network.NOT_FOUND; 409 -> DataError.Network.CONFLICT; 429 -> DataError.Network.RATE_LIMITED; in 500..599 -> DataError.Network.SERVER; else -> DataError.Network.UNKNOWN }
