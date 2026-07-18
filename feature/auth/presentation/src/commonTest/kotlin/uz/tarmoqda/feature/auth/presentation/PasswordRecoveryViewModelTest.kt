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
class PasswordRecoveryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun recoveryCompletesPhoneOtpAndMatchingPasswordSteps() = runTest(dispatcher) {
        val repository = RecoveryRepository()
        val viewModel = PasswordRecoveryViewModel(repository, countdownSeconds = 0)
        viewModel.onAction(RecoveryAction.PhoneChanged("90 123 45 67"))
        viewModel.onAction(RecoveryAction.Continue)
        advanceUntilIdle()
        assertEquals(RecoveryStep.OTP, viewModel.state.value.step)
        viewModel.onAction(RecoveryAction.OtpChanged("123456"))
        viewModel.onAction(RecoveryAction.Continue)
        advanceUntilIdle()
        assertEquals(RecoveryStep.PASSWORD, viewModel.state.value.step)
        viewModel.onAction(RecoveryAction.PasswordChanged("password1"))
        viewModel.onAction(RecoveryAction.ConfirmPasswordChanged("password1"))
        val event = async { viewModel.events.first() }
        viewModel.onAction(RecoveryAction.Continue)
        advanceUntilIdle()
        assertEquals(RecoveryEvent.Completed, event.await())
        assertTrue(repository.reset)
    }

    @Test
    fun mismatchedPasswordsRemainEditableAndDoNotCallReset() = runTest(dispatcher) {
        val repository = RecoveryRepository()
        val viewModel = PasswordRecoveryViewModel(repository, countdownSeconds = 0)
        viewModel.onAction(RecoveryAction.PhoneChanged("901234567")); viewModel.onAction(RecoveryAction.Continue); advanceUntilIdle()
        viewModel.onAction(RecoveryAction.OtpChanged("123456")); viewModel.onAction(RecoveryAction.Continue); advanceUntilIdle()
        viewModel.onAction(RecoveryAction.PasswordChanged("password1")); viewModel.onAction(RecoveryAction.ConfirmPasswordChanged("password2")); viewModel.onAction(RecoveryAction.Continue)
        assertEquals(RecoveryError.PASSWORD_MISMATCH, viewModel.state.value.error)
        assertFalse(repository.reset)
    }
}

private class RecoveryRepository : AuthRepository {
    var reset = false
    override suspend fun requestPasswordReset(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun verifyPasswordResetOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resetPassword(phone: String, password: String): EmptyResult<AuthError> { reset = true; return Result.Success(Unit) }
    override suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError> = Result.Failure(AuthError.Unknown)
    override suspend fun requestSignupOtp(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun verifySignupOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resendSignupOtp(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun isUsernameAvailable(username: String): Result<Boolean, AuthError> = Result.Success(true)
    override suspend fun isPhoneAvailable(phone: String): Result<Boolean, AuthError> = Result.Success(true)
    override suspend fun createAccount(details: AccountDetails): Result<AuthSession, AuthError> = Result.Failure(AuthError.Unknown)
    override suspend fun signOut(): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun restoreSession(): Result<AuthSession?, AuthError> = Result.Success(null)
}
