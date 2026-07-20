package uz.tarmoqda.core.common

/**
 * Hook into platform crash-reporting infrastructure (Firebase Crashlytics on Android).
 *
 * Fatal/uncaught crashes are captured automatically by the platform SDK once configured —
 * this interface only covers the one thing that needs an explicit call: correlating crash
 * reports with the signed-in account. Bound per-platform, matching [uz.tarmoqda.core.platform]
 * conventions (a no-op on platforms without a reporting pipeline wired up yet).
 */
fun interface CrashReporter {
    /** Associates subsequent crash reports with [id]; pass `null` to clear the association (sign-out). */
    fun identify(id: String?)
}
