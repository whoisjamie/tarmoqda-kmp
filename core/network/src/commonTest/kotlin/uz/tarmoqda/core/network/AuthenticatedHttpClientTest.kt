package uz.tarmoqda.core.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.async
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import uz.tarmoqda.core.security.DeviceIdStorage
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.core.security.SessionInvalidationReason
import uz.tarmoqda.core.security.SessionStorage
import uz.tarmoqda.core.security.StoredSession
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/**
 * The backend has no `Authorization: Bearer` support at all (see the backend's
 * docs/00-overview.md, "Authentication") — protected requests need a raw `access` header, the
 * refresh call needs `refresh`/`mobile`, and every session-bound request needs `deviceid`. These
 * tests assert the real wire contract rather than Ktor's default bearer-scheme headers.
 */
class AuthenticatedHttpClientTest {
    @Test
    fun resumeRequestsReceiveAccessTokenAndDeviceId() = runBlocking {
        val storage = MemorySessionStorage(StoredSession("access-1", "refresh-1", "user-1"))
        val deviceIdStorage = MemoryDeviceIdStorage("device-1")
        val engine = MockEngine { request ->
            assertEquals("access-1", request.headers["access"])
            assertEquals("device-1", request.headers["deviceid"])
            assertNull(request.headers[HttpHeaders.Authorization])
            respondJson("""{"ok":true}""")
        }
        val client = HttpClient(engine) { configureTarmoqda(ApiEnvironment.Development, storage, deviceIdStorage = deviceIdStorage) }

        client.get("resume/me")
        Unit
    }

    @Test
    fun unauthorizedRequestRefreshesPersistsAndRetries() = runBlocking {
        val storage = MemorySessionStorage(StoredSession("expired", "refresh-1"))
        val deviceIdStorage = MemoryDeviceIdStorage("device-1")
        var protectedCalls = 0
        var refreshCalls = 0
        val engine = MockEngine { request ->
            when (request.url.encodedPath) {
                "/v1/refresh" -> {
                    refreshCalls++
                    assertEquals("refresh-1", request.headers["refresh"])
                    assertEquals("1", request.headers["mobile"])
                    assertEquals("device-1", request.headers["deviceid"])
                    respondJson("""{"ok":true,"data":{"access":"access-2","refresh":"refresh-2"}}""")
                }
                "/v1/client/dashboard" -> {
                    protectedCalls++
                    if (protectedCalls == 1) respond("", HttpStatusCode.Unauthorized)
                    else {
                        assertEquals("access-2", request.headers["access"])
                        assertEquals("device-1", request.headers["deviceid"])
                        respondJson("""{"ok":true}""")
                    }
                }
                else -> error("Unexpected path ${request.url.encodedPath}")
            }
        }
        val client = HttpClient(engine) { configureTarmoqda(ApiEnvironment.Development, storage, deviceIdStorage = deviceIdStorage) }

        assertEquals("""{"ok":true}""", client.get("client/dashboard").bodyAsText())
        assertEquals(1, refreshCalls)
        assertEquals(2, protectedCalls)
        assertEquals(StoredSession("access-2", "refresh-2"), storage.read())
    }

    @Test
    fun rejectedRefreshClearsSessionAndEmitsInvalidation() = runBlocking {
        val storage = MemorySessionStorage(StoredSession("expired", "rejected"))
        val bus = SessionInvalidationBus()
        val event = async(start = CoroutineStart.UNDISPATCHED) { bus.events.first() }
        val engine = MockEngine { request ->
            if (request.url.encodedPath == "/v1/refresh") respond("", HttpStatusCode.Unauthorized)
            else respond("", HttpStatusCode.Unauthorized)
        }
        val client = HttpClient(engine) { configureTarmoqda(ApiEnvironment.Development, storage, bus) }

        client.get("client/dashboard")

        assertNull(storage.read())
        assertEquals(SessionInvalidationReason.REFRESH_REJECTED, event.await())
    }
}

private fun io.ktor.client.engine.mock.MockRequestHandleScope.respondJson(body: String) = respond(
    content = body,
    status = HttpStatusCode.OK,
    headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
)

private class MemorySessionStorage(initial: StoredSession? = null) : SessionStorage {
    private var value = initial
    override suspend fun read(): StoredSession? = value
    override suspend fun write(session: StoredSession) { value = session }
    override suspend fun clear() { value = null }
}

private class MemoryDeviceIdStorage(private val id: String) : DeviceIdStorage {
    override suspend fun deviceId(): String = id
}
