package uz.tarmoqda.feature.auth.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.*
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.auth.domain.*

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CreateAccountViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun availableUsernameCreatesAccountAndEmitsAuthenticated() = runTest(dispatcher) {
        val repository = AccountRepository()
        val viewModel = CreateAccountViewModel("998901234567", repository)
        viewModel.onAction(CreateAccountAction.FirstNameChanged("Ali"))
        viewModel.onAction(CreateAccountAction.LastNameChanged("Valiyev"))
        viewModel.onAction(CreateAccountAction.UsernameChanged("ali_90"))
        viewModel.onAction(CreateAccountAction.PasswordChanged("password1"))
        val event = async { viewModel.events.first() }

        viewModel.onAction(CreateAccountAction.Submit)
        advanceUntilIdle()

        assertEquals(CreateAccountEvent.Authenticated, event.await())
        assertTrue(repository.created)
        assertFalse(viewModel.state.value.isSubmitting)
    }

    @Test
    fun takenUsernamePreservesAllEnteredValues() = runTest(dispatcher) {
        val repository = AccountRepository(usernameAvailable = false)
        val viewModel = CreateAccountViewModel("998901234567", repository)
        viewModel.onAction(CreateAccountAction.FirstNameChanged("Ali"))
        viewModel.onAction(CreateAccountAction.LastNameChanged("Valiyev"))
        viewModel.onAction(CreateAccountAction.UsernameChanged("ali_90"))
        viewModel.onAction(CreateAccountAction.PasswordChanged("password1"))
        viewModel.onAction(CreateAccountAction.Submit)
        advanceUntilIdle()
        assertEquals(CreateAccountError.USERNAME_TAKEN, viewModel.state.value.submissionError)
        assertEquals("Ali", viewModel.state.value.firstName)
        assertEquals("password1", viewModel.state.value.password)
    }
}

private class AccountRepository(private val usernameAvailable: Boolean = true) : AuthRepository {
    var created = false
    override suspend fun isUsernameAvailable(username: String): Result<Boolean, AuthError> = Result.Success(usernameAvailable)
    override suspend fun isPhoneAvailable(phone: String): Result<Boolean, AuthError> = Result.Success(true)
    override suspend fun createAccount(details: AccountDetails): Result<AuthSession, AuthError> { created = true; return Result.Success(AuthSession(accessToken = "a", refreshToken = "r")) }
    override suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError> = Result.Failure(AuthError.Unknown)
    override suspend fun requestSignupOtp(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun verifySignupOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resendSignupOtp(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun signOut(): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun restoreSession(): Result<AuthSession?, AuthError> = Result.Success(null)
    override suspend fun requestPasswordReset(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun verifyPasswordResetOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resetPassword(phone: String, password: String): EmptyResult<AuthError> = Result.Success(Unit)
}
