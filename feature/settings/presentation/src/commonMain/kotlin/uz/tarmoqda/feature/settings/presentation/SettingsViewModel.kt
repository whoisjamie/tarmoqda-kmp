package uz.tarmoqda.feature.settings.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import uz.tarmoqda.core.platform.applyLanguageOverride
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.ThemeMode

/**
 * UI State for the Settings screen.
 *
 * @property languageCode The persisted in-app language override ("uz"/"ru"/"en"), or `null` to
 *   follow the device's system language.
 * @property themeMode The persisted appearance choice.
 */
data class SettingsState(
    val showLogoutConfirmation: Boolean = false,
    val showDiagnostics: Boolean = false,
    val showLanguagePicker: Boolean = false,
    val languageCode: String? = null,
    val showThemePicker: Boolean = false,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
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
}

/**
 * ViewModel managing user configuration parameters (logout workflows, language, appearance, diagnostics).
 *
 * @param onThemeModeChanged Notified immediately after a new appearance is selected, so the
 *   composition root can re-render with the new theme without waiting for an app restart
 *   (unlike the language override, Compose theming has no OS-level persistence to fall back on).
 */
class SettingsViewModel(
    private val appPreferences: AppPreferences,
    private val onThemeModeChanged: (ThemeMode) -> Unit = {},
) : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsState())
    val state = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            val snapshot = appPreferences.read()
            mutableState.update { it.copy(languageCode = snapshot.languageCode, themeMode = snapshot.themeMode) }
        }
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
}
