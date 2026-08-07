package uz.tarmoqda.core.designsystem

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Standard pull-to-refresh container.
 *
 * Pull is the primary refresh affordance across every list screen: it is the gesture both platforms
 * have trained users to expect and it costs no space in the header. It is *not* the only one —
 * error and empty states keep their explicit retry buttons, because a pull gesture is undiscoverable
 * on a screen with nothing to pull.
 *
 * [content] must be a scrollable that reaches the top (a `LazyColumn` or `verticalScroll`);
 * the gesture only arms when the content is already scrolled to its start.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TarmoqdaRefreshBox(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val state = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize(),
        state = state,
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = state,
                isRefreshing = isRefreshing,
                modifier = Modifier.align(Alignment.TopCenter),
                containerColor = MaterialTheme.colorScheme.surface,
                color = MaterialTheme.colorScheme.primary,
            )
        },
        content = content,
    )
}

/** Non-scrolling variant for screens whose body is a single column rather than a list. */
@Composable
fun TarmoqdaRefreshScaffold(
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    TarmoqdaRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh, modifier = modifier) {
        Box(Modifier.fillMaxSize()) { content() }
    }
}
