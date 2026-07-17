# Release process

Build internal dev, staging and production variants. Staging uses dedicated non-personal accounts. Production rollout progresses from internal distribution to a small monitored cohort and then full release. Flutter remains the rollback version until KMP health and journeys are proven.

Release gates include builds/tests, privacy and permission copy, icon/splash, signing, versioning, support/privacy/terms/account deletion, redacted crash reporting, delivery/login/application/message health and store metadata.

Run `./scripts/verify.sh` before a release candidate. It checks module/source boundaries, runs all shared tests, produces debug and optimized release Android APKs, compiles iOS and—on macOS—builds native Debug and Release simulator applications without signing.

Debug uses `uz.tarmoqda.tarmoqda.kmp.dev`, a `-dev` version suffix and the development environment. Release uses `uz.tarmoqda.tarmoqda.kmp` and production by default. The Flutter production identifier is not claimed until replacement approval, signing, domain association and rollback readiness are complete.

No CI pipeline is configured yet (see `docs/TESTING.md`); `scripts/verify.sh` must be run locally before a release candidate. Signing credentials, Firebase configuration and store secrets remain outside source control.
