package uz.tarmoqda.app

import uz.tarmoqda.feature.notifications.domain.PushToken
import uz.tarmoqda.feature.notifications.domain.PushTokenProvider

/**
 * Holds the most recent FCM registration token obtained on the native side.
 *
 * There is no Kotlin/Native interop binding for FirebaseMessaging, so Firebase configuration,
 * APNs registration and FCM token retrieval all happen in Swift (`iosApp/AppDelegate.swift`),
 * which writes the result here as its only producer. `object` properties are exposed to Swift
 * as a settable property on a `.shared` singleton, so the write from Swift is a plain
 * `IosPushTokenHolder.shared.token = fcmToken`.
 */
object IosPushTokenHolder {
    var token: String? = null
}

/** Reads whatever token [IosPushTokenHolder] currently holds; `null` until Swift has one. */
class IosPushTokenProvider : PushTokenProvider {
    override suspend fun current(): PushToken? = IosPushTokenHolder.token?.let { PushToken(it, "ios") }
}
