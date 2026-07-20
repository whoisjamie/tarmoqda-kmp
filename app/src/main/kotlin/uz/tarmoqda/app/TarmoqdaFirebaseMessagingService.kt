package uz.tarmoqda.app

import android.Manifest
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.koin.android.ext.android.inject
import uz.tarmoqda.core.security.SessionStorage
import uz.tarmoqda.feature.notifications.domain.AppNotification
import uz.tarmoqda.feature.notifications.domain.NotificationDestination
import uz.tarmoqda.feature.notifications.domain.PushRegistrar
import kotlin.random.Random

/**
 * Receives FCM token rotation and incoming push messages.
 *
 * Registered explicitly in AndroidManifest.xml (Firebase does not auto-discover
 * app-specific subclasses). Never invoked when `google-services.json` is absent,
 * since [com.google.firebase.FirebaseApp] then never auto-initializes and nothing
 * calls into this service — see [FirebasePushTokenProvider].
 */
class TarmoqdaFirebaseMessagingService : FirebaseMessagingService() {
    private val pushRegistrar: PushRegistrar by inject()
    private val sessionStorage: SessionStorage by inject()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // firebase-messaging (BOM 34.16) flags the base onNewToken() as deprecated with no
    // documented replacement at the time of writing; suppressed rather than guessing at an
    // unverified newer callback.
    @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
    override fun onNewToken(token: String) {
        // FCM rotates tokens (reinstall, restore, periodic refresh); re-register against
        // whatever account is signed in right now rather than the one active at launch.
        scope.launch {
            val accountId = sessionStorage.read()?.userId ?: return@launch
            pushRegistrar.onTokenRotated(accountId)
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        // The backend's `notification` block auto-displays via the system tray while the
        // app is backgrounded (Android never calls onMessageReceived for those); this only
        // needs to cover the foreground case, where nothing appears unless built here.
        val title = message.notification?.title ?: message.data["title"]
        val body = message.notification?.body ?: message.data["body"]
        if (title == null && body == null) return

        val destination = AppNotification(
            id = "push", type = message.data["type"], title = title, body = body, read = false,
            createdAtEpochMillis = null, conversationId = message.data["conversationId"],
            applicationId = message.data["applicationId"], postId = message.data["postId"],
            interviewId = message.data["interviewId"],
        ).destination

        val intent = Intent(Intent.ACTION_VIEW, destination.toDeepLinkUri().toUri(), this, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pendingIntent = PendingIntent.getActivity(
            this, Random.nextInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        // TODO: replace with a proper monochrome status-bar icon before release; the project
        // has no launcher/notification drawables checked in yet (see AndroidManifest.xml).
        val notification = NotificationCompat.Builder(this, PUSH_NOTIFICATION_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        val granted = ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        if (granted) NotificationManagerCompat.from(this).notify(Random.nextInt(), notification)
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.cancel()
    }

    // Mirrors the route set resolveDeepLink() understands (core/navigation/RootRoute.kt).
    // Application/interview detail routes exist in-app (NavController) but not in the URI
    // scheme yet, so those fall back to their list screens here.
    private fun NotificationDestination?.toDeepLinkUri(): String = when (this) {
        is NotificationDestination.Conversation -> "tarmoqda://conversations/$id"
        is NotificationDestination.Job -> "tarmoqda://jobs/$id"
        is NotificationDestination.Application -> "tarmoqda://applications"
        is NotificationDestination.Interview -> "tarmoqda://interviews"
        null -> "tarmoqda://notifications"
    }
}
