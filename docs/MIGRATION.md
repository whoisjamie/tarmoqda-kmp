# Migration contract

## Reference method

Inspect Flutter routes, repositories, DTOs, controllers, localization and tests to extract observable behavior. Confirm behavior against backend contracts where possible. Reimplement idiomatically; do not translate Dart mechanically or copy widget structure.

## Delivery

Build vertical slices in this order: foundation, auth, profile, home, jobs/companies, applications, interviews, notifications, messaging and settings. Each slice includes UI, domain, network, Room, offline behavior, tests and documentation.

Development uses `uz.tarmoqda.tarmoqda.kmp.dev` (debug build, applied via the `:app` module's `applicationIdSuffix`); there is no separate staging identifier today. The production identifier `uz.tarmoqda.tarmoqda.kmp` is used only for store replacement preparation. Flutter remains the production rollback until KMP acceptance passes.

The replacement supports Android 24+ and iOS 15+. ADR 0002 supersedes the original iOS 14 target because Kotlin 2.4 and the generated Compose framework use iOS 15 as their supported minimum. Migration acceptance and store metadata must not claim iOS 14 compatibility.

Flutter tracked files must have no additional changes attributable to this project. Compare the parent working tree before and after each milestone because it already contains user-owned changes.
