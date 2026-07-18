package uz.tarmoqda.feature.interviews.presentation

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val interviewsPresentationModule: Module = module {
    viewModel { (accountId: String) -> InterviewsViewModel(accountId, get()) }
}
