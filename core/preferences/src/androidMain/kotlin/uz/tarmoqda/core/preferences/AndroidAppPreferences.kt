package uz.tarmoqda.core.preferences

import android.content.Context

/**
 * Android implementation of [AppPreferences] backed by a private [android.content.SharedPreferences]
 * file. Values are plain (unencrypted) — nothing stored here is sensitive.
 */
class AndroidAppPreferences(context: Context) : AppPreferences {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    override suspend fun read(): AppPreferencesSnapshot = AppPreferencesSnapshot(
        languageCode = preferences.getString(LANGUAGE, null),
        themeMode = parseThemeMode(preferences.getString(THEME, null)),
        onboardingComplete = preferences.getBoolean(ONBOARDING_COMPLETE, false),
    )

    override suspend fun setLanguage(code: String?) {
        preferences.edit().apply {
            if (code == null) remove(LANGUAGE) else putString(LANGUAGE, code)
        }.apply()
    }

    override suspend fun setThemeMode(mode: ThemeMode) {
        preferences.edit().putString(THEME, mode.name).apply()
    }

    override suspend fun setOnboardingComplete(complete: Boolean) {
        preferences.edit().putBoolean(ONBOARDING_COMPLETE, complete).apply()
    }

    private companion object {
        const val PREFERENCES = "tarmoqda_app_preferences_v1"
        const val LANGUAGE = "language"
        const val THEME = "theme"
        const val ONBOARDING_COMPLETE = "onboarding_complete"
    }
}
