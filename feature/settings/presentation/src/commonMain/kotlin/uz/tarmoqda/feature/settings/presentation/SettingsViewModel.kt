package uz.tarmoqda.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.common.Result
import uz.tarmoqda.core.platform.applyLanguageOverride
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.ThemeMode
import uz.tarmoqda.feature.settings.domain.AccountMutationError
import uz.tarmoqda.feature.settings.domain.AccountProfile
import uz.tarmoqda.feature.settings.domain.AccountRepository
import uz.tarmoqda.feature.settings.domain.SupportError
import uz.tarmoqda.feature.settings.domain.SupportField
import uz.tarmoqda.feature.settings.domain.SupportRepository

/** Notification-delivery channels the candidate can toggle from the Settings screen. */
enum class NotificationChannel { PUSH, EMAIL, SMS, MESSAGES, APPLICATION_UPDATES, INTERVIEWS }

/**
 * UI State for the Settings screen.
 *
 * @property languageCode The persisted in-app language override ("uz"/"ru"/"en"), or `null` to
 *   follow the device's system language.
 * @property themeMode The persisted appearance choice.
 * @property account The loaded account identity/notification-preferences snapshot, or `null` while loading/on failure.
 * @property accountError Tracks the most recent account load or save failure, if any.
 */
data class SettingsState(
    val showLogoutConfirmation: Boolean = false,
    val showDiagnostics: Boolean = false,
    val showLanguagePicker: Boolean = false,
    val languageCode: String? = null,
    val showThemePicker: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val account: AccountProfile? = null,
    val isAccountLoading: Boolean = true,
    val accountError: DataError? = null,
    val showEmailEditor: Boolean = false,
    val emailDraft: String = "",
    val emailInvalid: Boolean = false,
    val isSavingAccount: Boolean = false,
    val showSupportDialog: Boolean = false,
    val supportName: String = "",
    val supportEmail: String = "",
    val supportText: String = "",
    val supportInvalidFields: Set<SupportField> = emptySet(),
    val isSubmittingSupport: Boolean = false,
    val supportSent: Boolean = false,
    val supportError: DataError? = null,
    val showDeleteAccountConfirmation: Boolean = false,
    val isDeletingAccount: Boolean = false,
    val deleteAccountError: DataError? = null,
)

/**
 * Actions dispatched from the Settings UI.
 */
sealed interface SettingsAction {
    /** Triggers the logout confirmation dialog layout. */
    data object RequestLogout : SettingsAction

    /** Dismisses the active logout dialog. */
    data object DismissLogout : SettingsAction

    /** Launches the application diagnostics overlay. */
    data object ShowDiagnostics : SettingsAction

    /** Dismisses the diagnostics overlay. */
    data object DismissDiagnostics : SettingsAction

    /** Opens the language picker dialog. */
    data object ShowLanguagePicker : SettingsAction

    /** Dismisses the language picker dialog without changing anything. */
    data object DismissLanguagePicker : SettingsAction

    /** Persists and applies [code] as the in-app language override; `null` follows the device. */
    data class SelectLanguage(val code: String?) : SettingsAction

    /** Opens the appearance picker dialog. */
    data object ShowThemePicker : SettingsAction

    /** Dismisses the appearance picker dialog without changing anything. */
    data object DismissThemePicker : SettingsAction

    /** Persists and applies [mode] as the app's appearance. */
    data class SelectThemeMode(val mode: ThemeMode) : SettingsAction

    /** Opens the email editor dialog, pre-filled with the current account email. */
    data object ShowEmailEditor : SettingsAction

    /** Dismisses the email editor without saving. */
    data object DismissEmailEditor : SettingsAction

    /** Updates the in-progress email draft. */
    data class EmailDraftChanged(val value: String) : SettingsAction

    /** Saves the current email draft to the account. */
    data object SaveEmail : SettingsAction

    /** Toggles a notification-delivery [channel] on or off, saved immediately. */
    data class ToggleNotification(val channel: NotificationChannel, val enabled: Boolean) : SettingsAction

    /** Opens the contact-support dialog, pre-filling the email from the account when available. */
    data object ShowSupportDialog : SettingsAction

    /** Dismisses the contact-support dialog and clears its draft. */
    data object DismissSupportDialog : SettingsAction

    /** Updates the support inquiry's name draft. */
    data class SupportNameChanged(val value: String) : SettingsAction

    /** Updates the support inquiry's reply email draft. */
    data class SupportEmailChanged(val value: String) : SettingsAction

    /** Updates the support inquiry's message draft. */
    data class SupportTextChanged(val value: String) : SettingsAction

    /** Submits the support inquiry. */
    data object SubmitSupport : SettingsAction

    /** Opens the destructive delete-account confirmation dialog. */
    data object RequestDeleteAccount : SettingsAction

    /** Dismisses the delete-account confirmation without deleting anything. */
    data object DismissDeleteAccount : SettingsAction

    /** Confirms permanent account deletion. */
    data object ConfirmDeleteAccount : SettingsAction
}

/**
 * ViewModel managing user configuration parameters (logout workflows, language, appearance, diagnostics).
 *
 * @param onThemeModeChanged Notified immediately after a new appearance is selected, so the
 *   composition root can re-render with the new theme without waiting for an app restart
 *   (unlike the language override, Compose theming has no OS-level persistence to fall back on).
 * @param onAccountDeleted Notified once the server confirms account deletion, so the composition
 *   root can tear down the local session and navigate away exactly as it does on logout.
 */
class SettingsViewModel(
    private val appPreferences: AppPreferences,
    private val accountRepository: AccountRepository,
    private val supportRepository: SupportRepository,
    private val onThemeModeChanged: (ThemeMode) -> Unit = {},
    private val onAccountDeleted: () -> Unit = {},
) : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val snapshot = appPreferences.read()
            mutableState.update { it.copy(languageCode = snapshot.languageCode, themeMode = snapshot.themeMode) }
        }
        loadAccount()
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            SettingsAction.RequestLogout -> mutableState.update { it.copy(showLogoutConfirmation = true) }
            SettingsAction.DismissLogout -> mutableState.update { it.copy(showLogoutConfirmation = false) }
            SettingsAction.ShowDiagnostics -> mutableState.update { it.copy(showDiagnostics = true) }
            SettingsAction.DismissDiagnostics -> mutableState.update { it.copy(showDiagnostics = false) }
            SettingsAction.ShowLanguagePicker -> mutableState.update { it.copy(showLanguagePicker = true) }
            SettingsAction.DismissLanguagePicker -> mutableState.update { it.copy(showLanguagePicker = false) }
            is SettingsAction.SelectLanguage -> selectLanguage(action.code)
            SettingsAction.ShowThemePicker -> mutableState.update { it.copy(showThemePicker = true) }
            SettingsAction.DismissThemePicker -> mutableState.update { it.copy(showThemePicker = false) }
            is SettingsAction.SelectThemeMode -> selectThemeMode(action.mode)
            SettingsAction.ShowEmailEditor -> mutableState.update {
                it.copy(showEmailEditor = true, emailDraft = it.account?.email.orEmpty(), emailInvalid = false)
            }
            SettingsAction.DismissEmailEditor -> mutableState.update { it.copy(showEmailEditor = false) }
            is SettingsAction.EmailDraftChanged -> mutableState.update { it.copy(emailDraft = action.value, emailInvalid = false) }
            SettingsAction.SaveEmail -> saveEmail()
            is SettingsAction.ToggleNotification -> toggleNotification(action.channel, action.enabled)
            SettingsAction.ShowSupportDialog -> mutableState.update {
                it.copy(
                    showSupportDialog = true,
                    supportEmail = it.supportEmail.ifBlank { it.account?.email.orEmpty() },
                    supportInvalidFields = emptySet(),
                    supportSent = false,
                    supportError = null,
                )
            }
            SettingsAction.DismissSupportDialog -> mutableState.update {
                it.copy(showSupportDialog = false, supportName = "", supportEmail = "", supportText = "", supportInvalidFields = emptySet(), supportSent = false, supportError = null, isSubmittingSupport = false)
            }
            is SettingsAction.SupportNameChanged -> if (action.value.length <= 100) mutableState.update { it.copy(supportName = action.value, supportInvalidFields = it.supportInvalidFields - SupportField.NAME) }
            is SettingsAction.SupportEmailChanged -> mutableState.update { it.copy(supportEmail = action.value, supportInvalidFields = it.supportInvalidFields - SupportField.EMAIL) }
            is SettingsAction.SupportTextChanged -> if (action.value.length <= 3_000) mutableState.update { it.copy(supportText = action.value, supportInvalidFields = it.supportInvalidFields - SupportField.TEXT) }
            SettingsAction.SubmitSupport -> submitSupport()
            SettingsAction.RequestDeleteAccount -> mutableState.update { it.copy(showDeleteAccountConfirmation = true) }
            SettingsAction.DismissDeleteAccount -> mutableState.update { it.copy(showDeleteAccountConfirmation = false) }
            SettingsAction.ConfirmDeleteAccount -> deleteAccount()
        }
    }

    private fun submitSupport() {
        val current = mutableState.value
        if (current.isSubmittingSupport || current.supportSent) return
        viewModelScope.launch {
            mutableState.update { it.copy(isSubmittingSupport = true, supportError = null, supportInvalidFields = emptySet()) }
            when (val result = supportRepository.submitInquiry(current.supportName, current.supportEmail, current.supportText)) {
                is Result.Success -> mutableState.update { it.copy(isSubmittingSupport = false, supportSent = true) }
                is Result.Failure -> mutableState.update {
                    when (val error = result.error) {
                        is SupportError.Validation -> it.copy(isSubmittingSupport = false, supportInvalidFields = error.fields)
                        is SupportError.Data -> it.copy(isSubmittingSupport = false, supportError = error.error)
                    }
                }
            }
        }
    }

    private fun selectLanguage(code: String?) {
        mutableState.update { it.copy(languageCode = code, showLanguagePicker = false) }
        viewModelScope.launch {
            // Persist first: applying the override can trigger an immediate process restart
            // (confirmed on Android via AppCompatDelegate).
            appPreferences.setLanguage(code)
            applyLanguageOverride(code)
        }
    }

    private fun selectThemeMode(mode: ThemeMode) {
        mutableState.update { it.copy(themeMode = mode, showThemePicker = false) }
        onThemeModeChanged(mode)
        viewModelScope.launch { appPreferences.setThemeMode(mode) }
    }

    private fun loadAccount() {
        viewModelScope.launch {
            mutableState.update { it.copy(isAccountLoading = true, accountError = null) }
            when (val result = accountRepository.fetch()) {
                is Result.Success -> mutableState.update { it.copy(account = result.data, isAccountLoading = false) }
                is Result.Failure -> mutableState.update { it.copy(isAccountLoading = false, accountError = result.error) }
            }
        }
    }

    private fun saveEmail() {
        val state = mutableState.value
        val account = state.account ?: return
        if (state.isSavingAccount) return
        val trimmed = state.emailDraft.trim()
        val updated = account.copy(email = trimmed.ifBlank { null })
        viewModelScope.launch {
            mutableState.update { it.copy(isSavingAccount = true, accountError = null) }
            when (val result = accountRepository.update(updated)) {
                is Result.Success -> mutableState.update {
                    it.copy(account = updated, isSavingAccount = false, showEmailEditor = false)
                }
                is Result.Failure -> mutableState.update {
                    when (val error = result.error) {
                        is AccountMutationError.Validation -> it.copy(isSavingAccount = false, emailInvalid = true)
                        is AccountMutationError.Data -> it.copy(isSavingAccount = false, accountError = error.error)
                    }
                }
            }
        }
    }

    private fun deleteAccount() {
        if (mutableState.value.isDeletingAccount) return
        mutableState.update { it.copy(isDeletingAccount = true, deleteAccountError = null, showDeleteAccountConfirmation = false) }
        viewModelScope.launch {
            when (val result = accountRepository.delete()) {
                is Result.Success -> onAccountDeleted()
                is Result.Failure -> mutableState.update { it.copy(isDeletingAccount = false, deleteAccountError = result.error) }
            }
        }
    }

    private fun toggleNotification(channel: NotificationChannel, enabled: Boolean) {
        val previous = mutableState.value.account ?: return
        val prefs = previous.notificationPreferences
        val updatedPrefs = when (channel) {
            NotificationChannel.PUSH -> prefs.copy(push = enabled)
            NotificationChannel.EMAIL -> prefs.copy(email = enabled)
            NotificationChannel.SMS -> prefs.copy(sms = enabled)
            NotificationChannel.MESSAGES -> prefs.copy(messages = enabled)
            NotificationChannel.APPLICATION_UPDATES -> prefs.copy(applicationUpdates = enabled)
            NotificationChannel.INTERVIEWS -> prefs.copy(interviews = enabled)
        }
        val updated = previous.copy(notificationPreferences = updatedPrefs)
        // Optimistic: toggles should feel instant; roll back only if the save actually fails.
        mutableState.update { it.copy(account = updated, accountError = null) }
        viewModelScope.launch {
            when (val result = accountRepository.update(updated)) {
                is Result.Success -> Unit
                is Result.Failure -> mutableState.update {
                    val error = (result.error as? AccountMutationError.Data)?.error
                    it.copy(account = previous, accountError = error)
                }
            }
        }
    }
}
