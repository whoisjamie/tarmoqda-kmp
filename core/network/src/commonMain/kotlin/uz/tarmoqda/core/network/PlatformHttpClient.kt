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

expect fun platformHttpClient(
    environment: ApiEnvironment = ApiEnvironment.Production,
    sessionStorage: SessionStorage? = null,
    invalidationBus: SessionInvalidationBus? = null,
): HttpClient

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
    if (sessionStorage != null) install(Auth) {
        bearer {
            loadTokens {
                sessionStorage.read()?.let { BearerTokens(it.accessToken, it.refreshToken) }
            }
            refreshTokens {
                val stored = sessionStorage.read() ?: return@refreshTokens null
                val response = client.post("refresh") {
                    markAsRefreshTokenRequest()
                    header(HttpHeaders.Authorization, "Bearer ${stored.refreshToken}")
                }
                when {
                    response.status == HttpStatusCode.Unauthorized ||
                        response.status == HttpStatusCode.Forbidden ||
                        response.status == HttpStatusCode.NotFound -> {
                        sessionStorage.clear()
                        invalidationBus?.notify(SessionInvalidationReason.REFRESH_REJECTED)
                        null
                    }
                    response.status.value !in 200..299 -> null
                    else -> {
                        val tokens = response.readRefreshTokens(stored.refreshToken)
                        if (tokens == null) {
                            sessionStorage.clear()
                            invalidationBus?.notify(SessionInvalidationReason.REFRESH_MALFORMED)
                            null
                        } else {
                            sessionStorage.write(StoredSession(tokens.accessToken, tokens.refreshToken ?: stored.refreshToken, stored.userId))
                            tokens
                        }
                    }
                }
            }
            sendWithoutRequest { request ->
                val path = request.url.toString().substringBefore('?')
                !path.contains("/open/") &&
                    !path.contains("/client/auth/") &&
                    !path.endsWith("/refresh") || path.endsWith("/client/auth/signout")
            }
        }
    }
}

private suspend fun HttpResponse.readRefreshTokens(previousRefresh: String): BearerTokens? {
    val root = body<JsonElement>() as? JsonObject ?: return null
    val data = root["data"] as? JsonObject ?: root
    val source = listOf("tokens", "session", "auth").firstNotNullOfOrNull { data[it] as? JsonObject } ?: data
    val access = source.firstString("accessToken", "access_token", "access", "token") ?: return null
    val refresh = source.firstString("refreshToken", "refresh_token", "refresh") ?: previousRefresh
    return BearerTokens(access, refresh)
}

private fun JsonObject.firstString(vararg keys: String): String? = keys.firstNotNullOfOrNull {
    this[it]?.jsonPrimitive?.content?.takeIf(String::isNotBlank)
}
