# Design system

The visual direction is professional, calm, trustworthy and candidate-focused. Shared branding is platform-consistent; back behavior, permissions, keyboard handling, haptics, pickers and external actions adapt to Android and iOS conventions.

## Quiet Executive direction

The selected 2026 redesign direction is **Quiet Executive**: an editorial, candidate-first system that feels established rather than decorative. Warm ivory is the default canvas, ink navy carries hierarchy, restrained mineral blue is reserved for actions and focus, and emerald is reserved for confirmed success. Dark mode preserves the same hierarchy with deep ink surfaces rather than switching to pure black.

Most information belongs on tonal surfaces or in grouped lists separated by dividers. Floating cards, borders and shadows are reserved for meaningful containment; they are not the default treatment for every row. Large page titles, compact section headings and calm metadata create the primary hierarchy. Gradients and ornamental elevation are not part of this direction.

Blue is reserved for brand, focus, navigation and primary actions. Neutral surfaces carry most content. Status uses icon, label and color together. Typography establishes obvious page, section, card and metadata hierarchy. Touch targets are at least 48×48 logical pixels.

Tokens cover semantic colors, typography, 4dp-based spacing, shapes, elevation and motion. Components cover buttons, text/phone/OTP fields, cards, chips, status badges, navigation, banners, dialogs, sheets, skeletons, empty/error/offline states and progress.

The shared implementation exposes `TarmoqdaColors`, `TarmoqdaSpacing` and `TarmoqdaSizes`, plus semantic Material color roles. The base spacing steps are 4, 8, 12, 16, 24, 32 and 48 logical pixels. Controls are at least 48dp high, primary form controls use 54dp, and phone content uses 24dp horizontal margins. Corners scale from 6dp utility shapes to 28dp feature surfaces. Elevation is normally zero; tonal contrast and spacing provide separation.

Shared primitives include page and section headings, icon-based headers, primary/secondary buttons, text fields, status/state panels, grouped surfaces and dividers, validation indicators, authentication scaffolding and semantic status badges. Feature code must prefer these primitives and promote a genuinely reusable pattern here before copying it.

Motion must be restrained, interruptible and disabled or simplified when reduced motion is requested. Every component supports light/dark themes, three languages, 200% text and screen-reader semantics.
