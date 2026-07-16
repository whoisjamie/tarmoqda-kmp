package uz.tarmoqda.core.common

/**
 * Marker interface for typed error variants.
 *
 * Implemented by [DataError] and any feature-specific error hierarchies.
 * Using a marker (instead of `Throwable`) keeps expected failures off the exception path
 * and forces callers to handle errors structurally.
 */
interface Error

/**
 * A discriminated union representing either a successful [Success] value or
 * a typed [Failure] error.
 *
 * This is the canonical return type for all data-layer operations in Tarmoqda.
 * Unlike Kotlin's stdlib `Result`, it carries a typed error channel so that
 * consumers can exhaustively match on [DataError] variants.
 *
 * @param D the success payload type.
 * @param E the error type, constrained to [Error].
 */
sealed interface Result<out D, out E : Error> {
    data class Success<out D>(val data: D) : Result<D, Nothing>
    data class Failure<out E : Error>(val error: E) : Result<Nothing, E>
}

/** Convenience alias for operations that succeed with [Unit] (e.g. write/delete). */
typealias EmptyResult<E> = Result<Unit, E>

/**
 * Transforms the success payload while preserving a [Failure] unchanged.
 *
 * @param transform mapping applied only when `this` is [Result.Success].
 * @return a new [Result] with the mapped payload, or the original failure.
 */
inline fun <T, E : Error, R> Result<T, E>.map(transform: (T) -> R): Result<R, E> =
    when (this) {
        is Result.Failure -> this
        is Result.Success -> Result.Success(transform(data))
    }

/**
 * Executes [action] only when `this` is [Result.Success], then returns `this` unchanged.
 * Useful for side-effects like logging or analytics without breaking the chain.
 */
inline fun <T, E : Error> Result<T, E>.onSuccess(action: (T) -> Unit): Result<T, E> =
    apply { if (this is Result.Success) action(data) }

/**
 * Executes [action] only when `this` is [Result.Failure], then returns `this` unchanged.
 * Useful for side-effects like error reporting without breaking the chain.
 */
inline fun <T, E : Error> Result<T, E>.onFailure(action: (E) -> Unit): Result<T, E> =
    apply { if (this is Result.Failure) action(error) }

/** Discards the success payload, converting any [Result] into an [EmptyResult]. */
fun <T, E : Error> Result<T, E>.asEmptyResult(): EmptyResult<E> = map { Unit }


