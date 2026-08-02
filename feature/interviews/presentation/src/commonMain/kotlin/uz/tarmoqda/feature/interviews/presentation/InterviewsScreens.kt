package uz.tarmoqda.feature.interviews.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
        
        ListStatus(
            loading = state.loading, 
            errorMessage = state.error?.let { stringResource(Res.string.interviews_error) }, 
            retryLabel = stringResource(Res.string.interviews_retry), 
            onRetry = onRetry, 
            emptyMessage = if (state.items.isEmpty()) stringResource(Res.string.interviews_empty) else null
        )
        
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(bottom = TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
            listOf(InterviewBucket.UPCOMING, InterviewBucket.PAST, InterviewBucket.CANCELLED).forEach { bucket -> 
                grouped[bucket]?.takeIf(List<Interview>::isNotEmpty)?.let { entries -> 
                    item(key = "header-$bucket") { 
                        SectionHeader(title = bucket.label(), modifier = Modifier.padding(top = TarmoqdaSpacing.sm))
                    }
                    items(entries, key = Interview::id) { interview -> 
                        TarmoqdaCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpen(interview.id) }) { 
                            Column(Modifier.padding(TarmoqdaSpacing.md), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                                Text(interview.title, style = MaterialTheme.typography.titleMedium)
                                Text(interview.company?.name.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(interview.localDateTime(), style = MaterialTheme.typography.bodySmall)
                                Spacer(Modifier.height(4.dp))
                                uz.tarmoqda.core.designsystem.TarmoqdaStatusBadge(
                                    label = interview.type.label()
                                )
                            } 
                        } 
                    } 
                } 
            } 
        } 
    } 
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
