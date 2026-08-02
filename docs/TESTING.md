# Testing strategy

- Common unit tests: domain rules, validation, ViewModels, error mapping, pagination, timezone, profile completion, refresh concurrency and sync policy.
- Ktor MockEngine contracts: method, path, query, body, envelope, atomic rejection of mixed valid/malformed lists and required nested records, status mapping, cancellation, upload, cookies and refresh.
- Room: DAO behavior, transactions, migrations, account isolation, search keys, deduplication and reconciliation.
- Offline compatibility queue: startup/delegate ordering, serialized execution, transient retention, terminal retention, and server-acknowledged mutation behavior.
- Compose: content/loading/empty/error/offline, rollback, navigation, dark mode, long translations, 200% text, compact layouts and keyboard-open forms.
- Platform: secure storage, notifications, deep links, image picker, permissions, lifecycle and external actions.
- End to end: registration through application tracking; session expiry; offline restart; message retry/acknowledgement; upload; push routing; logout clearing.

`scripts/check_architecture.sh` and `scripts/verify.sh` are the automated repository gates. GitHub Actions runs the complete verification script for pushes to `main` and pull requests. Formatting checks, Detekt, dependency analysis, coverage, secret scanning and dependency audit are not wired and remain open engineering debt.

The shared Android KMP convention enables `withHostTest {}`, attaching shared domain, data and ViewModel tests in `commonTest` to Android/JVM host-test compilations. Only presentation modules with Robolectric suites opt into Android resource packaging, avoiding that cost across ordinary host tests. Stable Robolectric 4.16.1 covers isolated Login, application-submission and conversation behavior on Android, while the native Compose harness runs the equivalent suites on the iOS Simulator.

Authentication also owns a scoped `androidDeviceTest` suite using stable AndroidX Test Runner 1.7.0, JUnit extension 1.3.0 and Espresso 3.7.0. It verifies Login input/password semantics, localized field-error exposure, 48dp action targets and actual IME visibility while primary actions remain displayed. `scripts/verify.sh` assembles this test APK so CI detects compilation or packaging regressions; execute it on connected hardware or an emulator with `./gradlew :feature:auth:presentation:connectedAndroidDeviceTest`. The current device evidence is Android 16/API 36.1. Manual screen-reader navigation and visual review on representative physical devices remain release-acceptance work.

Session tests must verify access-token attachment, refresh authorization, flat/nested rotated-token parsing, original-request retry, definitive rejection clearing, transient failure retention and session-expiry presentation. Deep-link tests must reject unknown hosts/routes and unsafe IDs and must defer protected destinations while signed out.

Platform deep-link verification covers Android cold/warm intents, iOS custom URLs and universal links, latest-link replacement, exactly-once consumption, signed-out deferral, post-login delivery and unsupported-link fallback. Domain association must be checked separately in staging and production because it depends on hosted Android Asset Links and Apple App Site Association files.

## Automated repository gate

`scripts/check_architecture.sh` enforces feature isolation, scans production Kotlin sources for endpoint bypasses, credential-shaped literals, private keys and raw console logging, rejects direct prerelease dependency versions except the documented Material3 artifact bundled by stable Compose Multiplatform, and keeps the checked-in/generated Xcode deployment target at iOS 15. `scripts/verify.sh` runs this gate plus the shared test suite, Login device-test APK assembly, debug/release Android builds, iOS Kotlin compilation and native Debug/Release simulator builds on macOS. The gate bounds Gradle workers and serializes Xcode builds to stay below macOS/hosted-runner process limits. The CI workflow invokes this same script so local and hosted gates cannot silently drift. Run it locally before opening or merging a release-facing change; a debug build alone is insufficient because optimized release toolchains and environment values differ.
