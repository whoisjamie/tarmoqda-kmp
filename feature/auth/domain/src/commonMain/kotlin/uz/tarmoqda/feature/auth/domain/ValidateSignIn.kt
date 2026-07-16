package uz.tarmoqda.feature.auth.domain

import uz.tarmoqda.core.common.Result

/**
 * Pure validation use case for sign-in credentials.
 *
 * Rules:
 * - Phone must contain exactly 12 digits starting with "998" (Uzbek country code).
 * - Password must be at least 8 characters.
 *
 * Returns per-field errors keyed by field name ("phone", "password"), allowing
 * the UI to display inline validation without a network round-trip.
 */
class ValidateSignIn {
    /**
     * Validate [credentials] and return [Result.Success] with the same credentials if valid,
     * or [Result.Failure] with a field-error map if not.
     */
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
