package uz.tarmoqda.feature.notifications.data

import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.delete
import io.ktor.client.request.put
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
import uz.tarmoqda.feature.notifications.domain.PushRegistrationRepository
import uz.tarmoqda.feature.notifications.domain.PushToken

@Serializable private data class PushTokenBody(val token: String, val platform: String)

/** Registers the device push token via `PUT /client/me/push` (backend PR #3 contract). */
class KtorPushRegistrationRepository(private val client: HttpClient) : PushRegistrationRepository {
    override suspend fun register(token: PushToken): Result<Unit, DataError.Network> = try {
        if (token.token.isBlank() || token.token.length > 4096 || token.platform !in setOf("android", "ios")) {
            Result.Failure(DataError.Network.BAD_REQUEST)
        } else {
            val response = client.put("client/me/push") {
                contentType(ContentType.Application.Json)
                setBody(PushTokenBody(token.token, token.platform))
            }
            if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
        }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: HttpRequestTimeoutException) {
        Result.Failure(DataError.Network.TIMEOUT)
    } catch (_: IOException) {
        Result.Failure(DataError.Network.OFFLINE)
    } catch (_: Throwable) {
        Result.Failure(DataError.Network.UNKNOWN)
    }

    override suspend fun unregister(): Result<Unit, DataError.Network> = try {
        val response = client.delete("client/me/push")
        if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: HttpRequestTimeoutException) {
        Result.Failure(DataError.Network.TIMEOUT)
    } catch (_: IOException) {
        Result.Failure(DataError.Network.OFFLINE)
    } catch (_: Throwable) {
        Result.Failure(DataError.Network.UNKNOWN)
    }
}

private fun HttpResponse.error() = when (status.value) {
    400 -> DataError.Network.BAD_REQUEST
    401 -> DataError.Network.UNAUTHORIZED
    403 -> DataError.Network.FORBIDDEN
    404 -> DataError.Network.NOT_FOUND
    429 -> DataError.Network.RATE_LIMITED
    in 500..599 -> DataError.Network.SERVER
    else -> DataError.Network.UNKNOWN
}
