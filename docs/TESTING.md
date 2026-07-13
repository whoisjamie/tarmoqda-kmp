# Testing strategy

- Common unit tests: domain rules, validation, ViewModels, error mapping, pagination, timezone, profile completion, refresh concurrency and sync policy.
- Ktor MockEngine contracts: method, path, query, body, envelope, malformed response, status mapping, cancellation, upload, cookies and refresh.
- Room: DAO behavior, transactions, migrations, account isolation, search keys, deduplication and reconciliation.
- Compose: content/loading/empty/error/offline, rollback, navigation, dark mode, long translations, 200% text, compact layouts and keyboard-open forms.
- Platform: secure storage, notifications, deep links, image picker, permissions, lifecycle and external actions.
- End to end: registration through application tracking; session expiry; offline restart; message retry/acknowledgement; upload; push routing; logout clearing.

CI must run formatting checks, Detekt, dependency analysis, common tests, Android build/tests, iOS simulator build/tests, Room schema validation, coverage, secret scanning and dependency audit.

Session tests must verify access-token attachment, refresh authorization, flat/nested rotated-token parsing, original-request retry, definitive rejection clearing, transient failure retention and session-expiry presentation. Deep-link tests must reject unknown hosts/routes and unsafe IDs and must defer protected destinations while signed out.

Platform deep-link verification covers Android cold/warm intents, iOS custom URLs and universal links, latest-link replacement, exactly-once consumption, signed-out deferral, post-login delivery and unsupported-link fallback. Domain association must be checked separately in staging and production because it depends on hosted Android Asset Links and Apple App Site Association files.

## Automated repository gate

`scripts/check_architecture.sh` enforces feature isolation and scans production Kotlin sources for endpoint bypasses, credential-shaped literals, private keys and raw console logging. The KMP GitHub Actions workflow runs shared/Android checks on Linux and native iOS Debug/Release checks on macOS. A debug build alone is insufficient because optimized release toolchains and environment values differ.
