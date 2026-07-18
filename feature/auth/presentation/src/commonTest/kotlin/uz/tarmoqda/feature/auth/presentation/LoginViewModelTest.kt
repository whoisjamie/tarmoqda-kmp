package uz.tarmoqda.feature.auth.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.auth.domain.AuthError
import uz.tarmoqda.feature.auth.domain.AuthRepository
import uz.tarmoqda.feature.auth.domain.AuthSession
import uz.tarmoqda.feature.auth.domain.SignInCredentials
import uz.tarmoqda.feature.auth.domain.AccountDetails

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class LoginViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun invalidInputStaysInFormAndDoesNotCallRepository() = runTest(dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = LoginViewModel(repository)
        viewModel.onAction(LoginAction.PhoneChanged("90"))
        viewModel.onAction(LoginAction.PasswordChanged("short"))

        viewModel.onAction(LoginAction.Submit)

        assertEquals(LoginFieldError.INVALID_PHONE, viewModel.state.value.phoneError)
        assertEquals(LoginFieldError.PASSWORD_TOO_SHORT, viewModel.state.value.passwordError)
        assertFalse(repository.signInCalled)
    }

    @Test
    fun successfulSignInEmitsAuthenticatedAndStopsLoading() = runTest(dispatcher) {
        val repository = FakeAuthRepository()
        val viewModel = LoginViewModel(repository)
        viewModel.onAction(LoginAction.PhoneChanged("+998 90 123 45 67"))
        viewModel.onAction(LoginAction.PasswordChanged("password1"))
        val event = async { viewModel.events.first() }

        viewModel.onAction(LoginAction.Submit)
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(LoginEvent.Authenticated, event.await())
        assertTrue(repository.signInCalled)
        assertFalse(viewModel.state.value.isSubmitting)
    }
}

private class FakeAuthRepository : AuthRepository {
    var signInCalled = false
    override suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError> {
        signInCalled = true
        return Result.Success(AuthSession(accessToken = "access", refreshToken = "refresh"))
    }
    override suspend fun signOut(): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun requestSignupOtp(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun verifySignupOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resendSignupOtp(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun isUsernameAvailable(username: String): Result<Boolean, AuthError> = Result.Success(true)
    override suspend fun isPhoneAvailable(phone: String): Result<Boolean, AuthError> = Result.Success(true)
    override suspend fun createAccount(details: AccountDetails): Result<AuthSession, AuthError> = Result.Failure(AuthError.Unknown)
    override suspend fun requestPasswordReset(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun verifyPasswordResetOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resetPassword(phone: String, password: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun restoreSession(): Result<AuthSession?, AuthError> = Result.Success(null)
}
