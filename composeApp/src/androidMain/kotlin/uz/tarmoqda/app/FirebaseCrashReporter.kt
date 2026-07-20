package uz.tarmoqda.app

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.crashlytics.FirebaseCrashlytics
import uz.tarmoqda.core.common.CrashReporter

/**
 * Correlates Crashlytics reports with the signed-in account.
 *
 * A no-op — never throws — when Firebase isn't configured (no `google-services.json` at
 * build time), matching [FirebasePushTokenProvider]'s guard.
 */
class FirebaseCrashReporter(private val context: Context) : CrashReporter {
    override fun identify(id: String?) {
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) return
            FirebaseCrashlytics.getInstance().setUserId(id.orEmpty())
        }
    }
}
