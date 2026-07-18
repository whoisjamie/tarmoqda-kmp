package uz.tarmoqda.feature.auth.data

import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.security.SessionStorage
import uz.tarmoqda.core.security.StoredSession
import uz.tarmoqda.feature.auth.domain.AuthError
import uz.tarmoqda.feature.auth.domain.AuthRepository
import uz.tarmoqda.feature.auth.domain.AuthSession
import uz.tarmoqda.feature.auth.domain.SignInCredentials
import uz.tarmoqda.feature.auth.domain.AccountDetails
import kotlin.random.Random

class SecureAuthRepository(
    private val remote: AuthRemoteDataSource,
    private val storage: SessionStorage,
    private val localAccountScope: () -> String = ::newLocalAccountScope,
) : AuthRepository {
    override suspend fun signIn(credentials: SignInCredentials): Result<AuthSession, AuthError> {
        val result = remote.signIn(credentials)
        if (result is Result.Success) {
            val scoped = result.data.withAccountScope()
            storage.write(StoredSession(scoped.accessToken, scoped.refreshToken, scoped.userId))
            return Result.Success(scoped)
        }
        return result
    }

    override suspend fun requestSignupOtp(phone: String) = remote.requestSignupOtp(phone)
    override suspend fun verifySignupOtp(phone: String, otp: String) = remote.verifySignupOtp(phone, otp)
    override suspend fun resendSignupOtp(phone: String) = remote.resendSignupOtp(phone)
    override suspend fun isUsernameAvailable(username: String) = remote.isUsernameAvailable(username)
    override suspend fun isPhoneAvailable(phone: String) = remote.isPhoneAvailable(phone)

    override suspend fun createAccount(details: AccountDetails): Result<AuthSession, AuthError> {
        val created = remote.createAccount(details)
        if (created is Result.Failure) return created
        val returnedSession = (created as Result.Success).data
        val sessionResult = if (returnedSession != null) Result.Success(returnedSession) else remote.signIn(SignInCredentials(details.phone, details.password))
        if (sessionResult is Result.Success) {
            val scoped = sessionResult.data.withAccountScope()
            storage.write(StoredSession(scoped.accessToken, scoped.refreshToken, scoped.userId))
            return Result.Success(scoped)
        }
        return sessionResult
    }
    override suspend fun requestPasswordReset(phone: String) = remote.requestPasswordReset(phone)
    override suspend fun verifyPasswordResetOtp(phone: String, otp: String) = remote.verifyPasswordResetOtp(phone, otp)
    override suspend fun resetPassword(phone: String, password: String) = remote.resetPassword(phone, password)

    override suspend fun signOut(): EmptyResult<AuthError> {
        val accessToken = storage.read()?.accessToken
        storage.clear()
        return remote.signOut(accessToken)
    }

    override suspend fun restoreSession(): Result<AuthSession?, AuthError> {
        val stored = storage.read() ?: return Result.Success(null)
        if (stored.accessToken.isBlank() && stored.refreshToken.isBlank()) {
            storage.clear()
            return Result.Success(null)
        }
        val userId = stored.userId?.takeIf(String::isNotBlank) ?: localAccountScope().also {
            storage.write(stored.copy(userId = it))
        }
        return Result.Success(AuthSession(userId = userId, accessToken = stored.accessToken, refreshToken = stored.refreshToken))
    }

    private fun AuthSession.withAccountScope(): AuthSession =
        if (userId.isNullOrBlank()) copy(userId = localAccountScope()) else this
}

private fun newLocalAccountScope(): String = buildString(32) {
    repeat(16) { append(Random.nextInt(256).toString(16).padStart(2, '0')) }
}
