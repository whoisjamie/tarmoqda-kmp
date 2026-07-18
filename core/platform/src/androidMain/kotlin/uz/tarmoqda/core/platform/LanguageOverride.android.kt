package uz.tarmoqda.core.platform

import android.app.LocaleManager
import android.os.Build
import android.os.LocaleList
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat

/**
 * On API 33+, sets the per-app locale directly via the framework [LocaleManager] — the same
 * mechanism `adb shell cmd locale set-app-locales` uses. `AppCompatDelegate.setApplicationLocales`
 * is the documented cross-version API for this, but it silently no-ops for apps that never create
 * an `AppCompatDelegate` instance (this app uses a plain `ComponentActivity`, not
 * `AppCompatActivity`), so it's only used as the pre-33 fallback where no framework API exists.
 */
actual fun applyLanguageOverride(languageCode: String?) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val localeManager = requirePlatformContext().getSystemService(LocaleManager::class.java)
        localeManager.applicationLocales = if (languageCode == null) LocaleList.getEmptyLocaleList() else LocaleList.forLanguageTags(languageCode)
    } else {
        val locales = if (languageCode == null) LocaleListCompat.getEmptyLocaleList() else LocaleListCompat.forLanguageTags(languageCode)
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
