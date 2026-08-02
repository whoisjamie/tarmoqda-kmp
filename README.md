# Tarmoqda KMP

Independent Kotlin Multiplatform and Compose Multiplatform reimplementation of the Tarmoqda candidate app.

Start with [app.md](app.md), then [implementation status](docs/IMPLEMENTATION_STATUS.md). The parent Flutter project is read-only reference material and is not a dependency.

Targets: Android 24+ and iOS 15+. Languages: Uzbek, Russian and English.

Run the complete local release gate with `./scripts/verify.sh`. With an Android emulator or device connected, run the Login accessibility and keyboard suite with `./gradlew :feature:auth:presentation:connectedAndroidDeviceTest`. Debug and release builds use separate application IDs and API-environment configuration; release defaults to production. Credentials and signing configuration are never stored in this repository.
