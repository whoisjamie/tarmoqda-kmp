package uz.tarmoqda.feature.settings.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.settings.domain.AccountMutationError
import uz.tarmoqda.feature.settings.domain.AccountProfile
import uz.tarmoqda.feature.settings.domain.NotificationPreferences

class AccountRepositoryContractTest {

    @Test
    fun fetchMapsDocumentedFieldsAndDefaultsMissingNotifications() = runTest {
        val body = """{"ok":true,"data":{"email":"ali@example.com","settings":{"lang":"uz","theme":"dark","notifications":{"push":false}}}}"""
        val repository = repository(HttpStatusCode.OK, body)
        val account = assertIs<Result.Success<AccountProfile>>(repository.fetch()).data

        assertEquals("ali@example.com", account.email)
        assertEquals(false, account.notificationPreferences.push)
        assertEquals(true, account.notificationPreferences.sms) // undocumented field defaults true, matching backend schema default
        assertEquals("uz", account.backendLanguageCode)
        assertEquals("dark", account.backendThemeMode)
    }

    @Test
    fun fetchUnauthorizedIsTypedFailure() = runTest {
        val result = repository(HttpStatusCode.Unauthorized, "").fetch()
        assertEquals(DataError.Network.UNAUTHORIZED, assertIs<Result.Failure<*>>(result).error)
    }

    @Test
    fun updateRoundTripsPreservedLanguageAndThemeAlongsideTheChangedField() = runTest {
        var capturedBody: String? = null
        val engine = MockEngine { request ->
            assertEquals(HttpMethod.Put, request.method)
            assertEquals("/client/me", request.url.encodedPath)
            capturedBody = (request.body as? TextContent)?.text
            respond("""{"ok":true}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }
        val repository = KtorAccountRepository(HttpClient(engine) { install(ContentNegotiation) { json(Json { explicitNulls = false }) } })

        val profile = AccountProfile(
            email = "new@example.com",
            notificationPreferences = NotificationPreferences(push = false),
            backendLanguageCode = "ru",
            backendThemeMode = "light",
        )
        val result = repository.update(profile)

        assertIs<Result.Success<Unit>>(result)
        val json = requireNotNull(capturedBody)
        assertTrue(json.contains("\"email\":\"new@example.com\""))
        assertTrue(json.contains("\"lang\":\"ru\""))
        assertTrue(json.contains("\"theme\":\"light\""))
        assertTrue(json.contains("\"push\":false"))
    }

    @Test
    fun updateRejectsMalformedEmailWithoutMakingARequest() = runTest {
        val engine = MockEngine { error("update() must not call the network for a locally invalid email") }
        val repository = KtorAccountRepository(HttpClient(engine) { install(ContentNegotiation) { json(Json { explicitNulls = false }) } })

        val result = repository.update(AccountProfile(email = "not-an-email", notificationPreferences = NotificationPreferences()))

        val failure = assertIs<Result.Failure<AccountMutationError>>(result)
        assertIs<AccountMutationError.Validation>(failure.error)
    }

    private fun repository(status: HttpStatusCode, body: String): KtorAccountRepository {
        val engine = MockEngine { request ->
            assertEquals("/client/me", request.url.encodedPath)
            respond(body, status, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
        }
        val client = HttpClient(engine) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } }
        return KtorAccountRepository(client)
    }
}
