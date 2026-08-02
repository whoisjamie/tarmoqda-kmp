# Design QA

## Scope and evidence

- Directional source: session design artifact `exec-80e4f8e9-d822-48ff-bd2f-d5730d6e0518.png`
- Android implementation capture: `build/design-audit/final-android-first-run-pass.png`
- Combined comparison input: `build/design-audit/final-reference-comparison.png`
- Device: Android API 36.1 emulator, 1080 × 2400.

The source is the selected Quiet Executive direction for authenticated Home rather than a literal first-run specification. The comparison therefore evaluates the shared visual system—palette, typography, spacing, shape, density, icon language and hierarchy—while the implementation capture verifies the real first-run state and platform chrome at the same mobile aspect ratio.

## Findings and resolution

1. **P1 · behavior/platform:** the first launch requested Android notification permission before the user had signed in or encountered notification value. This interrupted onboarding and hid the product UI. Fixed by requesting the permission only after an authenticated user intentionally opens Notification Center. The Android API/grant decision is covered by a JVM test.
2. **P1 · navigation:** first run displayed an actionable back arrow with no valid destination. Fixed by making the shared auth scaffold back action optional and removing it from the root onboarding screen.
3. **P1 · content/state:** the device-locale copy could be English while Uzbek appeared preselected, creating a false language choice. Fixed by requiring an explicit selection and disabling Continue until one is made; a shared ViewModel test covers the initial and selected states.

## Final comparison

- **Typography:** strong ink-navy display hierarchy and calmer supporting copy preserve the editorial target. Text wraps without clipping at the captured viewport.
- **Spacing/layout:** consistent outer gutters, generous section rhythm, aligned card content and a stable bottom action area. No overlaps, clipped controls or accidental dead space were found.
- **Colors/tokens:** warm ivory background, white editorial surface, ink-navy text and mineral-blue selection states match the selected direction with readable contrast. The disabled action is visibly distinct without disappearing.
- **Shape/surfaces:** restrained zero-elevation surfaces and consistent rounded geometry avoid generic nested-card noise.
- **Icons/assets:** radio controls use the platform Material icon language; no emoji, text glyph or handcrafted SVG substitutes are present. First run intentionally needs no decorative imagery.
- **States/interactions:** language rows are full-width tap targets, selection is explicit, Continue is correctly disabled until selection, and the OS permission no longer blocks entry.
- **Accessibility/resilience:** practical 48dp-or-larger targets, semantic radio controls, heading hierarchy, localized copy, scrollable content and a fixed reachable primary action are present. Source search found no remaining UI-glyph substitutes in the redesigned entry flow.
- **AI-shortcut artifacts:** no decorative blobs, fake avatars, CSS/vector stand-ins or gratuitous shadows were found.

No open P0, P1 or P2 visual/interaction findings remain in the captured release state. Physical-device TalkBack and VoiceOver traversal remains a documented release follow-up rather than an implementation defect found in this pass.

final result: passed
