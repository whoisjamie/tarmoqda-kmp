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
import uz.tarmoqda.feature.settings.domain.SupportError
import uz.tarmoqda.feature.settings.domain.SupportField
import uz.tarmoqda.feature.settings.domain.SupportRepository

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    @BeforeTest fun setUp() { Dispatchers.setMain(dispatcher) }
    @AfterTest fun tearDown() { Dispatchers.resetMain() }

    @Test fun destructiveActionRequiresConfirmation() = runTest(dispatcher) {
        val viewModel = SettingsViewModel(FakePreferences(), FakeAccountRepository(), FakeSupportRepository())
        viewModel.onAction(SettingsAction.RequestLogout)
        assertTrue(viewModel.state.value.showLogoutConfirmation)
        viewModel.onAction(SettingsAction.DismissLogout)
        assertFalse(viewModel.state.value.showLogoutConfirmation)
    }

    @Test fun loadsPersistedLanguageOnInit() = runTest(dispatcher) {
        val viewModel = SettingsViewModel(FakePreferences(AppPreferencesSnapshot(languageCode = "ru")), FakeAccountRepository(), FakeSupportRepository())
        advanceUntilIdle()
        assertEquals("ru", viewModel.state.value.languageCode)
    }

    @Test fun selectingLanguagePersistsAndClosesPicker() = runTest(dispatcher) {
        val preferences = FakePreferences()
        val viewModel = SettingsViewModel(preferences, FakeAccountRepository(), FakeSupportRepository())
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
        val viewModel = SettingsViewModel(preferences, FakeAccountRepository(), FakeSupportRepository())
        advanceUntilIdle()

        viewModel.onAction(SettingsAction.SelectLanguage(null))
        advanceUntilIdle()

        assertNull(viewModel.state.value.languageCode)
        assertNull(preferences.snapshot.languageCode)
    }

    @Test fun supportDialogPrefillsAccountEmailAndSubmitsTrimmedInquiry() = runTest(dispatcher) {
        val support = FakeSupportRepository()
        val viewModel = SettingsViewModel(
            FakePreferences(),
            FakeAccountRepository(AccountProfile(email = "me@tarmoqda.uz", notificationPreferences = NotificationPreferences())),
            support,
        )
        advanceUntilIdle()

        viewModel.onAction(SettingsAction.ShowSupportDialog)
        assertEquals("me@tarmoqda.uz", viewModel.state.value.supportEmail)

        viewModel.onAction(SettingsAction.SupportNameChanged("Ali"))
        viewModel.onAction(SettingsAction.SupportTextChanged("Something broke"))
        viewModel.onAction(SettingsAction.SubmitSupport)
        advanceUntilIdle()

        assertEquals(Triple("Ali", "me@tarmoqda.uz", "Something broke"), support.submitted)
        assertTrue(viewModel.state.value.supportSent)
    }

    @Test fun supportValidationHighlightsFieldsAndTypingClearsThem() = runTest(dispatcher) {
        val support = FakeSupportRepository(result = Result.Failure(SupportError.Validation(setOf(SupportField.NAME, SupportField.TEXT))))
        val viewModel = SettingsViewModel(FakePreferences(), FakeAccountRepository(), support)
        advanceUntilIdle()

        viewModel.onAction(SettingsAction.ShowSupportDialog)
        viewModel.onAction(SettingsAction.SubmitSupport)
        advanceUntilIdle()
        assertEquals(setOf(SupportField.NAME, SupportField.TEXT), viewModel.state.value.supportInvalidFields)
        assertFalse(viewModel.state.value.supportSent)

        viewModel.onAction(SettingsAction.SupportNameChanged("A"))
        assertEquals(setOf(SupportField.TEXT), viewModel.state.value.supportInvalidFields)
    }

    @Test fun deleteAccountRequiresConfirmationThenNotifiesOnSuccess() = runTest(dispatcher) {
        val account = FakeAccountRepository()
        var deleted = false
        val viewModel = SettingsViewModel(FakePreferences(), account, FakeSupportRepository(), onAccountDeleted = { deleted = true })
        advanceUntilIdle()

        viewModel.onAction(SettingsAction.RequestDeleteAccount)
        assertTrue(viewModel.state.value.showDeleteAccountConfirmation)
        assertEquals(0, account.deleteCalls)

        viewModel.onAction(SettingsAction.ConfirmDeleteAccount)
        advanceUntilIdle()

        assertEquals(1, account.deleteCalls)
        assertFalse(viewModel.state.value.showDeleteAccountConfirmation)
        assertTrue(deleted)
    }

    @Test fun deleteAccountFailureSurfacesErrorAndDoesNotNotify() = runTest(dispatcher) {
        val account = FakeAccountRepository(deleteResult = Result.Failure(DataError.Network.SERVER))
        var deleted = false
        val viewModel = SettingsViewModel(FakePreferences(), account, FakeSupportRepository(), onAccountDeleted = { deleted = true })
        advanceUntilIdle()

        viewModel.onAction(SettingsAction.RequestDeleteAccount)
        viewModel.onAction(SettingsAction.ConfirmDeleteAccount)
        advanceUntilIdle()

        assertEquals(DataError.Network.SERVER, viewModel.state.value.deleteAccountError)
        assertFalse(viewModel.state.value.isDeletingAccount)
        assertFalse(deleted)
    }
}

private class FakeSupportRepository(
    private val result: EmptyResult<SupportError> = Result.Success(Unit),
) : SupportRepository {
    var submitted: Triple<String, String, String>? = null
    override suspend fun submitInquiry(name: String, email: String, text: String): EmptyResult<SupportError> {
        if (result is Result.Success) submitted = Triple(name.trim(), email.trim(), text.trim())
        return result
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
    var deleteResult: EmptyResult<DataError.Network> = Result.Success(Unit),
) : AccountRepository {
    var deleteCalls = 0
    override suspend fun fetch(): Result<AccountProfile, DataError.Network> = Result.Success(account)
    override suspend fun update(profile: AccountProfile): EmptyResult<AccountMutationError> {
        account = profile
        return Result.Success(Unit)
    }
    override suspend fun delete(): EmptyResult<DataError.Network> {
        deleteCalls++
        return deleteResult
    }
}
