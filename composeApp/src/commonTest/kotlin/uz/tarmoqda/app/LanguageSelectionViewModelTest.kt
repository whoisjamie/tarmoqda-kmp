package uz.tarmoqda.app

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.AppPreferencesSnapshot
import uz.tarmoqda.core.preferences.ThemeMode

class LanguageSelectionViewModelTest {
    @Test
    fun firstRunRequiresAnExplicitLanguageChoice() {
        val viewModel = LanguageSelectionViewModel(FakeAppPreferences())

        assertNull(viewModel.state.value.selected)

        viewModel.select(AppLanguage.ENGLISH)

        assertEquals(AppLanguage.ENGLISH, viewModel.state.value.selected)
    }
}

private class FakeAppPreferences : AppPreferences {
    override suspend fun read() = AppPreferencesSnapshot()
    override suspend fun setLanguage(code: String?) = Unit
    override suspend fun setThemeMode(mode: ThemeMode) = Unit
    override suspend fun setOnboardingComplete(complete: Boolean) = Unit
}
