/**
 * Auth domain models, repository contract, and error types.
 *
 * This file is the single source of truth for the auth feature's domain contract.
 * All data and presentation layers depend on these types; the domain itself has
 * no dependency on framework, network, or persistence details.
 */
package uz.tarmoqda.feature.auth.domain

import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Error
import uz.tarmoqda.core.common.Result

/**
 * Authenticated session returned after sign-in or account creation.
 *
 * @property userId Opaque account identifier. May be `null` if the backend did not include one
 *   in the token response; the data layer assigns a local scope ID in that case.
 * @property accessToken Short-lived JWT used for API authorization.
 * @property refreshToken Long-lived token used to obtain a new access token.
 */
data class AuthSession(val userId: String? = null, val accessToken: String, val refreshToken: String)

/** Phone + password pair submitted for sign-in. Phone may contain formatting characters. */
data class SignInCredentials(val phone: String, val password: String)
/**
 * User-provided fields for account creation.
 *
 * @property phone Digits-only Uzbek phone number (e.g. "998901234567").
 * @property firstName Given name, must not be blank.
 * @property lastName Family name, must not be blank.
 * @property username 3–30 alphanumeric/underscore handle, checked for uniqueness before submission.
 * @property password Must be at least 8 characters.
 */
data class AccountDetails(
    val phone: String,
    val firstName: String,
    val lastName: String,
    val username: String,
    val password: String,
)

/** Field-level validation failures for the sign-in form. */
enum class SignInValidationError : Error { PHONE_REQUIRED, PHONE_INVALID, PASSWORD_REQUIRED, PASSWORD_TOO_SHORT }

/** Field-level validation failures for the account creation form. */
enum class AccountValidationError : Error { REQUIRED, USERNAME_INVALID, PASSWORD_TOO_SHORT }

/**
 * Domain contract for all authentication operations.
 *
 * Implementations must:
 * - Persist tokens via [SessionStorage][uz.tarmoqda.core.security.SessionStorage] on successful auth.
 * - Clear local credentials **before** any network call during sign-out.
 * - Map all expected HTTP failures to typed [AuthError] variants (never throw).
 *
 * The single production implementation is `SecureAuthRepository` in the data layer.
 */
interface AuthRepository {
    /** Authenticate with phone + password. Persists session on success. */
    suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError>

    /** Request an OTP for phone-based registration. */
    suspend fun requestSignupOtp(phone: String): EmptyResult<AuthError>

    /** Verify the signup OTP code sent to [phone]. */
    suspend fun verifySignupOtp(phone: String, otp: String): EmptyResult<AuthError>

    /** Re-send the signup OTP to [phone]. */
    suspend fun resendSignupOtp(phone: String): EmptyResult<AuthError>

    /** Check whether [username] is available. Returns `false` for taken or invalid usernames. */
    suspend fun isUsernameAvailable(username: String): Result<Boolean, AuthError>

    /** Check whether [phone] is available (not already registered). */
    suspend fun isPhoneAvailable(phone: String): Result<Boolean, AuthError>

    /** Register a new account. Falls back to sign-in if the backend returns no tokens. */
    suspend fun createAccount(details: AccountDetails): Result<AuthSession, AuthError>

    /** Initiate the password-reset flow by sending an OTP to [phone]. */
    suspend fun requestPasswordReset(phone: String): EmptyResult<AuthError>

    /** Verify the password-reset OTP. */
    suspend fun verifyPasswordResetOtp(phone: String, otp: String): EmptyResult<AuthError>

    /** Set a new password for [phone] after OTP verification. */
    suspend fun resetPassword(phone: String, password: String): EmptyResult<AuthError>

    /** Clear local session and invalidate server-side tokens. */
    suspend fun signOut(): EmptyResult<AuthError>

    /** Restore an existing session from secure storage, or return `null` if none exists. */
    suspend fun restoreSession(): Result<AuthSession?, AuthError>
}

/**
 * Sealed hierarchy of auth-specific errors.
 *
 * Each variant maps to a distinct user-visible state in the presentation layer.
 * Presentation code maps these to localized strings; domain code never exposes raw messages.
 */
sealed interface AuthError : Error {
    /** Client-side sign-in validation failures keyed by field name. */
    data class Validation(val fields: Map<String, SignInValidationError>) : AuthError

    /** Client-side account-creation validation failures keyed by field name. */
    data class AccountValidation(val fields: Map<String, AccountValidationError>) : AuthError

    /** Wrong phone/password combination (HTTP 400/401/404). */
    data object InvalidCredentials : AuthError

    /** Phone number already has an account (HTTP 409 during signup). */
    data object PhoneAlreadyRegistered : AuthError

    /** OTP code does not match (HTTP 400/401/422). */
    data object InvalidOtp : AuthError

    /** OTP code has expired (HTTP 410). */
    data object ExpiredOtp : AuthError

    /** Chosen username is taken (HTTP 409 during account creation). */
    data object UsernameTaken : AuthError

    /** Network unreachable or request timed out. */
    data object Offline : AuthError

    /** Too many requests — the user should wait before retrying (HTTP 429). */
    data object RateLimited : AuthError

    /** Unrecoverable server error (5xx or unparseable success response). */
    data object Server : AuthError

    /** Catch-all for unexpected exceptions. */
    data object Unknown : AuthError
}
