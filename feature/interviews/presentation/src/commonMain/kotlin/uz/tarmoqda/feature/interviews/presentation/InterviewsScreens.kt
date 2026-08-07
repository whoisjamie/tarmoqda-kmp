package uz.tarmoqda.feature.interviews.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.*
import uz.tarmoqda.core.platform.CalendarEvent
import uz.tarmoqda.feature.interviews.domain.Interview
import uz.tarmoqda.feature.interviews.domain.InterviewBucket
import uz.tarmoqda.feature.interviews.domain.InterviewStatus
import uz.tarmoqda.feature.interviews.domain.InterviewType
import uz.tarmoqda.feature.interviews.resources.*

@Composable fun InterviewsScreen(
    state: InterviewsState, 
    nowEpochMillis: Long, 
    onBack: () -> Unit, 
    onRetry: () -> Unit, 
    onOpen: (String) -> Unit
) { 
    val grouped = state.items.groupBy { it.bucket(nowEpochMillis) }
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(horizontal = TarmoqdaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md)
    ) { 
        ScreenHeader(stringResource(Res.string.interviews_title), onBack)
        
        CachedStatusChip(state.offline, stringResource(if (state.stale) Res.string.interviews_cached_stale else Res.string.interviews_cached))
        
        if (state.error != null && state.items.isEmpty()) {
            ListStatus(
                loading = false,
                errorMessage = stringResource(Res.string.interviews_error),
                retryLabel = stringResource(Res.string.interviews_retry),
                onRetry = onRetry
            )
        }

        TarmoqdaRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRetry,
            modifier = Modifier.weight(1f),
        ) {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
                // Skeletons for the first load only; a refresh keeps the rows already grouped below.
                if (state.loading && state.items.isEmpty()) {
                    item(key = "skeleton") { TarmoqdaListSkeleton(count = 3) }
                }
                if (!state.loading && state.error == null && state.items.isEmpty()) {
                    item(key = "empty") {
                        TarmoqdaEmptyState(
                            icon = TarmoqdaIcons.Calendar,
                            title = stringResource(Res.string.interviews_empty_title),
                            description = stringResource(Res.string.interviews_empty),
                        )
                    }
                }
                listOf(InterviewBucket.UPCOMING, InterviewBucket.PAST, InterviewBucket.CANCELLED).forEach { bucket -> 
                    grouped[bucket]?.takeIf(List<Interview>::isNotEmpty)?.let { entries -> 
                        item(key = "header-$bucket") { 
                            SectionHeader(title = bucket.label(), modifier = Modifier.padding(top = TarmoqdaSpacing.sm))
                        }
                        items(entries, key = Interview::id) { interview ->
                            InterviewRow(
                                interview = interview,
                                muted = bucket != InterviewBucket.UPCOMING,
                                onOpen = { onOpen(interview.id) },
                            )
                        }
                    } 
                } 
            } 
        }
    } 
}

/**
 * One scheduled interview.
 *
 * A calendar block carries the date so the list scans chronologically without reading each row's
 * body, and the interview type leads with its own icon — the three types imply very different
 * preparation. Past and cancelled rows render muted so the upcoming ones dominate.
 */
@Composable
private fun InterviewRow(interview: Interview, muted: Boolean, onOpen: () -> Unit) {
    TarmoqdaCard(modifier = Modifier.fillMaxWidth(), onClick = onOpen) {
        Row(
            Modifier.padding(TarmoqdaSpacing.md),
            horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        ) {
            val (day, month) = interview.dayAndMonth()
            TarmoqdaDateBlock(day = day, month = month, muted = muted)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs + 2.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = interview.type.icon(),
                        contentDescription = null,
                        tint = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else TarmoqdaColors.Violet,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = interview.type.label(),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else TarmoqdaColors.Violet,
                    )
                }
                Text(
                    interview.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = listOfNotNull(
                        interview.company?.name?.takeIf(String::isNotBlank),
                        interview.localDateTime(),
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Splits the scheduled instant into day and month for [TarmoqdaDateBlock].
 *
 * The month is numeric rather than a short name because no localized month formatter is available
 * in common code, and a hardcoded English "MAY" would be wrong for the Uzbek and Russian locales
 * this app defaults to. Parsed from the ISO date (`YYYY-MM-DD`) so it does not depend on
 * kotlinx-datetime's evolving field names. The row's own text still carries the full date and time.
 */
private fun Interview.dayAndMonth(): Pair<String, String> {
    val isoDate = kotlin.time.Instant.fromEpochMilliseconds(scheduledAtEpochMillis)
        .toLocalDateTime(TimeZone.currentSystemDefault())
        .date
        .toString()
    val parts = isoDate.split('-')
    return if (parts.size == 3) parts[2] to parts[1] else "—" to ""
}

@Composable
private fun InterviewType.icon() = when (this) {
    InterviewType.VIDEO -> TarmoqdaIcons.Video
    InterviewType.PHONE -> TarmoqdaIcons.Phone
    else -> TarmoqdaIcons.Pin
}

@Composable
fun InterviewDetailScreen(
    interview: Interview?,
    nowEpochMillis: Long,
    onBack: () -> Unit,
    onJoin: (String) -> Boolean,
    onCall: (String) -> Boolean,
    onDirections: (String) -> Boolean,
    canAddCalendar: Boolean,
    onCalendar: (CalendarEvent) -> Boolean,
    onCompany: (String) -> Unit,
) {
    Column(Modifier.fillMaxSize().premiumBackground()) {
        ScreenHeader(title = stringResource(Res.string.interviews_title), onBack = onBack, modifier = Modifier.padding(horizontal = TarmoqdaSpacing.sm))
        if (interview == null) {
            Box(Modifier.weight(1f).padding(TarmoqdaSpacing.lg), contentAlignment = androidx.compose.ui.Alignment.Center) {
                StatePanel { Text(stringResource(Res.string.interview_unavailable), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleMedium) }
            }
        } else {
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
            ) {
            item {
            TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                    Text(interview.title, style = MaterialTheme.typography.headlineMedium)
                    interview.company?.let { company ->
                        val companyId = company.id
                        if (companyId != null) {
                            TextButton(
                                onClick = { onCompany(companyId) },
                                modifier = Modifier.padding(start = 0.dp)
                            ) { 
                                Text(company.name, style = MaterialTheme.typography.titleMedium) 
                            } 
                        } else {
                            Text(company.name, style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
            }
            item {
            TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
                    Text(interview.localDateTime(), style = MaterialTheme.typography.titleLarge)
                    Text(
                        stringResource(Res.string.interview_timezone, TimeZone.currentSystemDefault().id),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    HorizontalDivider()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(Res.string.interview_phone), style = MaterialTheme.typography.bodyMedium)
                        Text(interview.type.label(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(stringResource(Res.string.interview_scheduled), style = MaterialTheme.typography.bodyMedium)
                        Text(interview.status.label(), style = MaterialTheme.typography.bodyMedium)
                    }
                    interview.durationMinutes?.let {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(Res.string.interview_duration_label), style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(Res.string.interview_duration, it), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    interview.interviewer?.takeIf(String::isNotBlank)?.let {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(stringResource(Res.string.interview_interviewer_label), style = MaterialTheme.typography.bodyMedium)
                            Text(stringResource(Res.string.interview_with, it), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
            }
            interview.location?.takeIf(String::isNotBlank)?.let { location ->
                item {
                TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                        Text(stringResource(Res.string.interview_location_label), style = MaterialTheme.typography.titleMedium)
                        Text(location, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                }
            }
            if (interview.type == InterviewType.VIDEO && interview.safeWebLink == null && interview.status == InterviewStatus.SCHEDULED) {
                item { StatePanel { Text(stringResource(Res.string.interview_missing_link), color = MaterialTheme.colorScheme.error) } }
            }
            }
            if (interview.status != InterviewStatus.CANCELLED && interview.bucket(nowEpochMillis) != InterviewBucket.PAST) Surface(color = MaterialTheme.colorScheme.background) {
                Column(Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                interview.safeWebLink?.let {
                    TarmoqdaButton(text = stringResource(Res.string.interview_join), onClick = { onJoin(it) }, modifier = Modifier.fillMaxWidth())
                }
                interview.safePhone?.let {
                    TarmoqdaButton(text = stringResource(Res.string.interview_call), onClick = { onCall(it) }, secondary = true, modifier = Modifier.fillMaxWidth())
                }
                interview.safeAddress?.let {
                    TarmoqdaButton(text = stringResource(Res.string.interview_directions), onClick = { onDirections(it) }, secondary = true, modifier = Modifier.fillMaxWidth())
                }
                if (canAddCalendar) {
                    TarmoqdaButton(
                        text = stringResource(Res.string.interview_calendar),
                        onClick = {
                            onCalendar(
                                CalendarEvent(
                                    interview.title,
                                    interview.scheduledAtEpochMillis,
                                    interview.scheduledAtEpochMillis + (interview.durationMinutes ?: 60) * 60_000L,
                                    interview.location,
                                ),
                            )
                        },
                        secondary = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            }
        }
    }
}

@Composable private fun InterviewBucket.label() = stringResource(when (this) { InterviewBucket.UPCOMING -> Res.string.interviews_upcoming; InterviewBucket.PAST -> Res.string.interviews_past; InterviewBucket.CANCELLED -> Res.string.interviews_cancelled })
@Composable private fun InterviewType.label() = stringResource(when (this) { InterviewType.PHONE -> Res.string.interview_phone; InterviewType.VIDEO -> Res.string.interview_video; InterviewType.IN_PERSON -> Res.string.interview_in_person; InterviewType.UNKNOWN -> Res.string.interview_type_unknown })
@Composable private fun InterviewStatus.label() = stringResource(when (this) { InterviewStatus.SCHEDULED -> Res.string.interview_scheduled; InterviewStatus.COMPLETED -> Res.string.interview_completed; InterviewStatus.CANCELLED -> Res.string.interview_cancelled; InterviewStatus.NO_SHOW -> Res.string.interview_no_show; InterviewStatus.UNKNOWN -> Res.string.interview_status_unknown })
private fun Interview.localDateTime(): String { val value = kotlin.time.Instant.fromEpochMilliseconds(scheduledAtEpochMillis).toLocalDateTime(TimeZone.currentSystemDefault()); return "${value.date} ${value.hour.toString().padStart(2, '0')}:${value.minute.toString().padStart(2, '0')}" }
