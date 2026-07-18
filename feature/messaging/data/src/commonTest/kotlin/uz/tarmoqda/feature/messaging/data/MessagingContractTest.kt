package uz.tarmoqda.feature.messaging.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.*
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpRequestData
import io.ktor.client.request.HttpResponseData
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import uz.tarmoqda.core.common.*
import uz.tarmoqda.feature.messaging.domain.*
import kotlin.test.*

class MessagingContractTest {
    @Test fun `conversation list unwraps sorts and deduplicates`() = runTest {
        var request: HttpRequestData? = null
        val repository = repository { request = it; respond("""{"data":{"conversations":[{"_id":"c1","title":"First","lastMessage":{"_id":"m1","text":"Old","sentAt":1000}},{"_id":"c2","title":"Second","lastMessage":{"_id":"m2","text":"New","sentAt":2000}},{"_id":"c1","title":"Duplicate"}]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val result = assertIs<Result.Success<ConversationSnapshot>>(repository.conversations("u1"))
        assertEquals("/messaging/list", request?.url?.encodedPath); assertEquals(listOf("c2", "c1"), result.data.items.map { it.id })
    }
    @Test fun `send read and archive use verified paths`() = runTest {
        val requests = mutableListOf<HttpRequestData>(); val repository = repository { request -> requests += request; val body = if (request.url.encodedPath.contains("/send/")) """{"data":{"message":{"_id":"m1","text":"Hello","sentAt":1000}}}""" else "{}"; respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertIs<Result.Success<Message>>(repository.send("u1", "c1", " Hello ")); assertIs<Result.Success<Unit>>(repository.markRead("u1", "c1")); assertIs<Result.Success<Unit>>(repository.toggleArchive("u1", "c1"))
        assertEquals(listOf(HttpMethod.Post, HttpMethod.Put, HttpMethod.Put), requests.map { it.method }); assertEquals(listOf("/messaging/send/c1", "/messaging/read/c1", "/messaging/archive/c1"), requests.map { it.url.encodedPath })
    }
    @Test fun `unread count muted and archived are read from the current user's participant entry and top-level status`() = runTest {
        val repository = repository {
            respond(
                """{"data":{"conversations":[{"_id":"c1","title":"Mine","status":"archived","participants":[{"userId":"u1","unreadCount":3,"muted":true},{"userId":"other","unreadCount":9}]}]}}""",
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val conversation = assertIs<Result.Success<ConversationSnapshot>>(repository.conversations("u1")).data.items.single()
        assertEquals(3, conversation.unreadCount) // must read the requesting user's own entry, not another participant's
        assertTrue(conversation.muted)
        assertTrue(conversation.archived) // backend has no top-level "archived" field, only status
    }

    @Test fun `unreadMessagesCount hits the lightweight combined polling endpoint and excludes archived conversations`() = runTest {
        var request: HttpRequestData? = null
        val repository = repository {
            request = it
            respond(
                """{"data":{"conversations":[{"_id":"c1","status":"active","participants":[{"userId":"u1","unreadCount":2}]},{"_id":"c2","status":"archived","participants":[{"userId":"u1","unreadCount":5}]}],"notifications":[]}}""",
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val count = assertIs<Result.Success<Int>>(repository.unreadMessagesCount("u1")).data
        assertEquals("/messaging", request?.url?.encodedPath)
        assertEquals(2, count) // archived conversation's unread count must not contribute
    }

    @Test fun `unknown successful list and unacknowledged send are malformed`() = runTest {
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository { respond("""{"data":{"items":[]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }.conversations("u1")).error)
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository { respond("""{"data":{"message":{"text":"No id"}}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }.send("u1", "c1", "Hello")).error)
    }
    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) = KtorMessagingRepository(HttpClient(MockEngine(handler)) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
}
