package uz.tarmoqda.feature.settings.domain

data class AppMetadata(
    val versionName: String,
    val buildNumber: String,
    val platform: String,
    val environment: String,
)

data class SettingsCapabilities(
    val notificationPreferences: Boolean = false,
    val accountDeletion: Boolean = false,
)

data class DiagnosticSnapshot(
    val app: AppMetadata,
    val authenticated: Boolean,
) {
    /** Deliberately excludes identifiers, user content, endpoints, tokens and device details. */
    fun safeText(): String = buildString {
        appendLine("Tarmoqda diagnostics")
        appendLine("Version: ${app.versionName} (${app.buildNumber})")
        appendLine("Platform: ${app.platform}")
        appendLine("Environment: ${app.environment}")
        append("Session present: $authenticated")
    }
}
