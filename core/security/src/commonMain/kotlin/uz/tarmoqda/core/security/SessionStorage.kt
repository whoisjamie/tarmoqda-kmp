package uz.tarmoqda.core.security

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Represents the persisted credentials of an authenticated session.
 *
 * @property accessToken The JSON Web Token (JWT) used to authorize outgoing API requests.
 * @property refreshToken The long-lived token used to obtain new access tokens when they expire.
 * @property userId Optional backend identifier of the candidate account, used as the account-isolation key for caching.
 */
data class StoredSession(val accessToken: String, val refreshToken: String, val userId: String? = null) {
    override fun toString(): String = "StoredSession(accessToken=[MASKED], refreshToken=[MASKED], userId=$userId)"
}

/**
 * Contract for a secure persistent storage engine handling candidate tokens and scopes.
 *
 * Platform-specific implementations must guarantee that tokens are encrypted at rest using
 * hardware-backed security (e.g. Android Keystore, iOS Keychain) and are excluded from insecure backups.
 */
interface SessionStorage {
    /**
     * Reads the current session credentials from secure storage.
     * @return The stored session if authenticated, or null otherwise.
     */
    suspend fun read(): StoredSession?

    /**
     * Persists new session credentials into secure storage.
     * @param session The session credentials to store.
     */
    suspend fun write(session: StoredSession)

    /**
     * Removes the active session credentials from secure storage during logout or invalidation.
     */
    suspend fun clear()
}

/**
 * Reasons why an active user session might be declared invalid, necessitating a logout.
 */
enum class SessionInvalidationReason { 
    /** The refresh token was rejected by the server (e.g. expired, revoked, or rotated). */
    REFRESH_REJECTED, 
    
    /** The token response payload was malformed or missing required claims. */
    REFRESH_MALFORMED 
}

/**
 * A thread-safe, application-wide event bus for broadcasting session invalidation signals.
 *
 * Facilitates decoupled communication between the low-level network layer (which detects expired sessions)
 * and the app navigation controller (which reacts by redirecting the user to the login screen).
 */
class SessionInvalidationBus {
    private val mutableEvents = MutableSharedFlow<SessionInvalidationReason>(extraBufferCapacity = 1)
    
    /** Replay-safe stream of invalidation events. */
    val events: SharedFlow<SessionInvalidationReason> = mutableEvents.asSharedFlow()

    /**
     * Dispatches an invalidation event.
     * @param reason The trigger reason for invalidation.
     */
    fun notify(reason: SessionInvalidationReason) {
        mutableEvents.tryEmit(reason)
    }
}

/**
 * Contract for securely storing a unique, persistent hardware/device identifier.
 *
 * Used for tracking authorization scopes and push notifications. Must utilize Android Keystore
 * or iOS Keychain implementations for encryption.
 */
interface DeviceIdentifierStorage {
    /** Reads the persisted device identifier. */
    suspend fun readDeviceId(): String?
    
    /** Persists a newly generated device identifier. */
    suspend fun writeDeviceId(value: String)
}

