package uz.tarmoqda.core.common

sealed interface DataError : Error {
    enum class Network : DataError {
        BAD_REQUEST, TIMEOUT, UNAUTHORIZED, FORBIDDEN, NOT_FOUND, CONFLICT,
        RATE_LIMITED, OFFLINE, PAYLOAD_TOO_LARGE, SERVER, SERIALIZATION, CANCELLED, UNKNOWN
    }

    enum class Local : DataError { DISK_FULL, NOT_FOUND, CORRUPT, UNKNOWN }
}

