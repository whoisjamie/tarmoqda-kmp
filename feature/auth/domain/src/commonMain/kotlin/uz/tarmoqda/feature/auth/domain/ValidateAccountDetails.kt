package uz.tarmoqda.feature.auth.domain

import uz.tarmoqda.core.common.Result

class ValidateAccountDetails {
    operator fun invoke(details: AccountDetails): Result<AccountDetails, AuthError.AccountValidation> {
        val errors = buildMap {
            if (details.firstName.isBlank()) put("firstName", AccountValidationError.REQUIRED)
            if (details.lastName.isBlank()) put("lastName", AccountValidationError.REQUIRED)
            if (!USERNAME.matches(details.username)) put("username", AccountValidationError.USERNAME_INVALID)
            if (details.password.length < 8) put("password", AccountValidationError.PASSWORD_TOO_SHORT)
        }
        return if (errors.isEmpty()) Result.Success(details) else Result.Failure(AuthError.AccountValidation(errors))
    }

    private companion object { val USERNAME = Regex("^[a-zA-Z0-9_]{3,30}$") }
}
