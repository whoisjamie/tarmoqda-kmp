# UI redesign inventory

## Direction and scope

The selected visual target is Product Design option 1, **Quiet Executive**. The redesign covers every navigable screen, every overlay that changes a candidate decision, and the loading/refresh/content/empty/cached/offline/error/pending/success states required by `app.md`. Business behavior and backend contracts remain unchanged.

## Screen inventory

| Area | Screens and overlays | Redesign status |
| --- | --- | --- |
| Foundation | session restoration/foundation fallback, value-led first run, language selection | first visual pass complete; visual QA pending |
| Authentication | sign in, phone entry, OTP, account creation, password recovery | first visual pass complete |
| Home and discovery | search-first home, recommendations, filters, saved jobs, job detail, company search, company profile, report dialog | first visual pass complete; visual QA pending |
| Profile | overview, basics, contact, skills/languages/interests, experience, education, job preferences, discard/delete confirmations, date picker | first visual pass complete; visual QA pending |
| Applications | list, stage filters, eligibility/apply, screening answers, detail/progression, withdrawal confirmation | first visual pass complete; visual QA pending |
| Interviews | grouped schedule, detail, unavailable-action warnings | first visual pass complete; visual QA pending |
| Notifications | all/unread center, pagination and delete/rollback states | first visual pass complete; visual QA pending |
| Messaging | active/archived conversations, chat, pending/failed/sent message states, archive confirmation | first visual pass complete; visual QA pending |
| Settings | settings, language/appearance pickers, notification preferences, logout confirmation, diagnostics, account deletion confirmation | first visual pass complete; visual QA pending |

## Missing experience audit

These product-contract experiences are not yet represented as complete first-class UI and will be resolved during the relevant feature pass:

- Value-led onboarding is now three slides shown *after* language selection (ADR 0007), so its copy renders in the language the user just chose. This required splitting the first-run preference into two facts — language chosen, and slides seen — because `applyLanguageOverride` can restart the Android process, and a single flag would have marked first run complete before the slides were shown.
- The blue-palette migration is complete at token level: every screen consuming semantic Material tokens picked it up without edits. Component-level upgrades are now applied to job cards, Home, the Jobs tab, applications (crest, stage pill, row progress, vertical stage timeline), interviews (date block, type icon, muted past/cancelled), messaging (avatar crest, segmented scope), notifications (typed colour tiles, segmented scope) and profile (per-section complete/missing state). Settings keeps its existing grouped-row structure on the new palette; adding icon tiles there is decoration rather than added information and was deliberately deferred.
- Interview date blocks use a numeric month. No localized month formatter exists in common code, and a hardcoded English short name would be wrong for the Uzbek and Russian locales the app defaults to. Localized short-month resources would be the fix if a name is wanted.
- A protected, read-only recruiter-facing profile preview is now reachable from Profile and renders the candidate's current recruiter-relevant sections without requiring an unverified backend endpoint.
- Job sorting and named region/field filters remain blocked by unverified lookup/API contracts and must not be invented.
- Notification preferences and account deletion are now confirmed, wired and enabled (ADR 0003); account deletion is gated behind a destructive confirmation rather than a disabled state.
- iOS calendar insertion, realtime socket messaging and production push setup remain externally blocked and must remain truthful rather than visually simulated. Paginated message history is implemented over REST and is no longer blocked.
- Dedicated skeletons and complete maintenance, permission, session-expired and rate-limit presentations are inconsistent across features.

## Acceptance matrix

Each feature pass must verify light and dark themes, Uzbek/Russian/English copy, a compact phone viewport, 200% text, 48dp touch targets, keyboard-safe forms, screen-reader labels, non-color status communication and the states declared in `app.md`. Visual handoff additionally requires source-versus-implementation capture and a passing `design-qa.md`.
