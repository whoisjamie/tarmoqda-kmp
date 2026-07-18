package uz.tarmoqda.app

import androidx.compose.ui.window.ComposeUIViewController
import org.koin.dsl.module
import platform.Foundation.NSBundle
import uz.tarmoqda.core.common.AppLogger
import uz.tarmoqda.core.navigation.DeepLinkDispatcher
import uz.tarmoqda.core.network.ApiEnvironment
import uz.tarmoqda.feature.settings.domain.AppMetadata

// Top-level (rather than Koin-provided) so [handleDeepLink] can accept URLs from Swift even if
// one arrives before [MainViewController] has started the Koin container.
private val deepLinkDispatcher = DeepLinkDispatcher()

fun handleDeepLink(uri: String) {
    deepLinkDispatcher.submit(uri)
}

fun MainViewController(): platform.UIKit.UIViewController {
    val bundle = NSBundle.mainBundle
    val environment = ApiEnvironment.fromBuildValue(bundle.objectForInfoDictionaryKey("TarmoqdaApiEnvironment") as? String)
    AppLogger.enabled = environment != ApiEnvironment.Production
    val version = bundle.objectForInfoDictionaryKey("CFBundleShortVersionString") as? String ?: "Unknown"
    val build = bundle.objectForInfoDictionaryKey("CFBundleVersion") as? String ?: "Unknown"
    initKoin {
        // Environment and app metadata come from the bundle, so they are contributed here
        // rather than in the shared platform module.
        modules(
            module {
                single { environment }
                single { AppMetadata(version, build, "iOS", environment.name) }
                single { deepLinkDispatcher }
            },
        )
    }
    return ComposeUIViewController { App() }
}
