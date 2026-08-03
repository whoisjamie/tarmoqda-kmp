package uz.tarmoqda.app

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.core.database.IosDatabaseFactory
import uz.tarmoqda.core.platform.ExternalActions
import uz.tarmoqda.core.platform.IosExternalActions
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.IosAppPreferences
import uz.tarmoqda.core.common.CrashReporter
import uz.tarmoqda.core.security.DeviceIdStorage
import uz.tarmoqda.core.security.IosDeviceIdStorage
import uz.tarmoqda.core.security.IosKeychainSessionStorage
import uz.tarmoqda.core.security.SessionStorage
import uz.tarmoqda.feature.notifications.domain.PushTokenProvider

actual val platformModule: Module = module {
    single<SessionStorage> { IosKeychainSessionStorage() }
    single<DeviceIdStorage> { IosDeviceIdStorage() }
    single<AppPreferences> { IosAppPreferences() }
    single { IosDatabaseFactory().create() }
    single<ExternalActions> { IosExternalActions() }
    // The backend only has an FCM/Android sender; register nothing on iOS until
    // an APNs pipeline exists.
    single<PushTokenProvider> { PushTokenProvider { null } }
    // No crash-reporting pipeline wired up on iOS yet.
    single<CrashReporter> { CrashReporter {} }
}
