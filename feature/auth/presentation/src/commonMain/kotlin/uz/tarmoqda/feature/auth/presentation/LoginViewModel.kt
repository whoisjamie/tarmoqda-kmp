package uz.tarmoqda.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.auth.domain.AuthError
import uz.tarmoqda.feature.auth.domain.AuthRepository
import uz.tarmoqda.feature.auth.domain.SignInCredentials
import uz.tarmoqda.feature.auth.domain.SignInValidationError
import uz.tarmoqda.feature.auth.domain.ValidateSignIn

class LoginViewModel(
    private val repository: AuthRepository,
    private val validateSignIn: ValidateSignIn = ValidateSignIn(),
) : ViewModel() {
    private val mutableState = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = mutableState.asStateFlow()

    private val eventChannel = Channel<LoginEvent>(Channel.BUFFERED)
    val events = eventChannel.receiveAsFlow()

    fun onAction(action: LoginAction) {
        when (action) {
            is LoginAction.PhoneChanged -> mutableState.value = mutableState.value.copy(phone = action.value, phoneError = null, submissionError = null)
            is LoginAction.PasswordChanged -> mutableState.value = mutableState.value.copy(password = action.value, passwordError = null, submissionError = null)
            LoginAction.Submit -> validate()
            LoginAction.ForgotPassword -> emit(LoginEvent.OpenForgotPassword)
            LoginAction.Register -> emit(LoginEvent.OpenRegistration)
        }
    }

    private fun validate() {
        when (val result = validateSignIn(SignInCredentials(state.value.phone, state.value.password))) {
            is Result.Success -> submit(result.data)
            is Result.Failure -> applyValidation(result.error)
        }
    }

    private fun submit(credentials: SignInCredentials) {
        if (state.value.isSubmitting) return
        mutableState.value = state.value.copy(isSubmitting = true, submissionError = null)
        viewModelScope.launch {
            when (val result = repository.signIn(credentials)) {
                is Result.Success -> {
                    mutableState.value = state.value.copy(isSubmitting = false)
                    eventChannel.send(LoginEvent.Authenticated)
                }
                is Result.Failure -> mutableState.value = state.value.copy(
                    isSubmitting = false,
                    submissionError = result.error.toSubmissionError(),
                )
            }
        }
    }

    private fun applyValidation(error: AuthError.Validation) {
        mutableState.value = mutableState.value.copy(
            phoneError = error.fields["phone"]?.toFieldError(),
            passwordError = error.fields["password"]?.toFieldError(),
        )
    }

    private fun emit(event: LoginEvent) { viewModelScope.launch { eventChannel.send(event) } }
}

private fun SignInValidationError.toFieldError() = when (this) {
    SignInValidationError.PHONE_REQUIRED, SignInValidationError.PASSWORD_REQUIRED -> LoginFieldError.REQUIRED
    SignInValidationError.PHONE_INVALID -> LoginFieldError.INVALID_PHONE
    SignInValidationError.PASSWORD_TOO_SHORT -> LoginFieldError.PASSWORD_TOO_SHORT
}

private fun AuthError.toSubmissionError() = when (this) {
    AuthError.InvalidCredentials -> LoginSubmissionError.INVALID_CREDENTIALS
    AuthError.Offline -> LoginSubmissionError.OFFLINE
    AuthError.RateLimited -> LoginSubmissionError.RATE_LIMITED
    else -> LoginSubmissionError.SERVER
}
