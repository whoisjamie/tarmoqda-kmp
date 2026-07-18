package uz.tarmoqda.app

import org.koin.core.module.Module
import org.koin.dsl.module
import uz.tarmoqda.core.database.IosDatabaseFactory
import uz.tarmoqda.core.platform.ExternalActions
import uz.tarmoqda.core.platform.IosExternalActions
import uz.tarmoqda.core.preferences.AppPreferences
import uz.tarmoqda.core.preferences.IosAppPreferences
import uz.tarmoqda.core.security.IosKeychainSessionStorage
import uz.tarmoqda.core.security.SessionStorage

actual val platformModule: Module = module {
    single<SessionStorage> { IosKeychainSessionStorage() }
    single<AppPreferences> { IosAppPreferences() }
    single { IosDatabaseFactory().create() }
    single<ExternalActions> { IosExternalActions() }
}
