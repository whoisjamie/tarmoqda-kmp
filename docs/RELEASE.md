# Release process

Build internal dev, staging and production variants. Staging uses dedicated non-personal accounts. Production rollout progresses from internal distribution to a small monitored cohort and then full release. Flutter remains the rollback version until KMP health and journeys are proven.

Release gates include builds/tests, privacy and permission copy, icon/splash, signing, versioning, support/privacy/terms/account deletion, redacted crash reporting, delivery/login/application/message health and store metadata.

Run `./scripts/verify.sh` before a release candidate. It checks module/source boundaries, runs all shared tests, produces debug and optimized release Android APKs, compiles iOS and—on macOS—builds native Debug and Release simulator applications without signing.

Release metadata and Xcode settings must declare iOS 15.0 or later. The architecture gate keeps the checked-in Xcode project and its generator aligned with ADR 0002; lowering the target below Kotlin 2.4's supported floor is not an accepted release workaround.

The Android release toolchain is pinned to AGP 9.1.0 with Gradle 9.6.1 and Kotlin 2.4.10 (see `docs/adr/0006-agp-9-1-0-for-android-studio-compatibility.md` — reverted from 9.3.0 for Android Studio IDE sync compatibility; release minification with R8 was re-verified clean against this combination, with no Kotlin-metadata warnings). Direct prerelease dependency versions are release-gate failures; Material3 1.11.0-alpha07 is the sole documented exception because it is the Material artifact bundled by the approved stable Compose Multiplatform 1.11.1 release.

Debug uses `uz.tarmoqda.tarmoqda.kmp.dev`, a `-dev` version suffix and the development environment. Release uses `uz.tarmoqda.tarmoqda.kmp` and production by default. The Flutter production identifier is not claimed until replacement approval, signing, domain association and rollback readiness are complete.

GitHub Actions runs the same verification script for pushes to `main` and pull requests. An Android GitHub Release is created only from a semantic version tag such as `v1.2.3`. The tag supplies `TARMOQDA_VERSION_NAME`; the required `ANDROID_VERSION_CODE` repository variable supplies a positive, monotonically increasing Play Store build number. Gradle defaults to `0.1.0`/`1` only for local builds when these inputs are absent and rejects malformed values.

The tag workflow fails before building when any signing secret is missing, validates the version inputs, runs the architecture gate, and then publishes the signed AAB, APK and R8 mapping. `ANDROID_KEYSTORE_BASE64`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, `ANDROID_KEY_PASSWORD` and `GOOGLE_SERVICES_JSON` remain GitHub secrets; Firebase configuration and all store credentials remain outside source control. `GOOGLE_SERVICES_JSON` is base64 of `app/google-services.json` for the release applicationId and is required, not optional: `app/build.gradle.kts` applies the google-services and Crashlytics plugins only when that file is present, so a tag built without it would ship with push delivery and crash reporting silently disabled. The workflow decodes it, rejects invalid JSON, and rejects a file with no client registered for `uz.tarmoqda.tarmoqda.kmp`. Local release builds may remain unsigned when no signing environment variables are provided, but a partial signing environment is rejected.
