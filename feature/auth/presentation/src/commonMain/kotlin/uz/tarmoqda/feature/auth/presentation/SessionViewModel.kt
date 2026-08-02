package uz.tarmoqda.feature.auth.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.withTimeoutOrNull
import uz.tarmoqda.core.common.AppLogger
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.feature.auth.domain.AuthRepository
import uz.tarmoqda.core.security.SessionInvalidationBus

private const val TAG = "TarmoqdaSession"

sealed interface SessionState {
    data object Restoring : SessionState
    data object Authenticated : SessionState
    data object Unauthenticated : SessionState
    data object Expired : SessionState
}

class SessionViewModel(
    private val repository: AuthRepository,
    invalidationBus: SessionInvalidationBus? = null,
    private val clearUserData: suspend () -> Unit = {},
    private val beforeSignOut: suspend () -> Unit = {},
) : ViewModel() {
    private val mutableState = MutableStateFlow<SessionState>(SessionState.Restoring)
    val state: StateFlow<SessionState> = mutableState.asStateFlow()
    private val mutableAccountId = MutableStateFlow<String?>(null)
    val accountId: StateFlow<String?> = mutableAccountId.asStateFlow()

    init {
        if (invalidationBus != null) viewModelScope.launch {
            invalidationBus.events.collect { reason ->
                AppLogger.w(TAG, "invalidation event received: $reason -> forcing SessionState.Expired")
                clearUserDataSafely()
                mutableAccountId.value = null
                mutableState.value = SessionState.Expired
            }
        }
        viewModelScope.launch {
            val restored = when (val result = repository.restoreSession()) {
                is Result.Success -> result.data?.let { session ->
                    mutableAccountId.value = session.userId
                    SessionState.Authenticated
                } ?: SessionState.Unauthenticated
                is Result.Failure -> {
                    AppLogger.w(TAG, "restoreSession failed: ${result.error}")
                    SessionState.Unauthenticated
                }
            }
            AppLogger.d(TAG, "restoreSession resolved to $restored")
            // An invalidation event racing this restore must win: never resurrect a session already declared expired.
            mutableState.update { current -> if (current == SessionState.Expired) current else restored }
        }
    }

    fun onAuthenticated() {
        viewModelScope.launch {
            val restored = repository.restoreSession()
            if (restored is Result.Success) mutableAccountId.value = restored.data?.userId
            AppLogger.d(TAG, "onAuthenticated: accountId=${mutableAccountId.value}")
            mutableState.value = SessionState.Authenticated
        }
    }

    fun signOut() {
        viewModelScope.launch {
            AppLogger.d(TAG, "signOut requested")
            // Push-token removal requires credentials that SecureAuthRepository clears at the
            // beginning of signOut. Bound this best-effort preflight so logout remains responsive.
            withTimeoutOrNull(2_000L) {
                try {
                    beforeSignOut()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // Local sign-out remains authoritative when remote token cleanup fails.
                }
            }
            // SecureAuthRepository clears local credentials before its first network suspension.
            // The remote invalidation may continue without delaying cache removal or navigation.
            launch(start = CoroutineStart.UNDISPATCHED) { repository.signOut() }
            clearUserDataSafely()
            mutableAccountId.value = null
            mutableState.value = SessionState.Unauthenticated
        }
    }

    private suspend fun clearUserDataSafely() {
        try {
            clearUserData()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // Session transition must still complete; account-keyed caches remain inaccessible.
        }
    }
}
