package uz.tarmoqda.core.platform

import platform.Foundation.NSUserDefaults

actual fun applyLanguageOverride(languageCode: String?) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (languageCode == null) {
        defaults.removeObjectForKey(APPLE_LANGUAGES_KEY)
    } else {
        defaults.setObject(listOf(languageCode), APPLE_LANGUAGES_KEY)
    }
}

private const val APPLE_LANGUAGES_KEY = "AppleLanguages"
