package uz.tarmoqda.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.content.getSystemService

/** Shared with [TarmoqdaFirebaseMessagingService], which posts to this channel. */
const val PUSH_NOTIFICATION_CHANNEL_ID = "push_default"

/**
 * Registers the push notification channel.
 *
 * Must happen before the first [TarmoqdaFirebaseMessagingService] notification is posted —
 * on API 26+, [android.app.NotificationManager.notify] silently drops notifications targeting
 * an unregistered channel. Safe to call on every app start: channel creation is idempotent.
 */
fun registerPushNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val channel = NotificationChannel(PUSH_NOTIFICATION_CHANNEL_ID, "Updates", NotificationManager.IMPORTANCE_DEFAULT)
    context.getSystemService<NotificationManager>()?.createNotificationChannel(channel)
}
