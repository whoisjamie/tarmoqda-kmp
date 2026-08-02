package uz.tarmoqda.core.common

/**
 * Maps every element or returns `null` when any element cannot be mapped.
 *
 * Remote list payloads use this to avoid presenting a partially decoded successful response.
 */
inline fun <T, R : Any> Iterable<T>.mapAllOrNull(transform: (T) -> R?): List<R>? {
    val result = mutableListOf<R>()
    for (item in this) {
        result += transform(item) ?: return null
    }
    return result
}
