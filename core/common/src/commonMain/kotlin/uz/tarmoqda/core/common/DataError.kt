package uz.tarmoqda.core.common

/**
 * Canonical error taxonomy for the data layer.
 *
 * All repository and data-source operations return [Result]<T, [DataError]> instead of
 * throwing exceptions. Presentation maps each variant to a localized, user-safe message;
 * raw error details never escape to the UI.
 *
 * Subtypes are split by origin:
 * - [Network] — failures originating from Ktor HTTP calls.
 * - [Local] — failures originating from Room / local file operations.
 */
sealed interface DataError : Error {

    /** Errors originating from remote HTTP / Ktor operations. */
    enum class Network : DataError {
        BAD_REQUEST, TIMEOUT, UNAUTHORIZED, FORBIDDEN, NOT_FOUND, CONFLICT,
        RATE_LIMITED, OFFLINE, PAYLOAD_TOO_LARGE, SERVER, SERIALIZATION, CANCELLED, UNKNOWN
    }

    /** Errors originating from local persistence (Room, filesystem). */
    enum class Local : DataError { DISK_FULL, NOT_FOUND, CORRUPT, UNKNOWN }
}

