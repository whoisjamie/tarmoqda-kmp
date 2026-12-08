# Tarmoqda KMP

Independent Kotlin Multiplatform and Compose Multiplatform reimplementation of the Tarmoqda candidate app.

Start with [app.md](app.md), then [implementation status](docs/IMPLEMENTATION_STATUS.md). The parent Flutter project is read-only reference material and is not a dependency.

## Development

Open the root Gradle project in Android Studio for Android development. For iOS, open `iosApp/iosApp.xcodeproj` in Xcode on macOS and select a simulator. Follow the configuration notes in [app.md](app.md) before connecting to a backend.

Shared code lives in `composeApp`, `core`, and `feature`. Platform entry points live in `app` and `iosApp`.

Targets: Android 24+ and iOS 15+. Languages: Uzbek, Russian and English.

Run the complete local release gate with `./scripts/verify.sh`. With an Android emulator or device connected, run the Login accessibility and keyboard suite with `./gradlew :feature:auth:presentation:connectedAndroidDeviceTest`. Debug and release builds use separate application IDs and API-environment configuration; release defaults to production. Credentials and signing configuration are never stored in this repository.
