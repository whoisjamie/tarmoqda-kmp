package uz.tarmoqda.core.navigation

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Platform shells submit raw links; shared navigation validates and consumes them once. */
class DeepLinkDispatcher {
    private val mutablePendingUri = MutableStateFlow<String?>(null)
    val pendingUri: StateFlow<String?> = mutablePendingUri.asStateFlow()

    fun submit(uri: String?) {
        mutablePendingUri.value = uri?.trim()?.takeIf(String::isNotEmpty)
    }

    fun consume(uri: String) {
        if (mutablePendingUri.value == uri) mutablePendingUri.value = null
    }
}
