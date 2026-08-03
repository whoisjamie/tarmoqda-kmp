import UIKit
import UserNotifications
import FirebaseCore
import FirebaseMessaging
import ComposeApp

/// Configures Firebase, requests notification permission, and bridges the resulting FCM
/// registration token into Kotlin (`IosPushTokenHolder` in the `composeApp` module).
///
/// Firebase configuration is skipped entirely when `GoogleService-Info.plist` is absent —
/// `FirebaseApp.configure()` would otherwise crash at launch — mirroring how the Android side
/// (`FirebasePushTokenProvider`) degrades to a no-op without `google-services.json`.
class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate, MessagingDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        guard Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist") != nil else {
            return true
        }

        FirebaseApp.configure()
        Messaging.messaging().delegate = self
        UNUserNotificationCenter.current().delegate = self

        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .badge, .sound]) { granted, _ in
            guard granted else { return }
            DispatchQueue.main.async {
                application.registerForRemoteNotifications()
            }
        }

        return true
    }

    func application(
        _ application: UIApplication,
        didRegisterForRemoteNotificationsWithDeviceToken deviceToken: Data
    ) {
        Messaging.messaging().apnsToken = deviceToken
    }

    func application(
        _ application: UIApplication,
        didFailToRegisterForRemoteNotificationsWithError error: Error
    ) {
        // Push registration is best-effort everywhere in this app (see PushRegistrar); leaving
        // IosPushTokenHolder unset is the correct outcome here, matching how Android's
        // FirebasePushTokenProvider swallows a failed token fetch rather than throwing.
    }

    // MARK: - MessagingDelegate

    func messaging(_ messaging: Messaging, didReceiveRegistrationToken fcmToken: String?) {
        IosPushTokenHolder.shared.token = fcmToken
    }

    // MARK: - UNUserNotificationCenterDelegate

    /// Shows the system notification banner while the app is foregrounded — iOS suppresses it by
    /// default otherwise. Mirrors what Android's TarmoqdaFirebaseMessagingService builds by hand
    /// for its own foreground case.
    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .badge, .sound])
    }
}
