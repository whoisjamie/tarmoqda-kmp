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
import uz.tarmoqda.feature.auth.domain.*

enum class UsernameAvailability { IDLE, CHECKING, AVAILABLE, TAKEN }

data class CreateAccountState(
    val firstName: String = "",
    val lastName: String = "",
    val username: String = "",
    val password: String = "",
    val usernameAvailability: UsernameAvailability = UsernameAvailability.IDLE,
    val fieldErrors: Map<String, AccountValidationError> = emptyMap(),
    val submissionError: CreateAccountError? = null,
    val isSubmitting: Boolean = false,
)

enum class CreateAccountError { USERNAME_TAKEN, OFFLINE, RATE_LIMITED, SERVER }
sealed interface CreateAccountAction {
    data class FirstNameChanged(val value: String) : CreateAccountAction
    data class LastNameChanged(val value: String) : CreateAccountAction
    data class UsernameChanged(val value: String) : CreateAccountAction
    data class PasswordChanged(val value: String) : CreateAccountAction
    data object Submit : CreateAccountAction
}
sealed interface CreateAccountEvent { data object Authenticated : CreateAccountEvent }

class CreateAccountViewModel(
    private val phone: String,
    private val repository: AuthRepository,
    private val validate: ValidateAccountDetails = ValidateAccountDetails(),
) : ViewModel() {
    private val mutableState = MutableStateFlow(CreateAccountState())
    val state = mutableState.asStateFlow()
    private val eventsChannel = Channel<CreateAccountEvent>(Channel.BUFFERED)
    val events = eventsChannel.receiveAsFlow()
    private var usernameCheckJob: Job? = null

    fun onAction(action: CreateAccountAction) {
        when (action) {
            is CreateAccountAction.FirstNameChanged -> update { copy(firstName = action.value, fieldErrors = fieldErrors - "firstName", submissionError = null) }
            is CreateAccountAction.LastNameChanged -> update { copy(lastName = action.value, fieldErrors = fieldErrors - "lastName", submissionError = null) }
            is CreateAccountAction.UsernameChanged -> onUsernameChanged(action.value)
            is CreateAccountAction.PasswordChanged -> update { copy(password = action.value, fieldErrors = fieldErrors - "password", submissionError = null) }
            CreateAccountAction.Submit -> submit()
        }
    }

    private fun onUsernameChanged(raw: String) {
        val normalized = raw.lowercase().filter { it.isDigit() || it in 'a'..'z' || it == '_' }.take(24)
        usernameCheckJob?.cancel()
        update { copy(username = normalized, fieldErrors = fieldErrors - "username", submissionError = null, usernameAvailability = UsernameAvailability.IDLE) }
        if (normalized.length !in 4..24) return
        usernameCheckJob = viewModelScope.launch {
            delay(400.milliseconds)
            update { copy(usernameAvailability = UsernameAvailability.CHECKING) }
            when (val result = repository.isUsernameAvailable(normalized)) {
                is Result.Success -> if (state.value.username == normalized) {
                    update { copy(usernameAvailability = if (result.data) UsernameAvailability.AVAILABLE else UsernameAvailability.TAKEN) }
                }
                is Result.Failure -> if (state.value.username == normalized) {
                    update { copy(usernameAvailability = UsernameAvailability.IDLE) }
                }
            }
        }
    }

    private fun submit() {
        if (state.value.isSubmitting) return
        val details = AccountDetails(phone, state.value.firstName.trim(), state.value.lastName.trim(), state.value.username.trim(), state.value.password)
        when (val validation = validate(details)) {
            is Result.Failure -> update { copy(fieldErrors = validation.error.fields) }
            is Result.Success -> create(validation.data)
        }
    }

    private fun create(details: AccountDetails) {
        update { copy(isSubmitting = true, submissionError = null) }
        viewModelScope.launch {
            when (val available = repository.isUsernameAvailable(details.username)) {
                is Result.Failure -> fail(available.error)
                is Result.Success -> if (!available.data) {
                    update { copy(isSubmitting = false, submissionError = CreateAccountError.USERNAME_TAKEN) }
                } else when (val created = repository.createAccount(details)) {
                    is Result.Success -> { update { copy(isSubmitting = false) }; eventsChannel.send(CreateAccountEvent.Authenticated) }
                    is Result.Failure -> fail(created.error)
                }
            }
        }
    }

    private fun fail(error: AuthError) = update { copy(isSubmitting = false, submissionError = error.toCreateAccountError()) }
    private fun update(block: CreateAccountState.() -> CreateAccountState) { mutableState.value = state.value.block() }
}

private fun AuthError.toCreateAccountError() = when (this) {
    AuthError.UsernameTaken -> CreateAccountError.USERNAME_TAKEN
    AuthError.Offline -> CreateAccountError.OFFLINE
    AuthError.RateLimited -> CreateAccountError.RATE_LIMITED
    else -> CreateAccountError.SERVER
}
