package uz.tarmoqda.core.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.auth.Auth
import io.ktor.client.plugins.auth.providers.BearerTokens
import io.ktor.client.plugins.auth.providers.bearer
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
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
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.core.security.SessionInvalidationReason
import uz.tarmoqda.core.security.SessionStorage
import uz.tarmoqda.core.security.StoredSession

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
    
    // Auth configuration (Token Refresh & Attachment)
    if (sessionStorage != null) install(Auth) {
        bearer {
            loadTokens {
                sessionStorage.read()?.let { BearerTokens(it.accessToken, it.refreshToken) }
            }
            refreshTokens {
                val stored = sessionStorage.read() ?: return@refreshTokens null
                
                // Request a new access token using the stored refresh token
                val response = client.post("refresh") {
                    markAsRefreshTokenRequest()
                    header(HttpHeaders.Authorization, "Bearer ${stored.refreshToken}")
                }
                
                when {
                    // Refresh token is no longer valid; force logout
                    response.status == HttpStatusCode.Unauthorized ||
                        response.status == HttpStatusCode.Forbidden ||
                        response.status == HttpStatusCode.NotFound -> {
                        sessionStorage.clear()
                        invalidationBus?.notify(SessionInvalidationReason.REFRESH_REJECTED)
                        null
                    }
                    response.status.value !in 200..299 -> null // Temporary network or server error
                    else -> {
                        val tokens = response.readRefreshTokens(stored.refreshToken)
                        if (tokens == null) {
                            // Invalid response payload from refresh endpoint
                            sessionStorage.clear()
                            invalidationBus?.notify(SessionInvalidationReason.REFRESH_MALFORMED)
                            null
                        } else {
                            // Save rotated tokens and return to retry the original request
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

