package uz.tarmoqda.core.preferences

/** Candidate's preferred appearance. [SYSTEM] follows the OS light/dark setting. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/**
 * Snapshot of persisted, non-secret app preferences.
 *
 * @property languageCode BCP-47-ish language tag (e.g. "uz", "ru", "en"). `null` means the app
 *   follows the device's system locale rather than an explicit in-app override.
 * @property themeMode Persisted appearance choice; defaults to [ThemeMode.SYSTEM].
 * @property onboardingComplete Whether the first-run flow (language selection, welcome) has
 *   already been shown on this device.
 */
data class AppPreferencesSnapshot(
    val languageCode: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val onboardingComplete: Boolean = false,
)

/**
 * Contract for persisting non-secret, device-local app preferences.
 *
 * Unlike [uz.tarmoqda.core.security.SessionStorage], nothing stored through this interface is
 * sensitive, so implementations use plain platform storage (SharedPreferences, NSUserDefaults)
 * rather than hardware-backed encryption.
 */
interface AppPreferences {
    /** Reads the current preferences snapshot. Returns defaults if nothing has been set yet. */
    suspend fun read(): AppPreferencesSnapshot

    /** Sets the in-app language override. Pass `null` to follow the system locale again. */
    suspend fun setLanguage(code: String?)

    /** Persists the candidate's chosen appearance mode. */
    suspend fun setThemeMode(mode: ThemeMode)

    /** Marks (or unmarks, for testing) the first-run onboarding flow as complete. */
    suspend fun setOnboardingComplete(complete: Boolean = true)
}

/** Parses a persisted [ThemeMode] name, falling back to [ThemeMode.SYSTEM] for unknown/legacy values. */
internal fun parseThemeMode(raw: String?): ThemeMode =
    raw?.let { name -> ThemeMode.entries.firstOrNull { it.name == name } } ?: ThemeMode.SYSTEM
