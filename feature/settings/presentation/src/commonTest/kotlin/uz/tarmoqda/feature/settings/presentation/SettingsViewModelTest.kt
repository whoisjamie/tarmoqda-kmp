package uz.tarmoqda.feature.settings.presentation

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SettingsViewModelTest {
    @Test fun destructiveActionRequiresConfirmation() {
        val viewModel = SettingsViewModel()
        viewModel.onAction(SettingsAction.RequestLogout)
        assertTrue(viewModel.state.value.showLogoutConfirmation)
        viewModel.onAction(SettingsAction.DismissLogout)
        assertFalse(viewModel.state.value.showLogoutConfirmation)
    }
}
