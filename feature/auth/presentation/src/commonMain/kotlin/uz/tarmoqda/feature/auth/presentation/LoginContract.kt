package uz.tarmoqda.feature.auth.presentation

data class LoginState(
    val phone: String = "+998 ",
    val password: String = "",
    val phoneError: LoginFieldError? = null,
    val passwordError: LoginFieldError? = null,
    val submissionError: LoginSubmissionError? = null,
    val isSubmitting: Boolean = false,
)

enum class LoginFieldError { REQUIRED, INVALID_PHONE, PASSWORD_TOO_SHORT }
enum class LoginSubmissionError { INVALID_CREDENTIALS, OFFLINE, RATE_LIMITED, SERVER }

sealed interface LoginAction {
    data class PhoneChanged(val value: String) : LoginAction
    data class PasswordChanged(val value: String) : LoginAction
    data object Submit : LoginAction
    data object ForgotPassword : LoginAction
    data object Register : LoginAction
}

sealed interface LoginEvent {
    data object Authenticated : LoginEvent
    data object OpenForgotPassword : LoginEvent
    data object OpenRegistration : LoginEvent
}
