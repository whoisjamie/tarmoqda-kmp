package uz.tarmoqda.feature.applications.data

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.core.common.EpochClock
import uz.tarmoqda.feature.applications.domain.ApplicationsRepository

val applicationsDataModule: Module = module {
    single<ApplicationsRepository> {
        OfflineApplicationsRepository(remote = KtorApplicationsRepository(get()), dao = get(), now = get<EpochClock>()::now)
    }
}
