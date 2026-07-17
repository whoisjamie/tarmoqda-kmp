package uz.tarmoqda.core.common

/** Severity for a single [AppLogger] entry. */
enum class AppLogLevel { DEBUG, INFO, WARN, ERROR }

/** Platform sink: Android `Log`, iOS `NSLog`. */
expect fun platformLog(level: AppLogLevel, tag: String, message: String)

/**
 * Minimal cross-platform logging facade for diagnosing app behavior during development.
 *
 * [enabled] must be turned off by the composition root in production builds — callers pass
 * already-sanitized messages, but the facade itself does not redact anything.
 */
object AppLogger {
    var enabled: Boolean = false

    fun d(tag: String, message: String) { if (enabled) platformLog(AppLogLevel.DEBUG, tag, message) }
    fun i(tag: String, message: String) { if (enabled) platformLog(AppLogLevel.INFO, tag, message) }
    fun w(tag: String, message: String) { if (enabled) platformLog(AppLogLevel.WARN, tag, message) }
    fun e(tag: String, message: String, throwable: Throwable? = null) {
        if (enabled) platformLog(AppLogLevel.ERROR, tag, if (throwable != null) "$message | ${throwable.message}" else message)
    }
}
