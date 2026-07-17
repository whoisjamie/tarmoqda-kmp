# Flutter-to-KMP parity matrix

| Area | Flutter reference | KMP state | Redesign target | Verification |
| --- | --- | --- | --- | --- |
| Foundation | Theme, localization, router, feedback | Functional foundation; component system/UI tests incomplete | Shared adaptive design system | Android/iOS debug/release shells pass; UI evidence pending |
| Authentication | Login, phone, OTP, registration, recovery | Complete for verified contracts | Resumable field-safe flow | Domain/data/ViewModel, refresh, deep-link, session-expiry and local-scope tests passing |
| Profile | Setup and seven resume sections | Complete except gated avatar upload | All seven sections, adaptive dates, safe full-array writes and offline overview | Android/iOS contract, repository and ViewModel tests passing; upload contract pending |
| Home | Dashboard and quick actions | In progress | Search-first Home, profile completion, recommendations, saved entry and offline status integrated; application activity next | Search/recommendation/offline ViewModel and contract tests passing |
| Jobs/companies | Search, saved, detail, company | Complete for verified contracts | Offline search/detail/company, account-scoped saved jobs, cancellation, filters, salary and paging; named lookups await a backend contract | Android/iOS contract, Room v3 migration and cache tests passing |
| Applications | List, apply, withdraw | Complete for verified contracts | Resume eligibility, retained screening drafts, duplicate-safe submit, paginated tracking, derived progression and guarded withdrawal | Android/iOS contract, ViewModel, Room v4 and build verification |
| Interviews | Candidate interview list | Complete for verified contract | Account-cached, timezone-aware timeline with validated meeting, phone, directions and capability-gated calendar actions | Android/iOS domain, contract, Room v5 and build verification |
| Notifications | List and mutations | Complete for verified REST contracts; native push gated | Offline unified center with unread filtering, pagination, optimistic rollback and safe destinations | Android/iOS contract, ViewModel, destination, Room v6 and build verification |
| Messaging | Conversations, last message, send/read/archive | Complete for verified REST contract; history/socket gated | Offline conversation list and session-resilient acknowledged sending without fabricated history | Android/iOS contract, delivery-state, rollback, Room v7 and build verification |
| Settings | Privacy/support/account | Complete for verified capabilities; deletion/preferences gated | Localized device preferences, legal/support, safe diagnostics and cache-clearing confirmed logout | Domain/state tests plus Android/iOS route compilation |
