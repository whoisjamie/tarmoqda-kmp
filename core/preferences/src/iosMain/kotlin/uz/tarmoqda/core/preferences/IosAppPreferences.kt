package uz.tarmoqda.core.preferences

import platform.Foundation.NSUserDefaults

/**
 * iOS implementation of [AppPreferences] backed by [NSUserDefaults]. Values are plain
 * (unencrypted) — nothing stored here is sensitive.
 */
class IosAppPreferences(
    private val defaults: NSUserDefaults = NSUserDefaults.standardUserDefaults,
) : AppPreferences {
    override suspend fun read(): AppPreferencesSnapshot = AppPreferencesSnapshot(
        languageCode = defaults.stringForKey(LANGUAGE),
        themeMode = parseThemeMode(defaults.stringForKey(THEME)),
        onboardingComplete = defaults.boolForKey(ONBOARDING_COMPLETE),
    )

    override suspend fun setLanguage(code: String?) {
        if (code == null) defaults.removeObjectForKey(LANGUAGE) else defaults.setObject(code, LANGUAGE)
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        defaults.setObject(mode.name, THEME)
    }

    override suspend fun setOnboardingComplete(complete: Boolean) {
        defaults.setBool(complete, ONBOARDING_COMPLETE)
    }

    private companion object {
        const val LANGUAGE = "tarmoqda.preferences.language"
        const val THEME = "tarmoqda.preferences.theme"
        const val ONBOARDING_COMPLETE = "tarmoqda.preferences.onboarding_complete"
    }
}
