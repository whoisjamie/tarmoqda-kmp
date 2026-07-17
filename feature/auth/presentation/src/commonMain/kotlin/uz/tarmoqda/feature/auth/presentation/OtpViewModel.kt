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

data class OtpState(
    val code: String = "",
    val secondsRemaining: Int = 180,
    val isVerifying: Boolean = false,
    val isResending: Boolean = false,
    val error: OtpError? = null,
) { val canResend get() = secondsRemaining == 0 && !isResending; val canVerify get() = code.length == 6 && !isVerifying }

enum class OtpError { INVALID, EXPIRED, OFFLINE, RATE_LIMITED, SERVER }
sealed interface OtpAction { data class CodeChanged(val value: String) : OtpAction; data object Verify : OtpAction; data object Resend : OtpAction }
sealed interface OtpEvent { data class Verified(val phone: String) : OtpEvent }

class OtpViewModel(
    private val phone: String,
    private val repository: AuthRepository,
    private val countdownSeconds: Int = 180,
) : ViewModel() {
    private val mutableState = MutableStateFlow(OtpState(secondsRemaining = countdownSeconds))
    val state = mutableState.asStateFlow()
    private val eventsChannel = Channel<OtpEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()

    init { startCountdown() }

    fun onAction(action: OtpAction) {
        when (action) {
            is OtpAction.CodeChanged -> mutableState.value = state.value.copy(code = action.value.filter(Char::isDigit).take(6), error = null)
            OtpAction.Verify -> verify()
            OtpAction.Resend -> resend()
        }
    }

    private fun startCountdown() = viewModelScope.launch {
        mutableState.value = state.value.copy(secondsRemaining = countdownSeconds)
        while (state.value.secondsRemaining > 0) {
            delay(1_000.milliseconds)
            mutableState.value = state.value.copy(secondsRemaining = state.value.secondsRemaining - 1)
        }
    }

    private fun verify() {
        if (!state.value.canVerify) return
        mutableState.value = state.value.copy(isVerifying = true, error = null)
        viewModelScope.launch {
            when (val result = repository.verifySignupOtp(phone, state.value.code)) {
                is Result.Success -> { mutableState.value = state.value.copy(isVerifying = false); eventsChannel.send(OtpEvent.Verified(phone)) }
                is Result.Failure -> mutableState.value = state.value.copy(isVerifying = false, error = result.error.toOtpError())
            }
        }
    }

    private fun resend() {
        if (!state.value.canResend) return
        mutableState.value = state.value.copy(isResending = true, error = null)
        viewModelScope.launch {
            when (val result = repository.resendSignupOtp(phone)) {
                is Result.Success -> { mutableState.value = state.value.copy(isResending = false); startCountdown() }
                is Result.Failure -> mutableState.value = state.value.copy(isResending = false, error = result.error.toOtpError())
            }
        }
    }
}

private fun AuthError.toOtpError() = when (this) {
    AuthError.InvalidOtp -> OtpError.INVALID
    AuthError.ExpiredOtp -> OtpError.EXPIRED
    AuthError.Offline -> OtpError.OFFLINE
    AuthError.RateLimited -> OtpError.RATE_LIMITED
    else -> OtpError.SERVER
}
