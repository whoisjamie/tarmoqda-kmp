package uz.tarmoqda.feature.settings.presentation

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.AppPreferencesSnapshot
import uz.tarmoqda.core.preferences.ThemeMode

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test fun destructiveActionRequiresConfirmation() = runTest(dispatcher) {
        val viewModel = SettingsViewModel(FakePreferences())
        viewModel.onAction(SettingsAction.RequestLogout)
        assertTrue(viewModel.state.value.showLogoutConfirmation)
        viewModel.onAction(SettingsAction.DismissLogout)
        assertFalse(viewModel.state.value.showLogoutConfirmation)
    }

    @Test fun loadsPersistedLanguageOnInit() = runTest(dispatcher) {
        val viewModel = SettingsViewModel(FakePreferences(AppPreferencesSnapshot(languageCode = "ru")))
        advanceUntilIdle()
        assertEquals("ru", viewModel.state.value.languageCode)
    }

    @Test fun selectingLanguagePersistsAndClosesPicker() = runTest(dispatcher) {
        val preferences = FakePreferences()
        val viewModel = SettingsViewModel(preferences)
        advanceUntilIdle()
        viewModel.onAction(SettingsAction.ShowLanguagePicker)
        assertTrue(viewModel.state.value.showLanguagePicker)

        viewModel.onAction(SettingsAction.SelectLanguage("uz"))
        advanceUntilIdle()

        assertEquals("uz", viewModel.state.value.languageCode)
        assertFalse(viewModel.state.value.showLanguagePicker)
        assertEquals("uz", preferences.snapshot.languageCode)
    }

    @Test fun selectingSystemDefaultClearsTheOverride() = runTest(dispatcher) {
        val preferences = FakePreferences(AppPreferencesSnapshot(languageCode = "en"))
        val viewModel = SettingsViewModel(preferences)
        advanceUntilIdle()

        viewModel.onAction(SettingsAction.SelectLanguage(null))
        advanceUntilIdle()

        assertNull(viewModel.state.value.languageCode)
        assertNull(preferences.snapshot.languageCode)
    }
}

private class FakePreferences(var snapshot: AppPreferencesSnapshot = AppPreferencesSnapshot()) : AppPreferences {
    override suspend fun read(): AppPreferencesSnapshot = snapshot
    override suspend fun setLanguage(code: String?) { snapshot = snapshot.copy(languageCode = code) }
    override suspend fun setThemeMode(mode: ThemeMode) { snapshot = snapshot.copy(themeMode = mode) }
    override suspend fun setOnboardingComplete(complete: Boolean) { snapshot = snapshot.copy(onboardingComplete = complete) }
}
