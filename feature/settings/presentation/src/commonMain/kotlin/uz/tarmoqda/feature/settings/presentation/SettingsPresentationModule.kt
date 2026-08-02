package uz.tarmoqda.feature.settings.presentation

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import uz.tarmoqda.core.preferences.ThemeMode

val settingsPresentationModule: Module = module {
    viewModel { (onThemeModeChanged: (ThemeMode) -> Unit, onAccountDeleted: () -> Unit) -> SettingsViewModel(get(), get(), get(), onThemeModeChanged, onAccountDeleted) }
}
