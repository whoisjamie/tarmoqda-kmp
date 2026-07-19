package uz.tarmoqda.feature.jobs.data

import org.koin.core.module.Module
import org.koin.dsl.bind
import org.koin.dsl.module
import uz.tarmoqda.core.common.EpochClock
import uz.tarmoqda.feature.jobs.domain.JobDiscoveryRepository
import uz.tarmoqda.feature.jobs.domain.JobsRepository
import uz.tarmoqda.feature.jobs.domain.ModerationRepository

val jobsDataModule: Module = module {
    single<JobDiscoveryRepository> {
        OfflineJobsRepository(remote = KtorJobsRepository(get()), dao = get(), now = get<EpochClock>()::now)
    } bind JobsRepository::class
    single<ModerationRepository> { KtorModerationRepository(get()) }
}
