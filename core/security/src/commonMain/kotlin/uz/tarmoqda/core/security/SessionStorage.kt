package uz.tarmoqda.core.security

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

data class StoredSession(val accessToken: String, val refreshToken: String, val userId: String? = null)

interface SessionStorage {
    suspend fun read(): StoredSession?
    suspend fun write(session: StoredSession)
    suspend fun clear()
}

enum class SessionInvalidationReason { REFRESH_REJECTED, REFRESH_MALFORMED }

class SessionInvalidationBus {
    private val mutableEvents = MutableSharedFlow<SessionInvalidationReason>(extraBufferCapacity = 1)
    val events: SharedFlow<SessionInvalidationReason> = mutableEvents.asSharedFlow()

    fun notify(reason: SessionInvalidationReason) {
        mutableEvents.tryEmit(reason)
    }
}

/** Platform implementations must use Android Keystore or iOS Keychain. */
interface DeviceIdentifierStorage {
    suspend fun readDeviceId(): String?
    suspend fun writeDeviceId(value: String)
}
