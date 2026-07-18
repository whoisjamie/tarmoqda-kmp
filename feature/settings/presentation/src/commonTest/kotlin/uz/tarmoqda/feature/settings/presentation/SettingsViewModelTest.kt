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
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.EmptyResult
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.AppPreferencesSnapshot
import uz.tarmoqda.core.preferences.ThemeMode
import uz.tarmoqda.feature.settings.domain.AccountMutationError
import uz.tarmoqda.feature.settings.domain.AccountProfile
import uz.tarmoqda.feature.settings.domain.AccountRepository
import uz.tarmoqda.feature.settings.domain.NotificationPreferences

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test fun destructiveActionRequiresConfirmation() = runTest(dispatcher) {
        val viewModel = SettingsViewModel(FakePreferences(), FakeAccountRepository())
        viewModel.onAction(SettingsAction.RequestLogout)
        assertTrue(viewModel.state.value.showLogoutConfirmation)
        viewModel.onAction(SettingsAction.DismissLogout)
        assertFalse(viewModel.state.value.showLogoutConfirmation)
    }

    @Test fun loadsPersistedLanguageOnInit() = runTest(dispatcher) {
        val viewModel = SettingsViewModel(FakePreferences(AppPreferencesSnapshot(languageCode = "ru")), FakeAccountRepository())
        advanceUntilIdle()
        assertEquals("ru", viewModel.state.value.languageCode)
    }

    @Test fun selectingLanguagePersistsAndClosesPicker() = runTest(dispatcher) {
        val preferences = FakePreferences()
        val viewModel = SettingsViewModel(preferences, FakeAccountRepository())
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
        val viewModel = SettingsViewModel(preferences, FakeAccountRepository())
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

private class FakeAccountRepository(
    private var account: AccountProfile = AccountProfile(email = null, notificationPreferences = NotificationPreferences()),
) : AccountRepository {
    override suspend fun fetch(): Result<AccountProfile, DataError.Network> = Result.Success(account)
    override suspend fun update(profile: AccountProfile): EmptyResult<AccountMutationError> {
        account = profile
        return Result.Success(Unit)
    }
}
