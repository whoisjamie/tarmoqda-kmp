package uz.tarmoqda.core.security

/**
 * Contract for persisting the app's self-generated device fingerprint.
 *
 * The backend binds every issued access/refresh token to whatever `deviceid` value was sent when
 * the token was minted; every subsequent protected request must resend that exact value, or the
 * request fails with `403 DEVICE_MISMATCH` (see docs/API_CONTRACTS.md, "Session refresh", and the
 * backend's `docs/00-overview.md`, "Device ID"). The value is not a credential — it is an opaque
 * per-install identifier reused across sessions and accounts on the same device — so
 * implementations use plain platform storage rather than hardware-backed encryption.
 */
interface DeviceIdStorage {
    /** Returns the persisted device id, generating and persisting a new one on first call. */
    suspend fun deviceId(): String
}
