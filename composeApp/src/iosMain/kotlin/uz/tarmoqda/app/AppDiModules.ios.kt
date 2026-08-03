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
    // Firebase Messaging on the Swift side writes the FCM token into IosPushTokenHolder; see
    // IosPushTokenProvider.kt and AppDelegate.swift. Yields null (never registers) until
    // GoogleService-Info.plist exists and APNs registration has actually completed.
    single<PushTokenProvider> { IosPushTokenProvider() }
    // No crash-reporting pipeline wired up on iOS yet.
    single<CrashReporter> { CrashReporter {} }
}
