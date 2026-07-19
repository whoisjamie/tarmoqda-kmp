package uz.tarmoqda.feature.jobs.presentation

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModel
import org.koin.dsl.module
import uz.tarmoqda.feature.jobs.domain.JobsRepository
import uz.tarmoqda.feature.jobs.domain.ReportTarget

val jobsPresentationModule: Module = module {
    viewModel { (onOpenJob: (String) -> Unit) -> JobSearchViewModel(get<JobsRepository>(), onOpenJob) }
    viewModel { (accountId: String) -> RecommendedJobsViewModel(accountId, get()) }
    viewModel { (accountId: String, onOpenJob: (String) -> Unit) -> SavedJobsViewModel(accountId, get(), onOpenJob) }
    viewModel { (jobId: String) -> JobDetailViewModel(jobId, get<JobsRepository>()) }
    viewModel { (companyId: String) -> CompanyViewModel(companyId, get()) }
    viewModel { (onOpenCompany: (String) -> Unit) -> CompanySearchViewModel(get(), onOpenCompany) }
    viewModel { (target: ReportTarget, targetId: String) -> ReportViewModel(target, targetId, get()) }
}
