package uz.tarmoqda.feature.notifications.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.notifications.domain.NotificationPage
import kotlin.test.*

class NotificationsContractTest {
    @Test fun `cancellation is never converted to unknown failure`() = runTest { val repository = repository { throw CancellationException("left screen") }; assertFailsWith<CancellationException> { repository.list("u1", false, 1, 20) } }
    @Test fun `list passes pagination and deduplicates stable ids`() = runTest {
        var request: HttpRequestData? = null
        val repository = repository { incoming -> request = incoming; respond("""{"data":{"notifications":[{"_id":"n1","read":false},{"_id":"n1","read":true}],"pagination":{"page":2,"limit":20,"total":21,"pages":2}}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val page = assertIs<Result.Success<NotificationPage>>(repository.list("u1", true, 2, 20)).data
        assertEquals("/messaging/notifications", request?.url?.encodedPath)
        assertEquals("true", request?.url?.parameters?.get("unreadOnly"))
        assertEquals(1, page.data.items.size); assertFalse(page.data.hasMore)
    }
    @Test fun `successful lists reject one malformed record instead of returning partial data`() = runTest {
        val objectResult = repository { respond("""{"data":{"notifications":[{"_id":"n1"},{}]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }.list("u1", false, 1, 20)
        val arrayResult = repository { respond("""{"data":[{"_id":"n1"},{"_id":"not safe!"}]}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }.list("u1", false, 1, 20)

        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(objectResult).error)
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(arrayResult).error)
    }
    @Test fun `unknown successful envelope is malformed`() = runTest { assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository { respond("""{"data":{"value":[]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }.list("u1", false, 1, 20)).error) }
    @Test fun `mutation methods and paths match contract`() = runTest {
        val requests = mutableListOf<HttpRequestData>(); val repository = repository { requests += it; respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertIs<Result.Success<Unit>>(repository.markRead("u1", listOf("n1"))); assertIs<Result.Success<Unit>>(repository.delete("u1", "n1")); assertIs<Result.Success<Unit>>(repository.deleteMany("u1", listOf("n1", "n2", "n1")))
        assertEquals(listOf(HttpMethod.Put, HttpMethod.Delete, HttpMethod.Delete), requests.map { it.method }); assertEquals(listOf("/messaging/notifications/read", "/messaging/notifications/one", "/messaging/notifications/multiple"), requests.map { it.url.encodedPath })
    }
    @Test fun `deleteMany rejects empty and unsafe id lists without a network call`() = runTest {
        var called = false; val repository = repository { called = true; respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertEquals(DataError.Network.BAD_REQUEST, assertIs<Result.Failure<DataError.Network>>(repository.deleteMany("u1", emptyList())).error)
        assertEquals(DataError.Network.BAD_REQUEST, assertIs<Result.Failure<DataError.Network>>(repository.deleteMany("u1", listOf("ok", "not safe!"))).error)
        assertFalse(called)
    }
    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) = KtorNotificationsRepository(HttpClient(MockEngine(handler)) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
}
