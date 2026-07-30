package uz.tarmoqda.feature.settings.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.network.unwrapEnvelope
import uz.tarmoqda.feature.settings.domain.AccountField
import uz.tarmoqda.feature.settings.domain.AccountMutationError
import uz.tarmoqda.feature.settings.domain.AccountProfile
import uz.tarmoqda.feature.settings.domain.AccountRepository
import uz.tarmoqda.feature.settings.domain.NotificationPreferences

@Serializable
private data class NotificationsDto(
    val push: Boolean? = null,
    val email: Boolean? = null,
    val sms: Boolean? = null,
    val messages: Boolean? = null,
    val applicationUpdates: Boolean? = null,
    val interviews: Boolean? = null,
)

@Serializable
private data class SettingsDto(
    val lang: String? = null,
    val theme: String? = null,
    val notifications: NotificationsDto? = null,
)

@Serializable
private data class ClientMeDto(
    val email: String? = null,
    val settings: SettingsDto? = null,
)

private val emailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$")

/**
 * Account identity/notification-preference toggles, fetched fresh on every call rather than
 * cached offline. Unlike resume/jobs/messaging data, these are rarely read and rarely changed,
 * and only meaningful while online — an offline-first Room cache would add complexity for no
 * real UX gain here.
 */
class KtorAccountRepository(private val client: HttpClient) : AccountRepository {

    override suspend fun fetch(): Result<AccountProfile, DataError.Network> = request {
        val response = client.get("client/me")
        if (!response.status.isSuccess()) return@request Result.Failure(response.error())
        val data = response.body<JsonElement>().unwrapEnvelope()
            ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        val dto = runCatching { json.decodeFromJsonElement(ClientMeDto.serializer(), data) }.getOrNull()
            ?: return@request Result.Failure(DataError.Network.SERIALIZATION)
        Result.Success(dto.toDomain())
    }

    override suspend fun update(profile: AccountProfile): EmptyResult<AccountMutationError> {
        val email = profile.email
        if (email != null && !emailPattern.matches(email)) {
            return Result.Failure(AccountMutationError.Validation(setOf(AccountField.EMAIL)))
        }
        return when (val result = request<Unit> {
            val response = client.put("client/me") {
                contentType(ContentType.Application.Json)
                setBody(profile.toRequestDto())
            }
            if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
        }) {
            is Result.Failure -> Result.Failure(AccountMutationError.Data(result.error))
            is Result.Success -> Result.Success(Unit)
        }
    }

    override suspend fun delete(): EmptyResult<DataError.Network> = request {
        val response = client.delete("client/me")
        if (response.status.isSuccess()) Result.Success(Unit) else Result.Failure(response.error())
    }

    private suspend fun <T> request(block: suspend () -> Result<T, DataError.Network>): Result<T, DataError.Network> = try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (_: HttpRequestTimeoutException) {
        Result.Failure(DataError.Network.TIMEOUT)
    } catch (_: IOException) {
        Result.Failure(DataError.Network.OFFLINE)
    } catch (_: SerializationException) {
        Result.Failure(DataError.Network.SERIALIZATION)
    } catch (_: Exception) {
        Result.Failure(DataError.Network.UNKNOWN)
    }

    private companion object {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
    }
}

private fun HttpResponse.error() = when (status.value) {
    400, 422 -> DataError.Network.BAD_REQUEST
    401 -> DataError.Network.UNAUTHORIZED
    403 -> DataError.Network.FORBIDDEN
    404 -> DataError.Network.NOT_FOUND
    429 -> DataError.Network.RATE_LIMITED
    in 500..599 -> DataError.Network.SERVER
    else -> DataError.Network.UNKNOWN
}

private fun ClientMeDto.toDomain() = AccountProfile(
    email = email,
    notificationPreferences = settings?.notifications?.toDomain() ?: NotificationPreferences(),
    backendLanguageCode = settings?.lang,
    backendThemeMode = settings?.theme,
)

private fun NotificationsDto.toDomain() = NotificationPreferences(
    push = push ?: true,
    email = email ?: true,
    sms = sms ?: true,
    messages = messages ?: true,
    applicationUpdates = applicationUpdates ?: true,
    interviews = interviews ?: true,
)

private fun AccountProfile.toRequestDto() = ClientMeDto(
    email = email,
    settings = SettingsDto(
        lang = backendLanguageCode,
        theme = backendThemeMode,
        notifications = NotificationsDto(
            push = notificationPreferences.push,
            email = notificationPreferences.email,
            sms = notificationPreferences.sms,
            messages = notificationPreferences.messages,
            applicationUpdates = notificationPreferences.applicationUpdates,
            interviews = notificationPreferences.interviews,
        ),
    ),
)
