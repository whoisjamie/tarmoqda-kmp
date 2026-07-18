package uz.tarmoqda.feature.notifications.data

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.core.common.EpochClock
import uz.tarmoqda.feature.notifications.domain.NotificationsRepository

val notificationsDataModule: Module = module {
    single<NotificationsRepository> {
        OfflineNotificationsRepository(
            remote = KtorNotificationsRepository(get()),
            dao = get(),
            pendingDao = get(),
            syncManager = get(),
            now = get<EpochClock>()::now,
        )
    }
}
