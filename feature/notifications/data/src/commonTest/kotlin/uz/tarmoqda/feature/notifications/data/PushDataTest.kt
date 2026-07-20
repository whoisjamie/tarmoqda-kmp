package uz.tarmoqda.feature.notifications.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.notifications.domain.PushToken
import kotlin.test.*

class PushDataTest {
    @Test fun `cancellation is never converted to unknown failure`() = runTest {
        val repository = repository { throw CancellationException("left screen") }
        assertFailsWith<CancellationException> { repository.register(PushToken("t", "android")) }
    }

    @Test fun `register PUTs to client me push with the wire contract`() = runTest {
        var request: HttpRequestData? = null
        val repository = repository { incoming -> request = incoming; respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertIs<Result.Success<Unit>>(repository.register(PushToken("fcm-abc", "android")))
        assertEquals(HttpMethod.Put, request?.method)
        assertEquals("/client/me/push", request?.url?.encodedPath)
    }

    @Test fun `rejects blank or oversized tokens and unknown platforms without a network call`() = runTest {
        var called = false
        val repository = repository { called = true; respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertEquals(DataError.Network.BAD_REQUEST, assertIs<Result.Failure<DataError.Network>>(repository.register(PushToken("", "android"))).error)
        assertEquals(DataError.Network.BAD_REQUEST, assertIs<Result.Failure<DataError.Network>>(repository.register(PushToken("t", "web"))).error)
        assertEquals(DataError.Network.BAD_REQUEST, assertIs<Result.Failure<DataError.Network>>(repository.register(PushToken("x".repeat(4097), "ios"))).error)
        assertFalse(called)
    }

    @Test fun `maps a not-found device to the corresponding error`() = runTest {
        val repository = repository { respond("{}", HttpStatusCode.NotFound, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertEquals(DataError.Network.NOT_FOUND, assertIs<Result.Failure<DataError.Network>>(repository.register(PushToken("t", "ios"))).error)
    }

    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) =
        KtorPushRegistrationRepository(HttpClient(MockEngine(handler)) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
}
