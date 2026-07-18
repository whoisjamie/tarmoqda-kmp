package uz.tarmoqda.feature.profile.data

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.core.common.EpochClock
import uz.tarmoqda.feature.profile.domain.ProfileRepository

val profileDataModule: Module = module {
    single<ProfileRemoteDataSource> { KtorProfileRemoteDataSource(get()) }
    single<ProfileRepository> {
        OfflineFirstProfileRepository(remote = get(), dao = get(), nowEpochMillis = get<EpochClock>()::now)
    }
}
