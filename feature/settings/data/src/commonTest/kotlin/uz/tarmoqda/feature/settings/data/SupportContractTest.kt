package uz.tarmoqda.feature.settings.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.content.TextContent
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.settings.domain.SupportError
import uz.tarmoqda.feature.settings.domain.SupportField
import kotlin.test.*

class SupportContractTest {
    @Test fun `inquiry posts trimmed fields to the public contact endpoint`() = runTest {
        var request: HttpRequestData? = null
        val repository = repository { request = it; respond("""{"ok":true}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertIs<Result.Success<Unit>>(repository.submitInquiry("  Ali  ", " ali@tarmoqda.uz ", "  App crashes on login  "))
        assertEquals(HttpMethod.Post, request?.method)
        assertEquals("/open/contact", request?.url?.encodedPath)
        val body = Json.parseToJsonElement((request?.body as TextContent).text).jsonObject
        assertEquals("Ali", body.getValue("name").jsonPrimitive.contentOrNull)
        assertEquals("ali@tarmoqda.uz", body.getValue("email").jsonPrimitive.contentOrNull)
        assertEquals("App crashes on login", body.getValue("text").jsonPrimitive.contentOrNull)
    }

    @Test fun `invalid input fails locally without a network call`() = runTest {
        var called = false
        val repository = repository { called = true; respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val error = assertIs<Result.Failure<SupportError>>(repository.submitInquiry("", "not-an-email", "")).error
        assertEquals(setOf(SupportField.NAME, SupportField.EMAIL, SupportField.TEXT), assertIs<SupportError.Validation>(error).fields)
        assertFalse(called)
    }

    @Test fun `rate limiting maps to a typed data error`() = runTest {
        val repository = repository { respond("{}", HttpStatusCode.TooManyRequests, headersOf(HttpHeaders.ContentType, "application/json")) }
        val error = assertIs<Result.Failure<SupportError>>(repository.submitInquiry("Ali", "ali@tarmoqda.uz", "Hi")).error
        assertEquals(DataError.Network.RATE_LIMITED, assertIs<SupportError.Data>(error).error)
    }

    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        KtorSupportRepository(HttpClient(MockEngine(handler)) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
}
