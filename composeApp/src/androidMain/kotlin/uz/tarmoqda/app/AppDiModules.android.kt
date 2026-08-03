package uz.tarmoqda.app

import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.core.database.AndroidDatabaseFactory
import uz.tarmoqda.core.platform.AndroidExternalActions
import uz.tarmoqda.core.platform.ExternalActions
import uz.tarmoqda.core.preferences.AndroidAppPreferences
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.common.CrashReporter
import uz.tarmoqda.core.security.AndroidDeviceIdStorage
import uz.tarmoqda.core.security.AndroidKeystoreSessionStorage
import uz.tarmoqda.core.security.DeviceIdStorage
import uz.tarmoqda.core.security.SessionStorage
import uz.tarmoqda.feature.notifications.domain.PushTokenProvider

actual val platformModule: Module = module {
    single<SessionStorage> { AndroidKeystoreSessionStorage(androidContext()) }
    single<DeviceIdStorage> { AndroidDeviceIdStorage(androidContext()) }
    single<AppPreferences> { AndroidAppPreferences(androidContext()) }
    single { AndroidDatabaseFactory(androidContext()).create() }
    single<ExternalActions> { AndroidExternalActions(androidContext()) }
    single<PushTokenProvider> { FirebasePushTokenProvider(androidContext()) }
    single<CrashReporter> { FirebaseCrashReporter(androidContext()) }
}
