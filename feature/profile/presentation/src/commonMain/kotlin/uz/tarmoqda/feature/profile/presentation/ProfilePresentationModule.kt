package uz.tarmoqda.feature.profile.presentation

import androidx.lifecycle.SavedStateHandle
import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val profilePresentationModule: Module = module {
    viewModel { (accountId: String) -> ProfileOverviewViewModel(accountId, get()) }
    viewModel { (accountId: String, handle: SavedStateHandle) -> BasicsEditorViewModel(accountId, get(), handle) }
    viewModel { (accountId: String, handle: SavedStateHandle) -> ContactEditorViewModel(accountId, get(), handle) }
    viewModel { (accountId: String, handle: SavedStateHandle) -> SkillsEditorViewModel(accountId, get(), handle) }
    viewModel { (accountId: String, handle: SavedStateHandle) -> ExperienceEditorViewModel(accountId, get(), handle) }
    viewModel { (accountId: String, handle: SavedStateHandle) -> EducationEditorViewModel(accountId, get(), handle) }
    viewModel { (accountId: String, handle: SavedStateHandle) -> JobPreferenceEditorViewModel(accountId, get(), handle) }
}
