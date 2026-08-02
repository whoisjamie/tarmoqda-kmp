package uz.tarmoqda.feature.auth.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.auth.domain.AuthError
import uz.tarmoqda.feature.auth.domain.AuthRepository
import uz.tarmoqda.feature.auth.domain.AuthSession
import uz.tarmoqda.core.security.SessionInvalidationBus
import uz.tarmoqda.core.security.SessionInvalidationReason
import uz.tarmoqda.feature.auth.domain.SignInCredentials
import uz.tarmoqda.feature.auth.domain.AccountDetails

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SessionViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun validStoredSessionOpensAuthenticatedState() = runTest(dispatcher) {
        val viewModel = SessionViewModel(SessionRepository(AuthSession(userId = "user-1", accessToken = "a", refreshToken = "r")))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(SessionState.Authenticated, viewModel.state.value)
        assertEquals("user-1", viewModel.accountId.value)
    }

    @Test
    fun missingStoredSessionOpensUnauthenticatedState() = runTest(dispatcher) {
        val viewModel = SessionViewModel(SessionRepository(null))
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(SessionState.Unauthenticated, viewModel.state.value)
    }

    @Test
    fun unrecoverableRefreshExpiresAuthenticatedSession() = runTest(dispatcher) {
        val bus = SessionInvalidationBus()
        val viewModel = SessionViewModel(SessionRepository(AuthSession(accessToken = "a", refreshToken = "r")), bus)
        dispatcher.scheduler.advanceUntilIdle()
        assertEquals(SessionState.Authenticated, viewModel.state.value)

        bus.notify(SessionInvalidationReason.REFRESH_REJECTED)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(SessionState.Expired, viewModel.state.value)
    }

    @Test
    fun refreshInvalidationClearsUserDataBeforeExpiredState() = runTest(dispatcher) {
        val bus = SessionInvalidationBus()
        var clearCount = 0
        val viewModel = SessionViewModel(
            repository = SessionRepository(AuthSession(accessToken = "a", refreshToken = "r")),
            invalidationBus = bus,
            clearUserData = { clearCount++ },
        )
        dispatcher.scheduler.advanceUntilIdle()

        bus.notify(SessionInvalidationReason.REFRESH_REJECTED)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, clearCount)
        assertEquals(SessionState.Expired, viewModel.state.value)
    }

    @Test
    fun signOutClearsUserData() = runTest(dispatcher) {
        var clearCount = 0
        val viewModel = SessionViewModel(
            repository = SessionRepository(AuthSession(accessToken = "a", refreshToken = "r")),
            clearUserData = { clearCount++ },
        )
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.signOut()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, clearCount)
        assertEquals(SessionState.Unauthenticated, viewModel.state.value)
    }

    @Test
    fun signOutRemovesPushRegistrationBeforeCredentialsAreCleared() = runTest(dispatcher) {
        val events = mutableListOf<String>()
        val viewModel = SessionViewModel(
            repository = SessionRepository(
                restored = AuthSession(accessToken = "a", refreshToken = "r"),
                onSignOut = { events += "credentials-cleared" },
            ),
            clearUserData = { events += "cache-cleared" },
            beforeSignOut = { events += "push-unregistered" },
        )
        dispatcher.scheduler.advanceUntilIdle()

        viewModel.signOut()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(listOf("push-unregistered", "credentials-cleared", "cache-cleared"), events)
    }
}

private class SessionRepository(
    private val restored: AuthSession?,
    private val onSignOut: () -> Unit = {},
) : AuthRepository {
    override suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError> = Result.Failure(AuthError.Unknown)
    override suspend fun signOut(): EmptyResult<AuthError> { onSignOut(); return Result.Success(Unit) }
    override suspend fun requestSignupOtp(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun verifySignupOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resendSignupOtp(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun isUsernameAvailable(username: String): Result<Boolean, AuthError> = Result.Success(true)
    override suspend fun isPhoneAvailable(phone: String): Result<Boolean, AuthError> = Result.Success(true)
    override suspend fun createAccount(details: AccountDetails): Result<AuthSession, AuthError> = Result.Failure(AuthError.Unknown)
    override suspend fun requestPasswordReset(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun verifyPasswordResetOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resetPassword(phone: String, password: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun restoreSession(): Result<AuthSession?, AuthError> = Result.Success(restored)
}
