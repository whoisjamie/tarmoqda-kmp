package uz.tarmoqda.feature.notifications.data

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.core.common.EpochClock
import uz.tarmoqda.feature.notifications.domain.NotificationsRepository
import uz.tarmoqda.feature.notifications.domain.PushRegistrar
import uz.tarmoqda.feature.notifications.domain.PushRegistrationRepository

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
    single<PushRegistrationRepository> { KtorPushRegistrationRepository(get()) }
    // PushTokenProvider is bound per platform: FirebasePushTokenProvider in :app
    // on Android, a null provider in the iOS platformModule.
    single { PushRegistrar(get(), get()) }
}
