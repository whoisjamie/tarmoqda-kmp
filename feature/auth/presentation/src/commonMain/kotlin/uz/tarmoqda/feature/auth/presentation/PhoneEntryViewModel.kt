package uz.tarmoqda.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.auth.domain.AuthError
import uz.tarmoqda.feature.auth.domain.AuthRepository

enum class PhoneAvailability { IDLE, CHECKING, AVAILABLE, TAKEN }

data class PhoneEntryState(
    val localNumber: String = "",
    val isSubmitting: Boolean = false,
    val fieldError: PhoneEntryError? = null,
    val submissionError: PhoneSubmissionError? = null,
    val phoneAvailability: PhoneAvailability = PhoneAvailability.IDLE,
)

enum class PhoneEntryError { REQUIRED, INCOMPLETE }
enum class PhoneSubmissionError { ALREADY_REGISTERED, OFFLINE, RATE_LIMITED, SERVER }

sealed interface PhoneEntryAction {
    data class NumberChanged(val value: String) : PhoneEntryAction
    data object Submit : PhoneEntryAction
}

sealed interface PhoneEntryEvent { data class OtpRequested(val phone: String) : PhoneEntryEvent }

class PhoneEntryViewModel(private val repository: AuthRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(PhoneEntryState())
    val state = mutableState.asStateFlow()
    private val eventsChannel = Channel<PhoneEntryEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()
    private var phoneCheckJob: Job? = null

    fun onAction(action: PhoneEntryAction) {
        when (action) {
            is PhoneEntryAction.NumberChanged -> onNumberChanged(action.value)
            PhoneEntryAction.Submit -> submit()
        }
    }

    private fun onNumberChanged(raw: String) {
        val local = raw.filter(Char::isDigit).take(9)
        phoneCheckJob?.cancel()
        mutableState.value = state.value.copy(
            localNumber = local,
            fieldError = null,
            submissionError = null,
            phoneAvailability = PhoneAvailability.IDLE,
        )
        if (local.length != 9) return
        phoneCheckJob = viewModelScope.launch {
            delay(400.milliseconds)
            mutableState.value = state.value.copy(phoneAvailability = PhoneAvailability.CHECKING)
            when (val result = repository.isPhoneAvailable("998$local")) {
                is Result.Success -> if (state.value.localNumber == local) {
                    mutableState.value = state.value.copy(phoneAvailability = if (result.data) PhoneAvailability.AVAILABLE else PhoneAvailability.TAKEN)
                }
                is Result.Failure -> if (state.value.localNumber == local) {
                    mutableState.value = state.value.copy(phoneAvailability = PhoneAvailability.IDLE)
                }
            }
        }
    }

    private fun submit() {
        if (state.value.isSubmitting) return
        val local = state.value.localNumber
        val error = when { local.isBlank() -> PhoneEntryError.REQUIRED; local.length != 9 -> PhoneEntryError.INCOMPLETE; else -> null }
        if (error != null) { mutableState.value = state.value.copy(fieldError = error); return }
        val phone = "998$local"
        mutableState.value = state.value.copy(isSubmitting = true)
        viewModelScope.launch {
            when (val result = repository.requestSignupOtp(phone)) {
                is Result.Success -> {
                    mutableState.value = state.value.copy(isSubmitting = false)
                    eventsChannel.send(PhoneEntryEvent.OtpRequested(phone))
                }
                is Result.Failure -> mutableState.value = state.value.copy(
                    isSubmitting = false,
                    submissionError = result.error.toPhoneSubmissionError(),
                )
            }
        }
    }
}

private fun AuthError.toPhoneSubmissionError() = when (this) {
    AuthError.PhoneAlreadyRegistered -> PhoneSubmissionError.ALREADY_REGISTERED
    AuthError.Offline -> PhoneSubmissionError.OFFLINE
    AuthError.RateLimited -> PhoneSubmissionError.RATE_LIMITED
    else -> PhoneSubmissionError.SERVER
}
