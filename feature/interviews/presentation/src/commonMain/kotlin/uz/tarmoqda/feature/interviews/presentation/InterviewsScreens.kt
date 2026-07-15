package uz.tarmoqda.feature.interviews.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.datetime.*
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.ListStatus
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.platform.CalendarEvent
import uz.tarmoqda.feature.interviews.domain.*
import uz.tarmoqda.feature.interviews.resources.Res
import uz.tarmoqda.feature.interviews.resources.*

@Composable fun InterviewsScreen(state: InterviewsState, nowEpochMillis: Long, onBack: () -> Unit, onRetry: () -> Unit, onOpen: (String) -> Unit) { val grouped = state.items.groupBy { it.bucket(nowEpochMillis) }; Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { ScreenHeader(stringResource(Res.string.interviews_title), onBack); CachedStatusChip(state.offline, stringResource(if (state.stale) Res.string.interviews_cached_stale else Res.string.interviews_cached)); ListStatus(loading = state.loading, errorMessage = state.error?.let { stringResource(Res.string.interviews_error) }, retryLabel = stringResource(Res.string.interviews_retry), onRetry = onRetry, emptyMessage = if (state.items.isEmpty()) stringResource(Res.string.interviews_empty) else null); LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) { listOf(InterviewBucket.UPCOMING, InterviewBucket.PAST, InterviewBucket.CANCELLED).forEach { bucket -> grouped[bucket]?.takeIf(List<Interview>::isNotEmpty)?.let { entries -> item(key = "header-$bucket") { Text(bucket.label(), style = MaterialTheme.typography.titleLarge) }; items(entries, key = Interview::id) { interview -> TarmoqdaCard(modifier = Modifier.fillMaxWidth(), onClick = { onOpen(interview.id) }) { Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) { Text(interview.title, style = MaterialTheme.typography.titleMedium); Text(interview.company?.name.orEmpty()); Text(interview.localDateTime()); Text(interview.type.label(), color = MaterialTheme.colorScheme.primary) } } } } } } } }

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
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onBack) { Text("←") }
        if (interview == null) {
            Text(stringResource(Res.string.interview_unavailable), color = MaterialTheme.colorScheme.error)
            return@Column
        }
        Text(interview.title, style = MaterialTheme.typography.headlineMedium)
        interview.company?.let { company ->
            val companyId = company.id
            if (companyId != null) TextButton({ onCompany(companyId) }) { Text(company.name) } else Text(company.name)
        }
        Text(interview.localDateTime(), style = MaterialTheme.typography.titleLarge)
        Text(
            stringResource(Res.string.interview_timezone, TimeZone.currentSystemDefault().id),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(interview.type.label())
        Text(interview.status.label())
        interview.durationMinutes?.let { Text(stringResource(Res.string.interview_duration, it)) }
        interview.interviewer?.takeIf(String::isNotBlank)?.let {
            Text(stringResource(Res.string.interview_with, it))
        }
        interview.location?.takeIf(String::isNotBlank)?.let { Text(it) }
        if (interview.status != InterviewStatus.CANCELLED && interview.bucket(nowEpochMillis) != InterviewBucket.PAST) {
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
        if (
            interview.type == InterviewType.VIDEO &&
            interview.safeWebLink == null &&
            interview.status == InterviewStatus.SCHEDULED
        ) {
            Text(stringResource(Res.string.interview_missing_link), color = MaterialTheme.colorScheme.error)
        }
    }
}


@Composable private fun InterviewBucket.label() = stringResource(when (this) { InterviewBucket.UPCOMING -> Res.string.interviews_upcoming; InterviewBucket.PAST -> Res.string.interviews_past; InterviewBucket.CANCELLED -> Res.string.interviews_cancelled })
@Composable private fun InterviewType.label() = stringResource(when (this) { InterviewType.PHONE -> Res.string.interview_phone; InterviewType.VIDEO -> Res.string.interview_video; InterviewType.IN_PERSON -> Res.string.interview_in_person; InterviewType.UNKNOWN -> Res.string.interview_type_unknown })
@Composable private fun InterviewStatus.label() = stringResource(when (this) { InterviewStatus.SCHEDULED -> Res.string.interview_scheduled; InterviewStatus.COMPLETED -> Res.string.interview_completed; InterviewStatus.CANCELLED -> Res.string.interview_cancelled; InterviewStatus.NO_SHOW -> Res.string.interview_no_show; InterviewStatus.UNKNOWN -> Res.string.interview_status_unknown })
private fun Interview.localDateTime(): String { val value = kotlin.time.Instant.fromEpochMilliseconds(scheduledAtEpochMillis).toLocalDateTime(TimeZone.currentSystemDefault()); return "${value.date} ${value.hour.toString().padStart(2, '0')}:${value.minute.toString().padStart(2, '0')}" }
