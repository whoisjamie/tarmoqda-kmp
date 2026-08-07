package uz.tarmoqda.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.PendingSyncChip
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaCrest
import uz.tarmoqda.core.designsystem.TarmoqdaIcons
import uz.tarmoqda.core.designsystem.TarmoqdaProgressBar
import uz.tarmoqda.core.designsystem.TarmoqdaRefreshBox
import uz.tarmoqda.core.designsystem.TarmoqdaSizes
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.TarmoqdaStatCard
import uz.tarmoqda.feature.jobs.presentation.RecommendedSection
import uz.tarmoqda.feature.jobs.presentation.RecommendedState
import uz.tarmoqda.resources.Res
import uz.tarmoqda.resources.home_active_applications
import uz.tarmoqda.resources.home_finish_profile
import uz.tarmoqda.resources.home_open_profile
import uz.tarmoqda.resources.home_pending_sync
import uz.tarmoqda.resources.home_profile_percent
import uz.tarmoqda.resources.home_search_hint
import uz.tarmoqda.resources.home_upcoming_interviews

/**
 * The Home tab: a personalized dashboard, distinct from job search since the split in ADR 0007.
 *
 * Answers "what changed since I last opened this?" — profile readiness, activity counts,
 * recommendations — and hands intent-driven search to the Jobs tab. Lives in `composeApp` rather
 * than a feature module because it aggregates profile, applications, interviews and messaging
 * data, and features are not allowed to depend on one another.
 *
 * Every count is decorative: they are best-effort reads that fail silently upstream, so nothing
 * here surfaces an error state that would block the rest of the dashboard from rendering.
 */
@Composable
fun HomeDashboardScreen(
    displayName: String?,
    profileCompletionPercent: Int?,
    summary: HomeSummaryState,
    recommended: RecommendedState?,
    pendingSyncCount: Int,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenApplications: () -> Unit,
    onOpenInterviews: () -> Unit,
    onOpenJob: (String) -> Unit,
    onRetryRecommended: () -> Unit,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
) {
    Column(modifier.fillMaxSize()) {
        // The header stays put while the dashboard scrolls and refreshes: the search field and bell are
        // the two things a candidate reaches for most, and the pull indicator would otherwise drop
        // straight onto them.
        HomeHeader(
            displayName = displayName,
            onOpenSearch = onOpenSearch,
            onOpenProfile = onOpenProfile,
            onOpenNotifications = onOpenNotifications,
            unreadNotifications = summary.unreadNotifications,
        )
        TarmoqdaRefreshBox(isRefreshing = isRefreshing, onRefresh = onRefresh) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = TarmoqdaSpacing.sm, bottom = TarmoqdaSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
            ) {
                item {
                    Box(Modifier.padding(horizontal = TarmoqdaSpacing.md)) {
                        PendingSyncChip(pendingSyncCount, stringResource(Res.string.home_pending_sync, pendingSyncCount))
                    }
                }

                profileCompletionPercent?.takeIf { it < 100 }?.let { percent ->
                    item { ProfileCompletionCard(percent, onOpenProfile, Modifier.padding(horizontal = TarmoqdaSpacing.md)) }
                }

                item {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.md),
                        horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
                    ) {
                        TarmoqdaStatCard(
                            value = summary.activeApplications.toString(),
                            label = stringResource(Res.string.home_active_applications),
                            modifier = Modifier.weight(1f),
                            onClick = onOpenApplications,
                        )
                        TarmoqdaStatCard(
                            value = summary.upcomingInterviews.toString(),
                            label = stringResource(Res.string.home_upcoming_interviews),
                            modifier = Modifier.weight(1f),
                            valueColor = MaterialTheme.colorScheme.tertiary,
                            onClick = onOpenInterviews,
                        )
                    }
                }

                recommended?.let {
                    item {
                        Box(Modifier.padding(horizontal = TarmoqdaSpacing.md)) {
                            RecommendedSection(it, onRetryRecommended, onOpenProfile, onOpenJob)
                        }
                    }
                }
            }
        }
    }
}

/**
 * Avatar, search field and notification bell on a single row.
 *
 * The screen title is deliberately absent: the selected tab already names where the user is, so a
 * "Home" heading spent a full row restating it. That row now carries the three things a candidate
 * actually reaches for. The avatar opens Profile — the LinkedIn placement rather than a sixth tab,
 * since all five slots are taken.
 *
 * The search field is a button rather than a live input: typing belongs on Jobs, where results,
 * filters and sort live, so tapping switches tab instead of duplicating a second search surface.
 */
@Composable
private fun HomeHeader(
    displayName: String?,
    onOpenSearch: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenNotifications: () -> Unit,
    unreadNotifications: Int,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.secondaryContainer,
                        MaterialTheme.colorScheme.background,
                    ),
                ),
            )
            .padding(horizontal = TarmoqdaSpacing.md)
            .padding(top = TarmoqdaSpacing.xs, bottom = TarmoqdaSpacing.sm)
            .heightIn(min = TarmoqdaSizes.minimumTouchTarget),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
    ) {
        val profileLabel = stringResource(Res.string.home_open_profile)
        Box(
            Modifier
                .size(TarmoqdaSizes.minimumTouchTarget)
                .clickable(role = Role.Button, onClick = onOpenProfile)
                .semantics { contentDescription = profileLabel },
            contentAlignment = Alignment.Center,
        ) {
            TarmoqdaCrest(
                name = displayName?.takeIf(String::isNotBlank) ?: "?",
                key = displayName.orEmpty(),
                size = 34.dp,
                shape = CircleShape,
            )
        }
        Surface(
            onClick = onOpenSearch,
            modifier = Modifier.weight(1f).heightIn(min = 40.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Row(
                Modifier.padding(horizontal = TarmoqdaSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
            ) {
                Icon(
                    imageVector = TarmoqdaIcons.Briefcase,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(17.dp),
                )
                Text(
                    text = stringResource(Res.string.home_search_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        uz.tarmoqda.feature.jobs.presentation.NotificationBellButton(
            unread = unreadNotifications,
            onClick = onOpenNotifications,
        )
    }
}

/** Profile readiness, framed as the next action rather than a bare percentage. */
@Composable
private fun ProfileCompletionCard(percent: Int, onOpenProfile: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onOpenProfile,
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
    ) {
        Column(
            Modifier.padding(TarmoqdaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(Res.string.home_finish_profile),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(Res.string.home_profile_percent, percent),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            TarmoqdaProgressBar(
                percent = percent,
                trackColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.28f),
                barColor = MaterialTheme.colorScheme.onPrimary,
                height = 6.dp,
            )
        }
    }
}
