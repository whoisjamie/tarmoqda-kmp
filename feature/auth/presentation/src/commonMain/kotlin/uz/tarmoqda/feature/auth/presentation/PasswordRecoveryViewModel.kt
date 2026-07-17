package uz.tarmoqda.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.auth.domain.AuthError
import uz.tarmoqda.feature.auth.domain.AuthRepository
import kotlin.time.Duration.Companion.milliseconds

enum class RecoveryStep { PHONE, OTP, PASSWORD }
enum class RecoveryError { REQUIRED, PHONE_INVALID, OTP_INVALID, OTP_EXPIRED, PASSWORD_SHORT, PASSWORD_MISMATCH, OFFLINE, RATE_LIMITED, SERVER }
data class PasswordRecoveryState(
    val step: RecoveryStep = RecoveryStep.PHONE,
    val localPhone: String = "",
    val otp: String = "",
    val password: String = "",
    val confirmPassword: String = "",
    val secondsRemaining: Int = 0,
    val isSubmitting: Boolean = false,
    val error: RecoveryError? = null,
) { val fullPhone get() = "998$localPhone"; val canResend get() = step == RecoveryStep.OTP && secondsRemaining == 0 && !isSubmitting }

sealed interface RecoveryAction {
    data class PhoneChanged(val value: String) : RecoveryAction
    data class OtpChanged(val value: String) : RecoveryAction
    data class PasswordChanged(val value: String) : RecoveryAction
    data class ConfirmPasswordChanged(val value: String) : RecoveryAction
    data object Continue : RecoveryAction
    data object Resend : RecoveryAction
}
sealed interface RecoveryEvent { data object Completed : RecoveryEvent }

class PasswordRecoveryViewModel(
    private val repository: AuthRepository,
    private val countdownSeconds: Int = 180,
) : ViewModel() {
    private val mutableState = MutableStateFlow(PasswordRecoveryState())
    val state = mutableState.asStateFlow()
    private val eventsChannel = Channel<RecoveryEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()

    fun onAction(action: RecoveryAction) {
        when (action) {
            is RecoveryAction.PhoneChanged -> update { copy(localPhone = action.value.filter(Char::isDigit).take(9), error = null) }
            is RecoveryAction.OtpChanged -> update { copy(otp = action.value.filter(Char::isDigit).take(6), error = null) }
            is RecoveryAction.PasswordChanged -> update { copy(password = action.value, error = null) }
            is RecoveryAction.ConfirmPasswordChanged -> update { copy(confirmPassword = action.value, error = null) }
            RecoveryAction.Continue -> continueFlow()
            RecoveryAction.Resend -> resend()
        }
    }

    private fun continueFlow() = when (state.value.step) {
        RecoveryStep.PHONE -> requestOtp()
        RecoveryStep.OTP -> verifyOtp()
        RecoveryStep.PASSWORD -> resetPassword()
    }

    private fun requestOtp() {
        if (state.value.localPhone.length != 9) { update { copy(error = if (localPhone.isBlank()) RecoveryError.REQUIRED else RecoveryError.PHONE_INVALID) }; return }
        launchRequest(
            call = { repository.requestPasswordReset(state.value.fullPhone) },
            success = { update { copy(step = RecoveryStep.OTP, isSubmitting = false, error = null) }; startCountdown() },
        )
    }

    private fun verifyOtp() {
        if (state.value.otp.length != 6) { update { copy(error = RecoveryError.OTP_INVALID) }; return }
        launchRequest(
            call = { repository.verifyPasswordResetOtp(state.value.fullPhone, state.value.otp) },
            success = { update { copy(step = RecoveryStep.PASSWORD, isSubmitting = false, error = null) } },
        )
    }

    private fun resetPassword() {
        when {
            state.value.password.length < 8 -> { update { copy(error = RecoveryError.PASSWORD_SHORT) }; return }
            state.value.password != state.value.confirmPassword -> { update { copy(error = RecoveryError.PASSWORD_MISMATCH) }; return }
        }
        launchRequest(
            call = { repository.resetPassword(state.value.fullPhone, state.value.password) },
            success = { update { copy(isSubmitting = false, error = null) }; viewModelScope.launch { eventsChannel.send(RecoveryEvent.Completed) } },
        )
    }

    private fun resend() {
        if (!state.value.canResend) return
        launchRequest(
            call = { repository.requestPasswordReset(state.value.fullPhone) },
            success = { update { copy(isSubmitting = false, error = null) }; startCountdown() },
        )
    }

    private fun launchRequest(call: suspend () -> Result<Unit, AuthError>, success: () -> Unit) {
        if (state.value.isSubmitting) return
        update { copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            when (val result = call()) {
                is Result.Success -> success()
                is Result.Failure -> update { copy(isSubmitting = false, error = result.error.toRecoveryError()) }
            }
        }
    }

    private fun startCountdown() = viewModelScope.launch {
        update { copy(secondsRemaining = countdownSeconds) }
        while (state.value.step == RecoveryStep.OTP && state.value.secondsRemaining > 0) {
            delay(1_000.milliseconds)
            update { copy(secondsRemaining = secondsRemaining - 1) }
        }
    }

    private fun update(block: PasswordRecoveryState.() -> PasswordRecoveryState) { mutableState.value = state.value.block() }
}

private fun AuthError.toRecoveryError() = when (this) {
    AuthError.InvalidOtp -> RecoveryError.OTP_INVALID
    AuthError.ExpiredOtp -> RecoveryError.OTP_EXPIRED
    AuthError.Offline -> RecoveryError.OFFLINE
    AuthError.RateLimited -> RecoveryError.RATE_LIMITED
    else -> RecoveryError.SERVER
}
