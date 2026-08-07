# ADR 0007: Bottom navigation, and splitting Home from job search

Status: Accepted

## Decision

Introduce a five-destination bottom navigation bar (Home, Jobs, Applications, Messages, Settings)
and split the former Home screen into two: a new dashboard at `HomeRoute` and job search at a new
`JobsRoute`.

## Context

Before this change there was no bottom navigation anywhere in the app. `HomeRoute` rendered
`JobSearchScreen`, which doubled as a hub: it carried the search field, filters and result list
*and* entry-point buttons for Saved, Companies, Applications, Interviews, Notifications, Messages,
Profile and Settings. Every one of those nine destinations was reachable only by first returning to
Home, and the result list began roughly four screens of controls down the page.

## Rationale

**Why split rather than keep one screen.** Search needs a surface of its own: a filter control with
an active count, a result count, sort, and pagination. Those cannot coexist with a personalized
dashboard without one crowding the other — which is exactly what the old screen demonstrated. The
two also answer different questions: Home answers "what changed since I last opened this?", Jobs
answers "find me something". Splitting lets each keep its own scroll position, which a single
screen could not.

**Why five tabs, and why these five.** There are nine top-level destinations and five slots.
Applications and Messages earn slots because they are where a candidate returns repeatedly and
where unread state accumulates. Settings earns one because it now also hosts the profile entry
point that Home used to carry. That leaves Notifications and Interviews:

- **Notifications** moved to a bell with an unread dot in the Home and Jobs top bars. This is the
  conventional placement, and notifications are a transient inbox rather than a place to dwell.
- **Interviews** is reached from Home (which surfaces the next upcoming one) and from Application
  Detail, where an interview is a stage of the application that produced it. It remains a full
  destination and route; only its entry points changed.

**Why the bar lives in the shell.** It is hosted by a single `Scaffold` in `App.kt` and shown by
`isBottomNavigationRoute`, rather than by each tab root rendering its own. One bar means switching
tabs never re-animates it, and every pushed screen (job detail, apply, chat, editors) drops it
automatically instead of each having to remember not to draw it. A pushed screen showing the bar
would read as a top-level destination and let the user swap tabs mid-task.

**Tab switching semantics.** `navigateToTab` pops to the graph's start destination with
`saveState`, plus `launchSingleTop` and `restoreState`. Each tab keeps its own scroll and state,
the back stack holds one entry per tab rather than a trail of every tab ever visited, and back from
any tab returns to the start destination.

## Onboarding, and a restart hazard

The three benefit lines that were cramped above the language picker became three slides in a new
`OnboardingRoute`, shown *after* language selection so their copy renders in the language the user
just chose — previously they appeared in English before the user had said they read English.

This reordering exposed a real hazard. `applyLanguageOverride` can restart the Android process
(via `AppCompatDelegate`). The language step used to also call `setOnboardingComplete()`, so had
the slides simply been appended after it, that restart would have landed the user in an app that
already considered first run finished, skipping the slides entirely. Language and onboarding are
now two separate persisted facts, and the start destination reads both:

| `languageCode` | `onboardingComplete` | Start destination |
|---|---|---|
| `null` | — | `LanguageSelectionRoute` |
| set | `false` | `OnboardingRoute` |
| set | `true` | `HomeRoute` / `LoginRoute` |

Covered by `FirstRunFlowTest`, including the resume-after-restart case.

## Consequences

- `JobsRoute` and `OnboardingRoute` are added and both are protected/first-run routes as
  appropriate; `bottomNavigationRoutes` and `isBottomNavigationRoute` are added alongside them.
- A deep link to `jobs` with no ID now opens the search tab instead of resolving as unsupported —
  it had no destination to open before. Still session-gated. `DeepLinkResolverTest` asserts the new
  contract explicitly rather than having its old assertion quietly deleted.
- `JobSearchScreen` loses its hub parameters (profile completion, cross-feature callbacks, activity
  counts) and gains a filter sheet. `HomeDashboardScreen` lives in `composeApp`, not a feature
  module, because it aggregates profile, applications, interviews and messaging data, and features
  may not depend on one another.
- `NotificationBellButton` is public rather than internal for the same reason: Home reuses the
  jobs-module control instead of a second copy.
- No API contract, offline-mutation rule, session/route guard, capability gate, minimum OS version
  or supported language changed. This sits inside the UI/UX phase boundary documented in
  `docs/FINAL_REVIEW.md`.
