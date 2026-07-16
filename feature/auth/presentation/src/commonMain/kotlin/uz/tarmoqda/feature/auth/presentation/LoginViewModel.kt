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

/**
 * ViewModel driving the sign-in screen logic, adhering to the UDF (Unidirectional Data Flow) pattern.
 *
 * Exposes a single, read-only [state] flow representing the UI state, receives user actions via [onAction],
 * and dispatches single-shot navigation or UI events via the [events] channel.
 *
 * @param repository The repository managing authentication transactions.
 * @param validateSignIn Use case validating credentials locally prior to submitting API calls.
 */
class LoginViewModel(
    private val repository: AuthRepository,
    private val validateSignIn: ValidateSignIn = ValidateSignIn(),
) : ViewModel() {
    private val mutableState = MutableStateFlow(LoginState())
    
    /** Read-only state flow observed by the Compose UI layer. */
    val state: StateFlow<LoginState> = mutableState.asStateFlow()

    private val eventChannel = Channel<LoginEvent>(Channel.BUFFERED)
    
    /** One-time event stream (e.g. navigation events) consumed exactly once in the UI. */
    val events = eventChannel.receiveAsFlow()

    /**
     * Handles incoming actions triggered by the candidate interacting with the UI.
     */
    fun onAction(action: LoginAction) {
        when (action) {
            is LoginAction.PhoneChanged -> mutableState.value = mutableState.value.copy(phone = action.value, phoneError = null, submissionError = null)
            is LoginAction.PasswordChanged -> mutableState.value = mutableState.value.copy(password = action.value, passwordError = null, submissionError = null)
            LoginAction.Submit -> validate()
            LoginAction.ForgotPassword -> emit(LoginEvent.OpenForgotPassword)
            LoginAction.Register -> emit(LoginEvent.OpenRegistration)
        }
    }

    /**
     * Validates credentials locally before initiating a network request.
     */
    private fun validate() {
        when (val result = validateSignIn(SignInCredentials(state.value.phone, state.value.password))) {
            is Result.Success -> submit(result.data)
            is Result.Failure -> applyValidation(result.error)
        }
    }

    /**
     * Dispatches the sign-in request to the backend repository.
     */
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

    /**
     * Maps local validation failures back into the UI state field errors.
     */
    private fun applyValidation(error: AuthError.Validation) {
        mutableState.value = mutableState.value.copy(
            phoneError = error.fields["phone"]?.toFieldError(),
            passwordError = error.fields["password"]?.toFieldError(),
        )
    }

    private fun emit(event: LoginEvent) { 
        viewModelScope.launch { eventChannel.send(event) } 
    }
}

/** Helper extension to map domain validation errors to UI field-level errors. */
private fun SignInValidationError.toFieldError() = when (this) {
    SignInValidationError.PHONE_REQUIRED, SignInValidationError.PASSWORD_REQUIRED -> LoginFieldError.REQUIRED
    SignInValidationError.PHONE_INVALID -> LoginFieldError.INVALID_PHONE
    SignInValidationError.PASSWORD_TOO_SHORT -> LoginFieldError.PASSWORD_TOO_SHORT
}

/** Helper extension to map repository exceptions/errors to UI submission errors. */
private fun AuthError.toSubmissionError() = when (this) {
    AuthError.InvalidCredentials -> LoginSubmissionError.INVALID_CREDENTIALS
    AuthError.Offline -> LoginSubmissionError.OFFLINE
    AuthError.RateLimited -> LoginSubmissionError.RATE_LIMITED
    else -> LoginSubmissionError.SERVER
}

