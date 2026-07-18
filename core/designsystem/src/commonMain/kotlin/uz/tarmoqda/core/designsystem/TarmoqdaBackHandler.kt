package uz.tarmoqda.core.designsystem

import androidx.compose.runtime.Composable
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.rememberNavigationEventState

/**
 * Intercepts the system back gesture/button while [enabled], calling [onBack] instead of the
 * default navigation pop.
 *
 * Thin wrapper over `androidx.navigationevent`'s [NavigationBackHandler] — the replacement for
 * Compose Multiplatform's deprecated `ui-backhandler` `BackHandler` — so screens keep the simple
 * `BackHandler { ... }` call shape and the underlying API is swappable in one place.
 */
@Composable
fun TarmoqdaBackHandler(enabled: Boolean = true, onBack: () -> Unit) {
    NavigationBackHandler(
        state = rememberNavigationEventState(NavigationEventInfo.None),
        isBackEnabled = enabled,
        onBackCompleted = onBack,
    )
}
