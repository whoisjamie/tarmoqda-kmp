package uz.tarmoqda.app

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import uz.tarmoqda.feature.notifications.domain.PushToken
import uz.tarmoqda.feature.notifications.domain.PushTokenProvider

/**
 * Reads the current FCM registration token via the Firebase SDK.
 *
 * Returns `null` — never throws — when Firebase isn't configured (no
 * `google-services.json` at build time, so [FirebaseApp] never auto-initializes)
 * or the token fetch fails for any reason. Push registration is best-effort and
 * must never affect app startup or session flows.
 */
class FirebasePushTokenProvider(private val context: Context) : PushTokenProvider {
    // firebase-messaging (BOM 34.16) flags the `.token` property as deprecated with no
    // documented replacement at the time of writing; suppressed rather than guessing at an
    // unverified newer API.
    @Suppress("DEPRECATION")
    override suspend fun current(): PushToken? {
        val configured = runCatching { FirebaseApp.getApps(context).isNotEmpty() }.getOrDefault(false)
        if (!configured) return null
        val token = suspendCancellableCoroutine<String?> { continuation ->
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { value -> if (continuation.isActive) continuation.resume(value) }
                .addOnFailureListener { if (continuation.isActive) continuation.resume(null) }
        }
        return token?.let { PushToken(it, "android") }
    }
}
