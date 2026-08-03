package uz.tarmoqda.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.api.Send
import io.ktor.client.plugins.api.createClientPlugin
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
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
import uz.tarmoqda.core.security.DeviceIdStorage
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.core.security.SessionInvalidationReason
import uz.tarmoqda.core.security.SessionStorage
import uz.tarmoqda.core.security.StoredSession

private const val HTTP_LOG_TAG = "TarmoqdaHttp"
private const val AUTH_LOG_TAG = "TarmoqdaAuth"

/**
 * Raw header names the backend actually reads (see the backend's `docs/00-overview.md`,
 * "Authentication" / "Device ID"). There is no `Authorization: Bearer` support on this API —
 * sessions travel as raw JWTs in custom headers, and every request needs an explicit device id
 * or protected routes reject with `401 NO_DEVICE_ID` / `403 DEVICE_MISMATCH`.
 */
private const val HEADER_ACCESS = "access"
private const val HEADER_REFRESH = "refresh"
private const val HEADER_DEVICE_ID = "deviceid"
private const val HEADER_MOBILE = "mobile"

/**
 * Platform-specific factory function that constructs an instance of [HttpClient].
 *
 * Plugs in the appropriate native engine (OkHttp on Android, Darwin on iOS) and configures
 * the common interceptors and plugins via [configureTarmoqda].
 *
 * @param environment The active target environment (dev, staging, production) config.
 * @param sessionStorage Optional session storage engine to supply and refresh session credentials.
 * @param invalidationBus Optional bus for broadcasting session expiry events.
 * @param deviceIdStorage Optional device-id storage; the value is sent as the `deviceid` header
 *   the backend requires on every session-bound request.
 */
expect fun platformHttpClient(
    environment: ApiEnvironment = ApiEnvironment.Production,
    sessionStorage: SessionStorage? = null,
    invalidationBus: SessionInvalidationBus? = null,
    deviceIdStorage: DeviceIdStorage? = null,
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
    deviceIdStorage: DeviceIdStorage? = null,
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

                // Request a new access token using the stored refresh token. `mobile: 1` tells the
                // shared /refresh endpoint to answer with JSON tokens instead of Set-Cookie.
                val response = client.post("refresh") {
                    markAsRefreshTokenRequest()
                    header(HEADER_REFRESH, stored.refreshToken)
                    header(HEADER_MOBILE, "1")
                    deviceIdStorage?.deviceId()?.let { header(HEADER_DEVICE_ID, it) }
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

    // The Auth plugin above only knows how to speak standard `Authorization: Bearer`. This
    // backend never reads that header at all — it reads a raw token from a custom `access`
    // header (see HEADER_ACCESS doc comment above). Rather than reimplement Auth's single-flight
    // refresh/retry-on-401 orchestration from scratch, this translates the `Authorization` header
    // Auth already attached into the header the backend actually expects, and separately attaches
    // the device id every session-bound request needs. Installed after Auth so it observes
    // whatever Auth (preemptive attach, or a post-401 retry) already added to the request.
    install(rawAuthHeaderTranslationPlugin(deviceIdStorage))
}

/**
 * See the doc comment above this function's call site: translates Auth's `Authorization: Bearer`
 * header into the backend's real `access` header and attaches `deviceid`. Built with
 * [createClientPlugin] (rather than a raw `HttpSend` install) because [HttpSend]'s `intercept` is
 * only reachable via an already-constructed [HttpClient] (`client.plugin(HttpSend)`), which does
 * not exist yet inside [io.ktor.client.HttpClientConfig]; [Send] is Ktor's own public hook for
 * this exact situation — Auth itself is implemented the same way.
 */
private fun rawAuthHeaderTranslationPlugin(deviceIdStorage: DeviceIdStorage?) =
    createClientPlugin("TarmoqdaAuthHeaders") {
        on(Send) { request ->
            val authorization = request.headers[HttpHeaders.Authorization]
            if (authorization != null && authorization.startsWith("Bearer ")) {
                request.headers.remove(HttpHeaders.Authorization)
                // A retried request is a copy of the failed one (see Auth's executeWithNewToken),
                // which may already carry the stale access header this interceptor set the first
                // time around — remove it so the new value doesn't just get appended alongside it.
                request.headers.remove(HEADER_ACCESS)
                request.headers.append(HEADER_ACCESS, authorization.removePrefix("Bearer "))
            }
            deviceIdStorage?.deviceId()?.let { deviceId ->
                if (!request.headers.contains(HEADER_DEVICE_ID)) request.headers.append(HEADER_DEVICE_ID, deviceId)
            }
            proceed(request)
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
private val rawTokenHeaderPattern = Regex("(?i)^(access|refresh):\\s*\\S+", RegexOption.MULTILINE)

/** Redacts passwords, tokens, and auth headers from a raw Ktor log line before it is emitted. */
private fun sanitizeHttpLog(message: String): String = message
    .replace(sensitiveJsonFieldPattern) { "\"${it.groupValues[1]}\":\"***\"" }
    .replace(authorizationHeaderPattern, "Authorization: Bearer ***")
    .replace(rawTokenHeaderPattern) { "${it.groupValues[1]}: ***" }

