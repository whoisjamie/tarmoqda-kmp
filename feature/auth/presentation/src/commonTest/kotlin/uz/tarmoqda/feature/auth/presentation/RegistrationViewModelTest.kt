package uz.tarmoqda.feature.auth.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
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
import kotlin.time.Duration.Companion.milliseconds

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class RegistrationViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test
    fun phoneEntryRejectsIncompleteNumberWithoutCallingApi() = runTest(dispatcher) {
        val repository = RegistrationRepository()
        val viewModel = PhoneEntryViewModel(repository)
        viewModel.onAction(PhoneEntryAction.NumberChanged("90123"))
        viewModel.onAction(PhoneEntryAction.Submit)
        assertEquals(PhoneEntryError.INCOMPLETE, viewModel.state.value.fieldError)
        assertFalse(repository.otpRequested)
    }

    @Test
    fun validPhoneRequestsOtpAndEmitsNormalizedPhone() = runTest(dispatcher) {
        val repository = RegistrationRepository()
        val viewModel = PhoneEntryViewModel(repository)
        val event = async { viewModel.events.first() }
        viewModel.onAction(PhoneEntryAction.NumberChanged("90 123 45 67"))
        viewModel.onAction(PhoneEntryAction.Submit)
        advanceUntilIdle()
        assertEquals(PhoneEntryEvent.OtpRequested("998901234567"), event.await())
    }

    @Test
    fun otpResendUnlocksOnlyAfterCountdownAndRestartsTimer() = runTest(dispatcher) {
        val repository = RegistrationRepository()
        val viewModel = OtpViewModel("998901234567", repository, countdownSeconds = 1)
        viewModel.onAction(OtpAction.Resend)
        assertFalse(repository.otpResent)
        advanceTimeBy(1_001.milliseconds)
        viewModel.onAction(OtpAction.Resend)
        advanceUntilIdle()
        assertTrue(repository.otpResent)
        assertEquals(0, viewModel.state.value.secondsRemaining)
    }

    @Test
    fun sixDigitOtpVerifiesAndEmitsPhone() = runTest(dispatcher) {
        val repository = RegistrationRepository()
        val viewModel = OtpViewModel("998901234567", repository, countdownSeconds = 0)
        val event = async { viewModel.events.first() }
        viewModel.onAction(OtpAction.CodeChanged("123456"))
        viewModel.onAction(OtpAction.Verify)
        advanceUntilIdle()
        assertEquals(OtpEvent.Verified("998901234567"), event.await())
    }

    @Test
    fun completeNumberDebouncesThenChecksAvailability() = runTest(dispatcher) {
        val repository = RegistrationRepository(phoneAvailable = false)
        val viewModel = PhoneEntryViewModel(repository)
        viewModel.onAction(PhoneEntryAction.NumberChanged("901234567"))

        // Not yet checked: still within the debounce window.
        advanceTimeBy(100.milliseconds)
        assertEquals(PhoneAvailability.IDLE, viewModel.state.value.phoneAvailability)
        assertFalse(repository.phoneChecked)

        advanceUntilIdle()
        assertTrue(repository.phoneChecked)
        assertEquals("998901234567", repository.lastCheckedPhone)
        assertEquals(PhoneAvailability.TAKEN, viewModel.state.value.phoneAvailability)
    }

    @Test
    fun editingNumberCancelsAStalePendingCheck() = runTest(dispatcher) {
        val repository = RegistrationRepository()
        val viewModel = PhoneEntryViewModel(repository)
        viewModel.onAction(PhoneEntryAction.NumberChanged("901234567"))
        advanceTimeBy(100.milliseconds)
        viewModel.onAction(PhoneEntryAction.NumberChanged("901234568"))
        advanceUntilIdle()

        assertEquals(1, repository.checkCount) // the first (stale) check must not run to completion
        assertEquals("998901234568", repository.lastCheckedPhone)
        assertEquals(PhoneAvailability.AVAILABLE, viewModel.state.value.phoneAvailability)
    }
}

private class RegistrationRepository(private val phoneAvailable: Boolean = true) : AuthRepository {
    var otpRequested = false
    var otpResent = false
    var phoneChecked = false
    var checkCount = 0
    var lastCheckedPhone: String? = null
    override suspend fun requestSignupOtp(phone: String): EmptyResult<AuthError> { otpRequested = true; return Result.Success(Unit) }
    override suspend fun verifySignupOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resendSignupOtp(phone: String): EmptyResult<AuthError> { otpResent = true; return Result.Success(Unit) }
    override suspend fun isUsernameAvailable(username: String): Result<Boolean, AuthError> = Result.Success(true)
    override suspend fun isPhoneAvailable(phone: String): Result<Boolean, AuthError> {
        phoneChecked = true; checkCount++; lastCheckedPhone = phone
        return Result.Success(phoneAvailable)
    }
    override suspend fun createAccount(details: AccountDetails): Result<AuthSession, AuthError> = Result.Failure(AuthError.Unknown)
    override suspend fun requestPasswordReset(phone: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun verifyPasswordResetOtp(phone: String, otp: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun resetPassword(phone: String, password: String): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError> = Result.Failure(AuthError.Unknown)
    override suspend fun signOut(): EmptyResult<AuthError> = Result.Success(Unit)
    override suspend fun restoreSession(): Result<AuthSession?, AuthError> = Result.Success(null)
}
