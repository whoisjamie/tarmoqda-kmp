# Design system

The visual direction is professional, calm, trustworthy and candidate-focused. Shared branding is platform-consistent; back behavior, permissions, keyboard handling, haptics, pickers and external actions adapt to Android and iOS conventions.

## Direction

The current direction aligns the app with the tarmoqda.uz web product so the two read as one
brand. **Blue `#2563EB`**, sampled from the website's primary call to action, is the single action
colour — buttons, links, selected state, the wordmark. Content sits on a faintly blue-tinted
canvas (`#F6F9FF`) rather than pure white, which keeps white cards legible as foreground. Dark mode
preserves the same hierarchy on a deep navy ground rather than switching to pure black.

Semantic colour is reserved and never decorative: amber for "needs your attention", green for
confirmed/verified/remote, violet for interviews, red only for destructive actions. Status is
always carried by icon or label as well as colour.

This supersedes the earlier **Quiet Executive** direction (warm ivory canvas, ink navy hierarchy,
mineral-blue accents). Legacy colour names survive as aliases in `TarmoqdaColors` so screens
consuming semantic Material tokens migrated without per-screen edits; new code should prefer the
Material scheme or the explicit blue/neutral scales.

### Icon language

Icons are stroked on a 24dp grid at a uniform 1.9 weight, drawn in `TarmoqdaIcons`.
`material-icons-core` has no briefcase or chat-bubble glyph and offers only filled marks, which
would mix filled and stroked icons in a single navigation bar; `material-icons-extended` would add
roughly ten megabytes for a handful of glyphs.

Most information belongs on tonal surfaces or in grouped lists separated by dividers. Floating cards, borders and shadows are reserved for meaningful containment; they are not the default treatment for every row. Large page titles, compact section headings and calm metadata create the primary hierarchy. Gradients and ornamental elevation are not part of this direction.

Blue is reserved for brand, focus, navigation and primary actions. Neutral surfaces carry most content. Status uses icon, label and color together. Typography establishes obvious page, section, card and metadata hierarchy. Touch targets are at least 48×48 logical pixels.

Tokens cover semantic colors, typography, 4dp-based spacing, shapes, elevation and motion. Components cover buttons, text/phone/OTP fields, cards, chips, status badges, navigation, banners, dialogs, sheets, skeletons, empty/error/offline states and progress.

The shared implementation exposes `TarmoqdaColors`, `TarmoqdaSpacing` and `TarmoqdaSizes`, plus semantic Material color roles. The base spacing steps are 4, 8, 12, 16, 24, 32 and 48 logical pixels. Controls are at least 48dp high, primary form controls use 54dp, and phone content uses 24dp horizontal margins. Corners scale from 6dp utility shapes to 28dp feature surfaces. Elevation is normally zero; tonal contrast and spacing provide separation.

Shared primitives include page and section headings, icon-based headers, primary/secondary buttons, text fields, status/state panels, grouped surfaces and dividers, validation indicators, authentication scaffolding and semantic status badges. Feature code must prefer these primitives and promote a genuinely reusable pattern here before copying it.

### Loading, refresh and empty states

Pull-to-refresh (`TarmoqdaRefreshBox`) is the primary refresh affordance on every list surface; error
and empty states keep their explicit retry buttons because a pull gesture is undiscoverable on a
screen with nothing to pull. Screen headers sit *above* the refresh box, not inside the scrolling
list, so the indicator cannot land on the title.

Shimmer skeletons (`TarmoqdaSkeleton`, `TarmoqdaSkeletonLine`, `TarmoqdaListItemSkeleton`,
`TarmoqdaListSkeleton`) stand in for the **first** load only. A refresh over content already on
screen leaves that content in place. This means every list state carries two busy flags — `loading`
for "nothing to preserve" and `refreshing` for "rows on screen" — and a new list screen that adds
only the first will collapse into skeletons on pull. Skeletons are hidden from screen readers.

`TarmoqdaEmptyState` gives "nothing here" a brand medallion, a heading, guidance and an optional
action, so an empty result reads as a deliberate state. Failures keep `StatePanel`/`ListStatus`: an
empty result and an error are different facts and must not look the same.

### Motion and haptics

Pushed destinations slide in from the trailing edge over 280ms and reverse on back; tab roots
cross-fade over 160ms, because switching tabs is lateral rather than deeper. Re-tapping the active
tab scrolls it to the top.

`rememberTarmoqdaHaptics()` names the moments worth feeling — `success`, `failure`, `toggleOn`,
`toggleOff`, `threshold`, `longPress` — rather than exposing raw feedback constants. They are used
sparingly: application submitted, withdrawal confirmed, message sent, filters applied, and active-tab
re-tap. Haptics stop meaning anything if every tap buzzes. Compose Multiplatform routes them to the
platform generator on both Android and iOS, so no `expect`/`actual` is involved.

Motion must be restrained, interruptible and disabled or simplified when reduced motion is requested. Every component supports light/dark themes, three languages, 200% text and screen-reader semantics.
