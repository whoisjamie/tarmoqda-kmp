package uz.tarmoqda.feature.auth.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.HttpRequestData
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.security.SessionStorage
import uz.tarmoqda.core.security.StoredSession
import uz.tarmoqda.feature.auth.domain.SignInCredentials

class AuthRepositoryContractTest {
    @Test
    fun signInUsesDocumentedPathAndPersistsReturnedSession() = runTest {
        var request: HttpRequestData? = null
        val engine = MockEngine {
            request = it
            respond(
                content = """{"ok":true,"data":{"tokens":{"accessToken":"access","refreshToken":"refresh"}}}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val storage = MemorySessionStorage()
        val repository = SecureAuthRepository(KtorAuthRemoteDataSource(client(engine)), storage) { "local-scope" }

        val result = repository.signIn(SignInCredentials("+998 90 123 45 67", "password1"))

        assertIs<Result.Success<*>>(result)
        assertEquals("/v1/client/auth/mobile/signin", request?.url?.encodedPath)
        assertEquals(StoredSession("access", "refresh", "local-scope"), storage.read())
    }

    @Test
    fun signOutAlwaysClearsLocalSessionWhenServerFails() = runTest {
        var request: HttpRequestData? = null
        val engine = MockEngine { request = it; respond("{}", HttpStatusCode.InternalServerError) }
        val storage = MemorySessionStorage(StoredSession("access", "refresh"))
        val repository = SecureAuthRepository(KtorAuthRemoteDataSource(client(engine)), storage) { "local-scope" }

        repository.signOut()

        assertNull(storage.read())
        assertEquals("Bearer access", request?.headers?.get(HttpHeaders.Authorization))
    }

    @Test
    fun malformedSuccessfulResponseDoesNotPersistSession() = runTest {
        val engine = MockEngine {
            respond(
                content = """{"ok":true,"data":{}}""",
                status = HttpStatusCode.OK,
                headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
            )
        }
        val storage = MemorySessionStorage()
        val repository = SecureAuthRepository(KtorAuthRemoteDataSource(client(engine)), storage) { "local-scope" }

        val result = repository.signIn(SignInCredentials("998901234567", "password1"))

        assertIs<Result.Failure<*>>(result)
        assertNull(storage.read())
    }

    @Test
    fun signupOtpUsesDocumentedPath() = runTest {
        var request: HttpRequestData? = null
        val engine = MockEngine { request = it; respond("{}", HttpStatusCode.OK) }
        val repository = SecureAuthRepository(KtorAuthRemoteDataSource(client(engine)), MemorySessionStorage())

        repository.requestSignupOtp("998901234567")

        assertEquals("/v1/client/auth/signup/otp", request?.url?.encodedPath)
    }

    @Test
    fun accountCreationWithoutTokensFallsBackToSignInAndPersistsSession() = runTest {
        val paths = mutableListOf<String>()
        val engine = MockEngine { request ->
            paths += request.url.encodedPath
            if (paths.size == 1) {
                respond("""{"ok":true,"data":{}}""", HttpStatusCode.Created, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            } else {
                respond("""{"ok":true,"data":{"accessToken":"a","refreshToken":"r"}}""", HttpStatusCode.OK, headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()))
            }
        }
        val storage = MemorySessionStorage()
        val repository = SecureAuthRepository(KtorAuthRemoteDataSource(client(engine)), storage) { "local-scope" }

        val result = repository.createAccount(uz.tarmoqda.feature.auth.domain.AccountDetails("998901234567", "Ali", "Valiyev", "ali_90", "password1"))

        assertIs<Result.Success<*>>(result)
        assertEquals(listOf("/v1/client/auth/mobile/signup/create", "/v1/client/auth/mobile/signin"), paths)
        assertEquals(StoredSession("a", "r", "local-scope"), storage.read())
    }

    @Test
    fun legacyTokenOnlySessionReceivesPersistentOpaqueAccountScope() = runTest {
        val storage = MemorySessionStorage(StoredSession("access", "refresh"))
        val repository = SecureAuthRepository(KtorAuthRemoteDataSource(client(MockEngine { respond("{}", HttpStatusCode.OK) })), storage) { "repaired-scope" }

        val restored = assertIs<Result.Success<uz.tarmoqda.feature.auth.domain.AuthSession?>>(repository.restoreSession()).data

        assertEquals("repaired-scope", restored?.userId)
        assertEquals("repaired-scope", storage.read()?.userId)
    }

    @Test
    fun passwordRecoveryUsesThreeDocumentedEndpoints() = runTest {
        val paths = mutableListOf<String>()
        val engine = MockEngine { request -> paths += request.url.encodedPath; respond("{}", HttpStatusCode.OK) }
        val repository = SecureAuthRepository(KtorAuthRemoteDataSource(client(engine)), MemorySessionStorage())
        repository.requestPasswordReset("998901234567")
        repository.verifyPasswordResetOtp("998901234567", "123456")
        repository.resetPassword("998901234567", "password1")
        assertEquals(
            listOf("/v1/client/auth/mobile/forgot/otp", "/v1/client/auth/mobile/forgot/verify", "/v1/client/auth/mobile/forgot/reset"),
            paths,
        )
    }

    private fun client(engine: MockEngine) = HttpClient(engine) {
        expectSuccess = false
        install(ContentNegotiation) { json(Json { ignoreUnknownKeys = true }) }
        defaultRequest { url("https://api.tarmoqda.uz/v1/") }
    }
}

private class MemorySessionStorage(initial: StoredSession? = null) : SessionStorage {
    private var value = initial
    override suspend fun read() = value
    override suspend fun write(session: StoredSession) { value = session }
    override suspend fun clear() { value = null }
}
