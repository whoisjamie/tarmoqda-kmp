package uz.tarmoqda.feature.auth.data

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.post
import io.ktor.client.request.get
import io.ktor.client.request.setBody
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import kotlinx.io.IOException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonElement
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.network.errorMessage
import uz.tarmoqda.feature.auth.domain.AuthError
import uz.tarmoqda.feature.auth.domain.AuthSession
import uz.tarmoqda.feature.auth.domain.AccountDetails
import uz.tarmoqda.feature.auth.domain.SignInCredentials

interface AuthRemoteDataSource {
    suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError>
    suspend fun requestSignupOtp(phone: String): Result<Unit, AuthError>
    suspend fun verifySignupOtp(phone: String, otp: String): Result<Unit, AuthError>
    suspend fun resendSignupOtp(phone: String): Result<Unit, AuthError>
    suspend fun isUsernameAvailable(username: String): Result<Boolean, AuthError>
    suspend fun isPhoneAvailable(phone: String): Result<Boolean, AuthError>
    suspend fun createAccount(details: AccountDetails): Result<AuthSession?, AuthError>
    suspend fun requestPasswordReset(phone: String): Result<Unit, AuthError>
    suspend fun verifyPasswordResetOtp(phone: String, otp: String): Result<Unit, AuthError>
    suspend fun resetPassword(phone: String, password: String): Result<Unit, AuthError>
    suspend fun signOut(accessToken: String?): Result<Unit, AuthError>
}

class KtorAuthRemoteDataSource(private val client: HttpClient) : AuthRemoteDataSource {
    override suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError> = request {
        val response = client.post("client/auth/mobile/signin") {
            contentType(ContentType.Application.Json)
            setBody(SignInRequestDto(credentials.phone.normalizedPhone(), credentials.password))
        }
        when (response.status) {
            HttpStatusCode.OK, HttpStatusCode.Created -> {
                val tokens = AuthTokensDto.fromApi(response.body<JsonElement>())
                    ?: return@request Result.Failure(AuthError.Server)
                Result.Success(tokens.toDomain())
            }
            HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized, HttpStatusCode.NotFound -> Result.Failure(AuthError.InvalidCredentials)
            HttpStatusCode.TooManyRequests -> Result.Failure(AuthError.RateLimited)
            else -> Result.Failure(AuthError.Server)
        }
    }

    override suspend fun requestSignupOtp(phone: String): Result<Unit, AuthError> = request {
        val response = client.post("client/auth/signup/otp") {
            contentType(ContentType.Application.Json)
            setBody(PhoneRequestDto(phone.normalizedPhone()))
        }
        response.toOtpResult(conflict = AuthError.PhoneAlreadyRegistered)
    }

    override suspend fun verifySignupOtp(phone: String, otp: String): Result<Unit, AuthError> = request {
        val response = client.post("client/auth/otp/verify") {
            contentType(ContentType.Application.Json)
            setBody(OtpRequestDto(phone.normalizedPhone(), otp))
        }
        response.toVerifyOtpResult()
    }

    override suspend fun resendSignupOtp(phone: String): Result<Unit, AuthError> = request {
        val response = client.post("client/auth/resend-otp") {
            contentType(ContentType.Application.Json)
            setBody(PhoneRequestDto(phone.normalizedPhone()))
        }
        response.toOtpResult(conflict = AuthError.Server)
    }

    override suspend fun isUsernameAvailable(username: String): Result<Boolean, AuthError> = request {
        val response = client.get("client/auth/check/username/$username")
        when (response.status) {
            HttpStatusCode.OK -> Result.Success(true)
            HttpStatusCode.BadRequest, HttpStatusCode.Conflict -> Result.Success(false)
            HttpStatusCode.TooManyRequests -> Result.Failure(AuthError.RateLimited)
            else -> Result.Failure(AuthError.Server)
        }
    }

    override suspend fun isPhoneAvailable(phone: String): Result<Boolean, AuthError> = request {
        val response = client.get("client/auth/check/phone/${phone.normalizedPhone()}")
        when (response.status) {
            HttpStatusCode.OK -> Result.Success(true)
            HttpStatusCode.BadRequest, HttpStatusCode.Conflict -> Result.Success(false)
            HttpStatusCode.TooManyRequests -> Result.Failure(AuthError.RateLimited)
            else -> Result.Failure(AuthError.Server)
        }
    }

    override suspend fun createAccount(details: AccountDetails): Result<AuthSession?, AuthError> = request {
        val response = client.post("client/auth/mobile/signup/create") {
            contentType(ContentType.Application.Json)
            setBody(CreateAccountRequestDto(details.firstName, details.lastName, details.phone.normalizedPhone(), details.username, details.password))
        }
        when (response.status) {
            HttpStatusCode.OK, HttpStatusCode.Created -> Result.Success(AuthTokensDto.fromApi(response.body<JsonElement>())?.toDomain())
            HttpStatusCode.TooManyRequests -> Result.Failure(AuthError.RateLimited)
            // The backend always reports validation failures (taken username, unverified phone, etc.)
            // as 400 with a message — it never sends 409. Classify by the message instead of a status code.
            HttpStatusCode.BadRequest, HttpStatusCode.Conflict, HttpStatusCode.UnprocessableEntity -> {
                val message = response.body<JsonElement>().errorMessage().orEmpty().lowercase()
                when {
                    "username" in message -> Result.Failure(AuthError.UsernameTaken)
                    "phone" in message -> Result.Failure(AuthError.PhoneAlreadyRegistered)
                    else -> Result.Failure(AuthError.Server)
                }
            }
            else -> Result.Failure(AuthError.Server)
        }
    }

    override suspend fun requestPasswordReset(phone: String): Result<Unit, AuthError> = request {
        val response = client.post("client/auth/mobile/forgot/otp") {
            contentType(ContentType.Application.Json)
            setBody(PhoneRequestDto(phone.normalizedPhone()))
        }
        response.toResetResult()
    }

    override suspend fun verifyPasswordResetOtp(phone: String, otp: String): Result<Unit, AuthError> = request {
        val response = client.post("client/auth/mobile/forgot/verify") {
            contentType(ContentType.Application.Json)
            setBody(OtpRequestDto(phone.normalizedPhone(), otp))
        }
        response.toVerifyOtpResult()
    }

    override suspend fun resetPassword(phone: String, password: String): Result<Unit, AuthError> = request {
        val response = client.post("client/auth/mobile/forgot/reset") {
            contentType(ContentType.Application.Json)
            setBody(ResetPasswordRequestDto(phone.normalizedPhone(), password))
        }
        response.toResetResult()
    }

    override suspend fun signOut(accessToken: String?): Result<Unit, AuthError> = request {
        val response = client.post("client/auth/signout") {
            // Raw header, not Authorization: Bearer — see core/network's PlatformHttpClient for why.
            accessToken?.takeIf(String::isNotBlank)?.let { header("access", it) }
        }
        if (response.status.value in 200..299 || response.status == HttpStatusCode.Unauthorized) {
            Result.Success(Unit)
        } else {
            Result.Failure(AuthError.Server)
        }
    }
}

private fun io.ktor.client.statement.HttpResponse.toOtpResult(conflict: AuthError): Result<Unit, AuthError> = when (status) {
    HttpStatusCode.OK, HttpStatusCode.Created, HttpStatusCode.NoContent -> Result.Success(Unit)
    HttpStatusCode.Conflict, HttpStatusCode.BadRequest -> Result.Failure(conflict)
    HttpStatusCode.TooManyRequests -> Result.Failure(AuthError.RateLimited)
    else -> Result.Failure(AuthError.Server)
}

private fun io.ktor.client.statement.HttpResponse.toVerifyOtpResult(): Result<Unit, AuthError> = when (status) {
    HttpStatusCode.OK, HttpStatusCode.Created, HttpStatusCode.NoContent -> Result.Success(Unit)
    HttpStatusCode.Gone -> Result.Failure(AuthError.ExpiredOtp)
    HttpStatusCode.BadRequest, HttpStatusCode.Unauthorized, HttpStatusCode.UnprocessableEntity -> Result.Failure(AuthError.InvalidOtp)
    HttpStatusCode.TooManyRequests -> Result.Failure(AuthError.RateLimited)
    else -> Result.Failure(AuthError.Server)
}

/**
 * Strips formatting and the "998" Uzbek country code, leaving the bare 9-digit local number.
 * Verified live against the production backend: OTP request/verify/resend and sign-in all
 * resolve correctly on the 9-digit form. The API docs show a 998-prefixed example, but that
 * does not match observed behavior — trust the live contract over the docs here.
 */
private fun String.normalizedPhone(): String = filter(Char::isDigit).removePrefix("998")

private fun io.ktor.client.statement.HttpResponse.toResetResult(): Result<Unit, AuthError> = when (status) {
    HttpStatusCode.OK, HttpStatusCode.Created, HttpStatusCode.NoContent -> Result.Success(Unit)
    HttpStatusCode.TooManyRequests -> Result.Failure(AuthError.RateLimited)
    HttpStatusCode.BadRequest, HttpStatusCode.NotFound -> Result.Failure(AuthError.InvalidCredentials)
    else -> Result.Failure(AuthError.Server)
}

private suspend inline fun <T> request(block: () -> Result<T, AuthError>): Result<T, AuthError> = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: HttpRequestTimeoutException) {
    Result.Failure(AuthError.Offline)
} catch (_: IOException) {
    Result.Failure(AuthError.Offline)
} catch (_: SerializationException) {
    Result.Failure(AuthError.Server)
} catch (_: Exception) {
    Result.Failure(AuthError.Unknown)
}
