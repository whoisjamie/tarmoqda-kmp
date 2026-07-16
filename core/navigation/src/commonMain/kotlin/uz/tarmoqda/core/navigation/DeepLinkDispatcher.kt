package uz.tarmoqda.core.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * A central, thread-safe dispatcher for deep link URIs.
 *
 * Platform-specific shells (Android Activity Intents, iOS AppDelegate URLs) submit raw link strings
 * to this dispatcher. The application navigation graph listens to the [pendingUri] stream, validates
 * the URI against an allowlist, check authentication state, performs the redirection, and then calls
 * [consume] to clear the state and prevent duplicate navigations (e.g. on configuration changes).
 */
class DeepLinkDispatcher {
    private val mutablePendingUri = MutableStateFlow<String?>(null)
    
    /** Stream of pending, unconsumed deep links. */
    val pendingUri: StateFlow<String?> = mutablePendingUri.asStateFlow()

    /**
     * Submits a raw deep-link URI for the application to resolve and navigate to.
     */
    fun submit(uri: String?) {
        mutablePendingUri.value = uri?.trim()?.takeIf(String::isNotEmpty)
    }

    /**
     * Consumes the current pending URI, clearing it to prevent duplicate navigation triggers.
     */
    fun consume(uri: String) {
        if (mutablePendingUri.value == uri) mutablePendingUri.value = null
    }
}

