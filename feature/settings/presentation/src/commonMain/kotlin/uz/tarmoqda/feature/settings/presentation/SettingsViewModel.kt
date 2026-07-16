package uz.tarmoqda.feature.settings.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * UI State for the Settings screen.
 */
data class SettingsState(
    val showLogoutConfirmation: Boolean = false, 
    val showDiagnostics: Boolean = false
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
}

/**
 * ViewModel managing user configuration parameters (logout workflows, theme toggles, diagnostics).
 */
class SettingsViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsState())
    val state = mutableState.asStateFlow()

    fun onAction(action: SettingsAction) = mutableState.update { current ->
        when (action) {
            SettingsAction.RequestLogout -> current.copy(showLogoutConfirmation = true)
            SettingsAction.DismissLogout -> current.copy(showLogoutConfirmation = false)
            SettingsAction.ShowDiagnostics -> current.copy(showDiagnostics = true)
            SettingsAction.DismissDiagnostics -> current.copy(showDiagnostics = false)
        }
    }
}

