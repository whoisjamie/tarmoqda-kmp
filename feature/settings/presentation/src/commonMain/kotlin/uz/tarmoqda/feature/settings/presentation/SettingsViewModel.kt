package uz.tarmoqda.feature.settings.presentation

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class SettingsState(val showLogoutConfirmation: Boolean = false, val showDiagnostics: Boolean = false)
sealed interface SettingsAction { data object RequestLogout : SettingsAction; data object DismissLogout : SettingsAction; data object ShowDiagnostics : SettingsAction; data object DismissDiagnostics : SettingsAction }

class SettingsViewModel : ViewModel() {
    private val mutableState = MutableStateFlow(SettingsState())
    val state = mutableState.asStateFlow()
    fun onAction(action: SettingsAction) = mutableState.update {
        when (action) {
            SettingsAction.RequestLogout -> it.copy(showLogoutConfirmation = true)
            SettingsAction.DismissLogout -> it.copy(showLogoutConfirmation = false)
            SettingsAction.ShowDiagnostics -> it.copy(showDiagnostics = true)
            SettingsAction.DismissDiagnostics -> it.copy(showDiagnostics = false)
        }
    }
}
