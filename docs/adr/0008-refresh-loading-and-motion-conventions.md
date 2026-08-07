# ADR 0008: Refresh, loading and motion conventions

Status: Accepted

## Decision

Four app-wide conventions for how screens report work and how navigation moves:

1. **Pull-to-refresh is the primary refresh affordance** on every list surface, via
   `TarmoqdaRefreshBox`. Error and empty states keep their explicit retry buttons.
2. **Shimmer skeletons stand in for the first load only.** A refresh over content already on screen
   leaves that content in place under the pull indicator.
3. **Pushed destinations slide; tab roots cross-fade.**
4. **Re-tapping the active tab scrolls it to the top**, and is the only navigation gesture that
   carries a haptic tick.

## Context

Before this change every screen reported both the first load and a reload with the same flag
(`loading`, `isLoading`) and the same widget (a centred `CircularProgressIndicator` inside
`ListStatus`). There was no way to reload a list without leaving the screen, no visual difference
between "nothing has loaded yet" and "nothing matched", and no navigation motion at all — every
destination change was an instant cut.

## Rationale

**Why pull rather than a refresh button.** Pull is the gesture both platforms have trained users to
expect on a list, and it costs no space in an already-full header. A button would have to live in a
top bar that on Jobs already carries saved, notifications and a filter trigger.

**Why keep the retry buttons anyway.** A pull gesture is undiscoverable on a screen with nothing to
pull. An empty or errored screen must carry a visible control, so `ListStatus`'s retry stays.

**Why skeletons only on the first load.** Replacing readable rows with moving grey bars during a
refresh takes information away from the user and gives back nothing — the pull indicator already
says work is in flight. This forced every list ViewModel to split its one busy flag into `loading`
(nothing to preserve) and `refreshing` (rows on screen), which is now the shape of every list state.

The same distinction applies to *who* asked. Profile refreshes automatically on entry, so it tracks
`isUserRefreshing` separately from the repository's own `isRefreshing`; driving the indicator from
the repository flag spun it every time the screen was opened.

**Why headers sit outside the refresh box.** The indicator drops in at the top of its container. On
Home, Applications and Profile the header was the first item *inside* the list, so the indicator
landed on the title and search field. Those headers are now pinned above the box.

**Why two motions.** Pushing a detail screen and switching tabs mean different things. A push goes
deeper, so it slides from the trailing edge and reverses on back. Switching tabs is lateral: sliding
would imply a hierarchy the five tabs do not have, and would fight the bar that stays put. Tab roots
cross-fade at 160ms, pushes slide at 280ms.

**Why haptics are rare.** Haptics stop meaning anything if every tap buzzes. They fire on exactly
five moments: application submitted, withdrawal confirmed, message sent, filters applied, and
re-tapping the active tab (where nothing visible happens, so the tick is the only acknowledgement).
`TarmoqdaHaptics` names these moments so screens ask for "a submission succeeded" rather than
picking a raw feedback constant. Compose Multiplatform routes them to the platform generator on both
Android and iOS, so no `expect`/`actual` is needed.

**Why empty states differ from errors.** An empty result and a failure are different facts and must
not look the same. `TarmoqdaEmptyState` gives "nothing here" a brand medallion, a heading and
guidance so it reads as a deliberate state; `StatePanel`/`ListStatus` stay for failures.

## Consequences

- Every list state now carries two busy flags. A new list screen that adds only `loading` will
  collapse into skeletons on pull — the `refreshing` flag is not optional.
- Tab list state is hoisted in `App.kt` rather than owned by each screen, so scroll-to-top can reach
  it. A new tab needs its state added there and threaded through the screen's `listState` parameter.
- `TarmoqdaRefreshBox` requires its content to be scrollable and to reach the top; the gesture only
  arms when the content is already at its start.

## Alternatives considered

**A refresh button in each top bar.** Rejected: costs space on every screen to duplicate a gesture
users already have.

**Shimmering during refresh as well.** Rejected: strictly worse than leaving the content still.

**Shared-element or scale transitions between destinations.** Rejected as premature — slide and fade
are what both platforms' users read as push/pop, and nothing in the app yet has a continuous element
across a boundary.
