package uz.tarmoqda.core.preferences

import kotlin.test.Test
import kotlin.test.assertEquals

class AppPreferencesTest {
    @Test
    fun defaultSnapshotFollowsSystemLanguageAndTheme() {
        val snapshot = AppPreferencesSnapshot()
        assertEquals(null, snapshot.languageCode)
        assertEquals(ThemeMode.SYSTEM, snapshot.themeMode)
        assertEquals(false, snapshot.onboardingComplete)
    }

    @Test
    fun parseThemeModeRoundTripsKnownValues() {
        ThemeMode.entries.forEach { mode -> assertEquals(mode, parseThemeMode(mode.name)) }
    }

    @Test
    fun parseThemeModeFallsBackToSystemForUnknownOrMissingValues() {
        assertEquals(ThemeMode.SYSTEM, parseThemeMode(null))
        assertEquals(ThemeMode.SYSTEM, parseThemeMode("SOME_FUTURE_VALUE"))
    }
}
