package uz.tarmoqda.feature.interviews.data

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.core.common.EpochClock
import uz.tarmoqda.feature.interviews.domain.InterviewsRepository

val interviewsDataModule: Module = module {
    single<InterviewsRepository> {
        OfflineInterviewsRepository(remote = KtorInterviewsRepository(get()), dao = get(), now = get<EpochClock>()::now)
    }
}
