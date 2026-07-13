package uz.tarmoqda.feature.auth.domain

import uz.tarmoqda.core.common.Result

class ValidateSignIn {
    operator fun invoke(credentials: SignInCredentials): Result<SignInCredentials, AuthError.Validation> {
        val errors = buildMap {
            val digits = credentials.phone.filter(Char::isDigit)
            when {
                credentials.phone.isBlank() -> put("phone", SignInValidationError.PHONE_REQUIRED)
                digits.length != 12 || !digits.startsWith("998") -> put("phone", SignInValidationError.PHONE_INVALID)
            }
            when {
                credentials.password.isBlank() -> put("password", SignInValidationError.PASSWORD_REQUIRED)
                credentials.password.length < 8 -> put("password", SignInValidationError.PASSWORD_TOO_SHORT)
            }
        }
        return if (errors.isEmpty()) Result.Success(credentials) else Result.Failure(AuthError.Validation(errors))
    }
}
