package uz.tarmoqda.feature.profile.presentation

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val profilePresentationModule: Module = module {
    viewModel { (accountId: String) -> ProfileOverviewViewModel(accountId, get()) }
    viewModel { (accountId: String) -> BasicsEditorViewModel(accountId, get()) }
    viewModel { (accountId: String) -> ContactEditorViewModel(accountId, get()) }
    viewModel { (accountId: String) -> SkillsEditorViewModel(accountId, get()) }
    viewModel { (accountId: String) -> ExperienceEditorViewModel(accountId, get()) }
    viewModel { (accountId: String) -> EducationEditorViewModel(accountId, get()) }
    viewModel { (accountId: String) -> JobPreferenceEditorViewModel(accountId, get()) }
}
