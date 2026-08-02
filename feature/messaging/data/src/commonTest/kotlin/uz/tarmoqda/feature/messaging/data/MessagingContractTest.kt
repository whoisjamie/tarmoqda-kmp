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
        val repository = repository { request = it; respond("""{"data":{"conversations":[{"_id":"c1","title":"First","lastMessage":{"_id":"m1","text":"Old","createdAt":1000}},{"_id":"c2","title":"Second","lastMessage":{"_id":"m2","text":"New","createdAt":2000}},{"_id":"c1","title":"Duplicate"}]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        val result = assertIs<Result.Success<ConversationSnapshot>>(repository.conversations("u1"))
        assertEquals("/messaging/list", request?.url?.encodedPath); assertEquals(listOf("c2", "c1"), result.data.items.map { it.id })
    }
    @Test fun `send read archive and mute use verified paths`() = runTest {
        val requests = mutableListOf<HttpRequestData>(); val repository = repository { request -> requests += request; val body = if (request.url.encodedPath.contains("/send/")) """{"data":{"message":{"_id":"m1","text":"Hello","createdAt":1000}}}""" else "{}"; respond(body, HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertIs<Result.Success<Message>>(repository.send("u1", "c1", " Hello ")); assertIs<Result.Success<Unit>>(repository.markRead("u1", "c1")); assertIs<Result.Success<Unit>>(repository.toggleArchive("u1", "c1")); assertIs<Result.Success<Unit>>(repository.toggleMute("u1", "c1"))
        assertEquals(listOf(HttpMethod.Post, HttpMethod.Put, HttpMethod.Put, HttpMethod.Put), requests.map { it.method }); assertEquals(listOf("/messaging/send/c1", "/messaging/read/c1", "/messaging/archive/c1", "/messaging/mute/c1"), requests.map { it.url.encodedPath })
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

    @Test fun `unreadCounts reads both badges from one polling call and excludes archived and muted conversations`() = runTest {
        val requests = mutableListOf<HttpRequestData>()
        val repository = repository {
            requests += it
            respond(
                """{"data":{"conversations":[{"_id":"c1","status":"active","participants":[{"userId":"u1","unreadCount":2}]},{"_id":"c2","status":"archived","participants":[{"userId":"u1","unreadCount":5}]},{"_id":"c3","status":"active","participants":[{"userId":"u1","unreadCount":7,"muted":true}]}],"notifications":[{"_id":"n1"},{"_id":"n2"},{"_id":"n3"}]}}""",
                HttpStatusCode.OK,
                headersOf(HttpHeaders.ContentType, "application/json"),
            )
        }
        val counts = assertIs<Result.Success<UnreadCounts>>(repository.unreadCounts("u1")).data
        assertEquals(listOf("/messaging"), requests.map { it.url.encodedPath }) // both badges, one request
        assertEquals(2, counts.messages) // archived and muted conversations must not contribute
        assertEquals(3, counts.notifications)
    }

    @Test fun `unreadCounts without a notifications array is malformed`() = runTest {
        val repository = repository {
            respond("""{"data":{"conversations":[]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository.unreadCounts("u1")).error)
    }

    @Test fun `successful conversation list rejects one malformed record instead of returning partial data`() = runTest {
        val repository = repository { respond("""{"data":{"conversations":[{"_id":"c1","title":"Valid"},{"title":"Missing id"}]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository.conversations("u1")).error)
    }

    @Test fun `conversation with a malformed last message is rejected`() = runTest {
        val repository = repository { respond("""{"data":{"conversations":[{"_id":"c1","lastMessage":{"_id":"m1"}}]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository.conversations("u1")).error)
    }

    @Test fun `unreadCounts rejects a malformed conversation instead of undercounting`() = runTest {
        val repository = repository { respond("""{"data":{"conversations":[{"_id":"valid","participants":[{"userId":"u1","unreadCount":2}]},{"participants":[{"userId":"u1","unreadCount":9}]}],"notifications":[]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository.unreadCounts("u1")).error)
    }

    @Test fun `history hits the paginated endpoint and normalizes ascending messages`() = runTest {
        var request: HttpRequestData? = null
        val repository = repository {
            request = it
            respond("""{"data":{"messages":[{"_id":"m2","text":"Hey","senderId":"u1","createdAt":2000},{"_id":"m1","text":"Hi","senderId":"u2","createdAt":1000}],"total":12,"hasMore":true}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        val page = assertIs<Result.Success<MessagePage>>(repository.history("u1", "c1", before = 5000L, limit = 2)).data
        assertEquals("/messaging/c1/messages", request?.url?.encodedPath)
        assertEquals("2", request?.url?.parameters?.get("limit"))
        assertEquals("5000", request?.url?.parameters?.get("before"))
        assertEquals(listOf("m1", "m2"), page.messages.map { it.id })
        assertEquals(12, page.total)
        assertTrue(page.hasMore)
    }

    @Test fun `history omits the before parameter for the newest page`() = runTest {
        var request: HttpRequestData? = null
        val repository = repository {
            request = it
            respond("""{"data":{"messages":[],"total":0,"hasMore":false}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json"))
        }
        repository.history("u1", "c1", before = null, limit = 50)
        assertNull(request?.url?.parameters?.get("before"))
    }

    @Test fun `history rejects invalid input and malformed records atomically`() = runTest {
        var calls = 0
        val validationRepository = repository { calls++; respond("{}", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertEquals(DataError.Network.BAD_REQUEST, assertIs<Result.Failure<DataError.Network>>(validationRepository.history("u1", "c1", before = null, limit = 0)).error)
        assertEquals(DataError.Network.BAD_REQUEST, assertIs<Result.Failure<DataError.Network>>(validationRepository.history("u1", "c1", before = 0L, limit = 50)).error)
        assertEquals(0, calls)

        val malformedRepository = repository { respond("""{"data":{"messages":[{"_id":"m1","text":"Valid","createdAt":1000},{"text":"Missing id","createdAt":500}],"total":2,"hasMore":false}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(malformedRepository.history("u1", "c1", before = null, limit = 50)).error)
    }

    @Test fun `unknown successful list and unacknowledged send are malformed`() = runTest {
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository { respond("""{"data":{"items":[]}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }.conversations("u1")).error)
        assertEquals(DataError.Network.SERIALIZATION, assertIs<Result.Failure<DataError.Network>>(repository { respond("""{"data":{"message":{"text":"No id"}}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, "application/json")) }.send("u1", "c1", "Hello")).error)
    }
    private fun repository(handler: suspend MockRequestHandleScope.(HttpRequestData) -> HttpResponseData) = KtorMessagingRepository(HttpClient(MockEngine(handler)) { install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) } })
}
