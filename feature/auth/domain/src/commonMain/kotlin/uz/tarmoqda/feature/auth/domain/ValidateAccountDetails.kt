package uz.tarmoqda.feature.auth.domain

import uz.tarmoqda.core.common.Result

/**
 * Pure validation use case for account-creation fields.
 *
 * Rules:
 * - First and last name must not be blank.
 * - Username must be 4–24 characters, lowercase letters, digits, or underscore only.
 * - Password must be at least 8 characters.
 *
 * Returns per-field errors keyed by field name, enabling inline form validation.
 */
class ValidateAccountDetails {
    /**
     * Validate [details] and return [Result.Success] if all fields pass,
     * or [Result.Failure] with a map of field-specific [AccountValidationError]s.
     */
    operator fun invoke(details: AccountDetails): Result<AccountDetails, AuthError.AccountValidation> {
        val errors = buildMap {
            if (details.firstName.isBlank()) put("firstName", AccountValidationError.REQUIRED)
            if (details.lastName.isBlank()) put("lastName", AccountValidationError.REQUIRED)
            if (!USERNAME.matches(details.username)) put("username", AccountValidationError.USERNAME_INVALID)
            if (details.password.length < 8) put("password", AccountValidationError.PASSWORD_TOO_SHORT)
        }
        return if (errors.isEmpty()) Result.Success(details) else Result.Failure(AuthError.AccountValidation(errors))
    }

    private companion object {
        /** Allowed username pattern: 4–24 lowercase ASCII letters, digits, or underscores — matches the backend contract. */
        val USERNAME = Regex("^[a-z0-9_]{4,24}$")
    }
}
