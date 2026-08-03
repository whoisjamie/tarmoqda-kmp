# ADR 0005: iOS push via Firebase Messaging over Swift Package Manager

Status: Accepted

## Decision

Implement iOS push notification registration using the Firebase iOS SDK's `FirebaseMessaging`
product, added to `iosApp.xcodeproj` via Swift Package Manager rather than CocoaPods, with a thin
Kotlin/Swift bridge rather than a Kotlin/Native cinterop binding.

**Why push was previously stubbed, and why that no longer holds.** `AppDiModules.ios.kt` bound
`PushTokenProvider { null }` with a comment that the backend "only has an FCM/Android sender."
That was based on the filename of the backend's `src/library/push/android.ts`, not its actual
implementation: it calls `firebase-admin`'s generic `getMessaging().send({ token, ... })`, which
delivers to any valid FCM registration token regardless of platform — Firebase handles the APNs
bridge internally once an iOS app is Firebase-registered. The backend needs no changes; iOS was
simply never wired up client-side.

**Why SPM over CocoaPods.** `iosApp.xcodeproj` has no `Podfile` — `iosApp/project.rb` deletes and
regenerates the entire `.xcodeproj` from scratch on every run (via the `xcodeproj` gem), and the
architecture gate checks the checked-in project and this generator stay aligned. CocoaPods would
introduce a separate `.xcworkspace`, a `Podfile`/`Podfile.lock` the generator doesn't produce, and
a `pod install` step the build pipeline doesn't otherwise need. SPM package references are plain
`.pbxproj` metadata (`XCRemoteSwiftPackageReference` / `XCSwiftPackageProductDependency`), which
fits the "regenerate from a script" model directly — `project.rb` constructs these objects using
the same `xcodeproj` gem already in use, and Xcode resolves the package graph on build.

**Why a Swift bridge instead of Kotlin/Native interop.** `FirebaseMessaging` is an Objective-C/
Swift framework with no Kotlin/Native cinterop `.def` binding shipped by this project or by
Firebase, and hand-writing one for a large, versioned SDK is significantly more fragile than using
it from Swift directly, where it's a first-class citizen. The bridge is minimal: `AppDelegate.swift`
(new — the SwiftUI `App` had none before, now attached via `@UIApplicationDelegateAdaptor`)
configures Firebase, requests notification permission, registers for remote notifications, and on
receiving an FCM token via `MessagingDelegate`, writes it to `IosPushTokenHolder.shared.token` — a
Kotlin `object` in `composeApp`'s `iosMain`, exposed to Swift as a settable property on its
generated `.shared` singleton (the same mechanism this codebase already uses for `MainViewController`'s
top-level Kotlin functions). `IosPushTokenProvider` (implementing the existing `PushTokenProvider`
contract) simply reads that value, so `PushRegistrar`/`PushRegistrationRepository` need no iOS-aware
branching — the same code path Android already uses handles both platforms.

**Fails closed without configuration**, mirroring the Android side exactly:
`AppDelegate.swift`'s `application(_:didFinishLaunchingWithOptions:)` guards on
`Bundle.main.path(forResource: "GoogleService-Info", ofType: "plist")` and skips
`FirebaseApp.configure()` entirely when absent — `FirebaseApp.configure()` would otherwise crash
at launch. `project.rb` bundles `GoogleService-Info.plist` as a resource only
`if File.exist?(...)`, the same guard `app/build.gradle.kts` already uses for
`google-services.json`. A clean checkout with neither file present still builds; this was verified
directly with a full `xcodebuild` Simulator build in this state (see Consequences).

## Consequences

- `docs/API_CONTRACTS.md`, `docs/IMPLEMENTATION_STATUS.md` and `docs/PARITY_MATRIX.md` are updated
  to describe iOS push as implemented-but-unconfigured rather than stubbed.
- `iosApp/iosApp.entitlements` gains `aps-environment: development` (Xcode rewrites this to
  `production` automatically on archive/export for App Store distribution under automatic
  signing) and `Info.plist` gains `UIBackgroundModes: remote-notification`.
- **External blockers, unchanged by this ADR:** an Apple Developer Program account is required to
  enable the Push Notifications capability on a real provisioning profile and to generate the APNs
  Authentication Key Firebase needs for its iOS Cloud Messaging configuration — a free "personal
  team" signing identity cannot receive push at all. `GoogleService-Info.plist` must be downloaded
  from the Firebase console after registering the iOS app (`uz.tarmoqda.tarmoqda.kmp` and
  `uz.tarmoqda.tarmoqda.kmp.dev`) there, the same way `google-services.json` was for Android.
- Verified in this environment: `ruby iosApp/project.rb` regenerates the expected
  `XCRemoteSwiftPackageReference`/`XCSwiftPackageProductDependency` entries; `xcodebuild -list`
  resolves the full Firebase dependency graph (Firebase 11.15.0 and transitives) over network;
  `xcodebuild ... -sdk iphonesimulator build CODE_SIGNING_ALLOWED=NO` succeeds end to end,
  including the existing Gradle "Build Compose framework" script phase, with no
  `GoogleService-Info.plist` present. Not verified, and not verifiable without the account above:
  actual push delivery to a real device, and a signed archive build.
