package uz.tarmoqda.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.auth.domain.AuthError
import uz.tarmoqda.feature.auth.domain.AuthRepository

data class PhoneEntryState(
    val localNumber: String = "",
    val isSubmitting: Boolean = false,
    val fieldError: PhoneEntryError? = null,
    val submissionError: PhoneSubmissionError? = null,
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

    fun onAction(action: PhoneEntryAction) {
        when (action) {
            is PhoneEntryAction.NumberChanged -> mutableState.value = state.value.copy(
                localNumber = action.value.filter(Char::isDigit).take(9),
                fieldError = null,
                submissionError = null,
            )
            PhoneEntryAction.Submit -> submit()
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
