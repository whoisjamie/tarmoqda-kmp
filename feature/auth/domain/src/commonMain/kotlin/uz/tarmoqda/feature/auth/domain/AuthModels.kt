package uz.tarmoqda.feature.auth.domain

import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Error
import uz.tarmoqda.core.common.Result

data class AuthSession(val userId: String? = null, val accessToken: String, val refreshToken: String)

data class SignInCredentials(val phone: String, val password: String)
data class AccountDetails(
    val phone: String,
    val firstName: String,
    val lastName: String,
    val username: String,
    val password: String,
)

enum class SignInValidationError : Error { PHONE_REQUIRED, PHONE_INVALID, PASSWORD_REQUIRED, PASSWORD_TOO_SHORT }
enum class AccountValidationError : Error { REQUIRED, USERNAME_INVALID, PASSWORD_TOO_SHORT }

interface AuthRepository {
    suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError>
    suspend fun requestSignupOtp(phone: String): EmptyResult<AuthError>
    suspend fun verifySignupOtp(phone: String, otp: String): EmptyResult<AuthError>
    suspend fun resendSignupOtp(phone: String): EmptyResult<AuthError>
    suspend fun isUsernameAvailable(username: String): Result<Boolean, AuthError>
    suspend fun createAccount(details: AccountDetails): Result<AuthSession, AuthError>
    suspend fun requestPasswordReset(phone: String): EmptyResult<AuthError>
    suspend fun verifyPasswordResetOtp(phone: String, otp: String): EmptyResult<AuthError>
    suspend fun resetPassword(phone: String, password: String): EmptyResult<AuthError>
    suspend fun signOut(): EmptyResult<AuthError>
    suspend fun restoreSession(): Result<AuthSession?, AuthError>
}

sealed interface AuthError : Error {
    data class Validation(val fields: Map<String, SignInValidationError>) : AuthError
    data class AccountValidation(val fields: Map<String, AccountValidationError>) : AuthError
    data object InvalidCredentials : AuthError
    data object PhoneAlreadyRegistered : AuthError
    data object InvalidOtp : AuthError
    data object ExpiredOtp : AuthError
    data object UsernameTaken : AuthError
    data object Offline : AuthError
    data object RateLimited : AuthError
    data object Server : AuthError
    data object Unknown : AuthError
}
