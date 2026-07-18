package uz.tarmoqda.feature.messaging.data

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.core.common.EpochClock
import uz.tarmoqda.feature.messaging.domain.MessagingRepository

val messagingDataModule: Module = module {
    single<MessagingRepository> {
        OfflineMessagingRepository(
            remote = KtorMessagingRepository(get()),
            dao = get(),
            pendingDao = get(),
            syncManager = get(),
            now = get<EpochClock>()::now,
        )
    }
}
