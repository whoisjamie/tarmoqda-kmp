# Testing strategy

- Common unit tests: domain rules, validation, ViewModels, error mapping, pagination, timezone, profile completion, refresh concurrency and sync policy.
- Ktor MockEngine contracts: method, path, query, body, envelope, malformed response, status mapping, cancellation, upload, cookies and refresh.
- Room: DAO behavior, transactions, migrations, account isolation, search keys, deduplication and reconciliation.
- Compose: content/loading/empty/error/offline, rollback, navigation, dark mode, long translations, 200% text, compact layouts and keyboard-open forms.
- Platform: secure storage, notifications, deep links, image picker, permissions, lifecycle and external actions.
- End to end: registration through application tracking; session expiry; offline restart; message retry/acknowledgement; upload; push routing; logout clearing.

Today `scripts/check_architecture.sh` and `scripts/verify.sh` are the only automated gates (see below); there is no CI pipeline configured yet. Formatting checks, Detekt, dependency analysis, coverage, secret scanning and dependency audit are not wired and remain open engineering debt.

Session tests must verify access-token attachment, refresh authorization, flat/nested rotated-token parsing, original-request retry, definitive rejection clearing, transient failure retention and session-expiry presentation. Deep-link tests must reject unknown hosts/routes and unsafe IDs and must defer protected destinations while signed out.

Platform deep-link verification covers Android cold/warm intents, iOS custom URLs and universal links, latest-link replacement, exactly-once consumption, signed-out deferral, post-login delivery and unsupported-link fallback. Domain association must be checked separately in staging and production because it depends on hosted Android Asset Links and Apple App Site Association files.

## Automated repository gate

`scripts/check_architecture.sh` enforces feature isolation and scans production Kotlin sources for endpoint bypasses, credential-shaped literals, private keys and raw console logging. `scripts/verify.sh` runs this gate plus the shared test suite and debug/release Android and iOS builds. No GitHub Actions workflow exists yet (no `.github` directory is committed); running `scripts/verify.sh` locally before merging is the current substitute. A debug build alone is insufficient because optimized release toolchains and environment values differ.
