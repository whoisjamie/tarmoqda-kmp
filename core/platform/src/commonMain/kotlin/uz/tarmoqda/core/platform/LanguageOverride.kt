package uz.tarmoqda.core.platform

/**
 * Applies (or clears) an in-app language override at the OS level, so subsequent resource
 * resolution — including Compose Multiplatform string resources, which read the platform's
 * current locale rather than exposing an override hook of their own — picks it up.
 *
 * Android applies the change immediately via the AndroidX per-app language API; the current
 * screen may be recreated to reflect it. iOS persists the override, but Apple provides no API
 * to reload already-loaded localized resources mid-session, so it only takes full effect after
 * the app is next launched fresh.
 *
 * @param languageCode BCP-47 language tag (e.g. "uz", "ru", "en"), or `null` to follow the
 *   device's system language again.
 */
expect fun applyLanguageOverride(languageCode: String?)
