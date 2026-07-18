package uz.tarmoqda.feature.applications.presentation

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module

val applicationsPresentationModule: Module = module {
    viewModel { (accountId: String, openDetail: (String) -> Unit) -> ApplicationsViewModel(accountId, get(), openDetail) }
    viewModel { (accountId: String, applicationId: String) -> ApplicationDetailViewModel(accountId, applicationId, get()) }
    viewModel { (accountId: String, jobId: String, eligible: Boolean, questions: List<ApplyQuestion>) ->
        ApplyViewModel(accountId, jobId, eligible, questions, get())
    }
}
