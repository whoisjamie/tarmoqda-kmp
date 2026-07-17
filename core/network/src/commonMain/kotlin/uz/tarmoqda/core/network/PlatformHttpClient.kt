package uz.tarmoqda.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.http.ContentType
import io.ktor.client.request.accept
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.statement.HttpResponse
import io.ktor.serialization.kotlinx.json.json
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonPrimitive
import uz.tarmoqda.core.common.AppLogger
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.core.security.SessionInvalidationReason
import uz.tarmoqda.core.security.SessionStorage
import uz.tarmoqda.core.security.StoredSession

private const val HTTP_LOG_TAG = "TarmoqdaHttp"
private const val AUTH_LOG_TAG = "TarmoqdaAuth"

/**
 * Platform-specific factory function that constructs an instance of [HttpClient].
 *
 * Plugs in the appropriate native engine (OkHttp on Android, Darwin on iOS) and configures
 * the common interceptors and plugins via [configureTarmoqda].
 *
 * @param environment The active target environment (dev, staging, production) config.
 * @param sessionStorage Optional session storage engine to supply and refresh OAuth bearer credentials.
 * @param invalidationBus Optional bus for broadcasting session expiry events.
 */
expect fun platformHttpClient(
    environment: ApiEnvironment = ApiEnvironment.Production,
    sessionStorage: SessionStorage? = null,
    invalidationBus: SessionInvalidationBus? = null,
): HttpClient

/**
 * Shared configuration applied to Ktor's [HttpClientConfig].
 *
 * Sets standard timeouts, JSON serialization policies, base URLs, and OAuth bearer token management.
 * Leverages Ktor's Auth plugin to automatically attach bearer headers to eligible outgoing requests
 * and transparently refresh expired tokens via the /refresh endpoint.
 */
fun io.ktor.client.HttpClientConfig<*>.configureTarmoqda(
    environment: ApiEnvironment,
    sessionStorage: SessionStorage? = null,
    invalidationBus: SessionInvalidationBus? = null,
) {
    expectSuccess = false
    defaultRequest {
        url(environment.baseUrl.trimEnd('/') + "/")
        accept(ContentType.Application.Json)
    }
    install(HttpTimeout) {
        connectTimeoutMillis = API_CONNECT_TIMEOUT_MILLIS
        requestTimeoutMillis = API_CONNECT_TIMEOUT_MILLIS
        socketTimeoutMillis = API_CONNECT_TIMEOUT_MILLIS
    }
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true; explicitNulls = false })
    }
    // Persists the `x-did` device-fingerprint cookie the backend sets on first contact and
    // echoes it back on every request — required for the signup OTP-verify -> create-account
    // correlation and "new device" detection (see docs/api/00-overview.md, "Device ID").
    install(HttpCookies)

    // Full request/response logging for diagnosing backend integration issues. Never enabled in
    // Production — bodies may contain passwords/tokens, so the logger redacts known-sensitive
    // fields before they ever reach Logcat/NSLog.
    if (environment != ApiEnvironment.Production) {
        install(Logging) {
            level = LogLevel.ALL
            logger = object : io.ktor.client.plugins.logging.Logger {
                override fun log(message: String) = AppLogger.d(HTTP_LOG_TAG, sanitizeHttpLog(message))
            }
        }
    }

    // Auth configuration (Token Refresh & Attachment)
    if (sessionStorage != null) install(Auth) {
        bearer {
            loadTokens {
                sessionStorage.read()?.let { BearerTokens(it.accessToken, it.refreshToken) }
            }
            refreshTokens {
                val stored = sessionStorage.read()
                if (stored == null) {
                    AppLogger.w(AUTH_LOG_TAG, "refreshTokens: no stored session, skipping refresh")
                    return@refreshTokens null
                }

                // Request a new access token using the stored refresh token
                val response = client.post("refresh") {
                    markAsRefreshTokenRequest()
                    header(HttpHeaders.Authorization, "Bearer ${stored.refreshToken}")
                }
                AppLogger.d(AUTH_LOG_TAG, "refreshTokens: POST /refresh -> ${response.status}")

                when {
                    // Refresh token is no longer valid; force logout
                    response.status == HttpStatusCode.Unauthorized ||
                        response.status == HttpStatusCode.Forbidden ||
                        response.status == HttpStatusCode.NotFound -> {
                        AppLogger.w(AUTH_LOG_TAG, "refreshTokens: refresh token rejected (${response.status}) -> forcing logout")
                        sessionStorage.clear()
                        invalidationBus?.notify(SessionInvalidationReason.REFRESH_REJECTED)
                        null
                    }
                    response.status.value !in 200..299 -> {
                        AppLogger.w(AUTH_LOG_TAG, "refreshTokens: transient failure (${response.status}), session kept, request will fail")
                        null // Temporary network or server error
                    }
                    else -> {
                        val tokens = response.readRefreshTokens(stored.refreshToken)
                        if (tokens == null) {
                            // Invalid response payload from refresh endpoint
                            AppLogger.e(AUTH_LOG_TAG, "refreshTokens: 2xx response but no parseable accessToken/refreshToken -> forcing logout")
                            sessionStorage.clear()
                            invalidationBus?.notify(SessionInvalidationReason.REFRESH_MALFORMED)
                            null
                        } else {
                            // Save rotated tokens and return to retry the original request
                            AppLogger.d(AUTH_LOG_TAG, "refreshTokens: rotated tokens saved")
                            sessionStorage.write(StoredSession(tokens.accessToken, tokens.refreshToken ?: stored.refreshToken, stored.userId))
                            tokens
                        }
                    }
                }
            }
            sendWithoutRequest { request ->
                val path = request.url.toString().substringBefore('?')
                // Exclude public endpoints from requiring active authorization headers
                !path.contains("/open/") &&
                    !path.contains("/client/auth/") &&
                    !path.endsWith("/refresh") || path.endsWith("/client/auth/signout")
            }
        }
    }
}

/**
 * Parses the refresh response payload and extracts new Access and Refresh tokens.
 * Handles variations in API envelope structure.
 */
private suspend fun HttpResponse.readRefreshTokens(previousRefresh: String): BearerTokens? {
    val data = body<JsonElement>().unwrapEnvelope() ?: return null
    val source = data.preferredTokenSource()
    val access = source.firstString("accessToken", "access_token", "access", "token") ?: return null
    val refresh = source.firstString("refreshToken", "refresh_token", "refresh") ?: previousRefresh
    return BearerTokens(access, refresh)
}

/**
 * Unwraps a common `{ "data": ... }` API envelope, falling back to the element itself when absent.
 */
fun JsonElement.unwrapEnvelope(): JsonObject? = (this as? JsonObject)?.let { it["data"] as? JsonObject ?: it }

/**
 * Prefers a nested `tokens`/`session`/`auth` object when present, falling back to this object.
 */
fun JsonObject.preferredTokenSource(): JsonObject =
    listOf("tokens", "session", "auth").firstNotNullOfOrNull { this[it] as? JsonObject } ?: this

/** Looks up the first present, non-blank string value among [keys] in a JSON object. */
fun JsonObject.firstString(vararg keys: String): String? = keys.firstNotNullOfOrNull {
    this[it]?.jsonPrimitive?.content?.takeIf(String::isNotBlank)
}

/** Extracts the `error` message from a `{ ok: false, error: "..." }` envelope, if present. */
fun JsonElement.errorMessage(): String? = (this as? JsonObject)?.firstString("error", "message")

private val sensitiveJsonFieldPattern = Regex(
    "\"(password|psd|accessToken|refreshToken|access_token|refresh_token|token)\"\\s*:\\s*\"[^\"]*\"",
    RegexOption.IGNORE_CASE,
)
private val authorizationHeaderPattern = Regex("(?i)Authorization:\\s*Bearer\\s+\\S+")

/** Redacts passwords, tokens, and bearer headers from a raw Ktor log line before it is emitted. */
private fun sanitizeHttpLog(message: String): String = message
    .replace(sensitiveJsonFieldPattern) { "\"${it.groupValues[1]}\":\"***\"" }
    .replace(authorizationHeaderPattern, "Authorization: Bearer ***")

