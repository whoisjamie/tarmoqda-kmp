package uz.tarmoqda.feature.notifications.domain

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result

/**
 * A platform push token paired with the wire value the backend expects for it.
 *
 * @property token The FCM (Android) or APNs (iOS) registration token.
 * @property platform Backend wire value: `"android"` or `"ios"`.
 */
data class PushToken(val token: String, val platform: String)

/**
 * Platform hook that yields the device's current push token.
 *
 * Returns `null` when push is unavailable — no Firebase configuration on Android,
 * or on iOS where the backend has no APNs sender yet. A null token simply means
 * nothing is registered; it is never an error.
 */
fun interface PushTokenProvider {
    suspend fun current(): PushToken?
}

/**
 * Repository contract for registering the device push token with the backend.
 *
 * Maps to `PUT /client/me/push`; the backend scopes the write to the calling
 * device via the verified JWT, so only the token itself crosses the wire.
 */
interface PushRegistrationRepository {
    suspend fun register(token: PushToken): Result<Unit, DataError.Network>

    /**
     * Drops this device's registered token (`DELETE /client/me/push`), so a signed-out device
     * stops receiving pushes meant for the account that just signed out.
     */
    suspend fun unregister(): Result<Unit, DataError.Network>
}

/**
 * Coordinates push-token registration so it happens exactly when needed:
 * on sign-in/session restore ([sync]) and on FCM token rotation ([onTokenRotated]).
 *
 * Registration is fire-and-forget — failures (including 404 while the backend
 * endpoint is not deployed yet) are swallowed and retried on the next [sync]
 * because nothing user-visible depends on it. Successful registrations are
 * deduplicated per account+token, and the dedup key includes the account so a
 * re-login under a different account re-registers the same device token.
 */
class PushRegistrar(
    private val provider: PushTokenProvider,
    private val repository: PushRegistrationRepository,
) {
    private val mutex = Mutex()
    private var registered: Pair<String, String>? = null

    /** Registers the current token for [accountId] unless that exact pair already succeeded. */
    suspend fun sync(accountId: String) {
        if (accountId.isBlank()) return
        mutex.withLock {
            val token = provider.current() ?: return
            if (registered == accountId to token.token) return
            if (repository.register(token) is Result.Success) registered = accountId to token.token
        }
    }

    /** Clears the dedup state and immediately re-registers for [accountId] after FCM rotates the token. */
    suspend fun onTokenRotated(accountId: String) {
        mutex.withLock { registered = null }
        sync(accountId)
    }

    /**
     * Drops the device's token registration on sign-out. Only makes the network call when this
     * process actually registered a token (`registered != null`) — a device that was never
     * registered this session has nothing to drop, so a fresh unauthenticated launch stays silent.
     */
    suspend fun clear() {
        mutex.withLock {
            if (registered != null) {
                runCatching { repository.unregister() }
                registered = null
            }
        }
    }
}
