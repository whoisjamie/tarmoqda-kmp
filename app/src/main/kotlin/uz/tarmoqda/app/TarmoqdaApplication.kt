package uz.tarmoqda.app

import android.app.Application
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module
import uz.tarmoqda.core.common.AppLogger
import uz.tarmoqda.core.navigation.DeepLinkDispatcher
import uz.tarmoqda.core.network.ApiEnvironment
import uz.tarmoqda.core.platform.initPlatformContext
import uz.tarmoqda.feature.settings.domain.AppMetadata

class TarmoqdaApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initPlatformContext(applicationContext)
        registerPushNotificationChannel(applicationContext)
        val environment = ApiEnvironment.fromBuildValue(BuildConfig.API_ENVIRONMENT)
        AppLogger.enabled = environment != ApiEnvironment.Production
        initKoin {
            androidContext(this@TarmoqdaApplication)
            // BuildConfig only exists in this module, so environment and app metadata are
            // contributed here rather than in the shared platform module.
            modules(
                module {
                    single { environment }
                    single { AppMetadata(BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE.toString(), "Android", environment.name) }
                    single { DeepLinkDispatcher() }
                },
            )
        }
    }
}
