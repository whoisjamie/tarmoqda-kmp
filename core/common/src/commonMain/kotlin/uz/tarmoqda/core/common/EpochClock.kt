package uz.tarmoqda.core.common

/**
 * Injectable wall-clock supplier used by repositories for cache timestamps and staleness checks.
 *
 * Exists as a named type (rather than a bare `() -> Long`) so it can be bound unambiguously in
 * dependency injection; production binds the platform clock, tests bind a fixed value.
 */
fun interface EpochClock {
    fun now(): Long
}
