@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package uz.tarmoqda.feature.profile.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import uz.tarmoqda.core.designsystem.TarmoqdaBackHandler
import uz.tarmoqda.core.designsystem.GroupDivider
import uz.tarmoqda.core.designsystem.GroupedSurface
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.SectionHeader
import uz.tarmoqda.core.designsystem.StatePanel
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.premiumBackground
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.feature.profile.domain.ProfileField
import uz.tarmoqda.feature.profile.resources.Res
import uz.tarmoqda.feature.profile.resources.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Composable
fun BasicsEditorScreen(state: BasicsEditorState, onAction: (BasicsEditorAction) -> Unit) {
    TarmoqdaBackHandler { onAction(BasicsEditorAction.Back) }
    EditorLayout(Res.string.profile_edit_basics, state.isLoading, state.isSaving, state.error, state.showDiscardDialog, { onAction(BasicsEditorAction.Back) }, { onAction(BasicsEditorAction.Save) }, { onAction(BasicsEditorAction.DiscardChanges) }, { onAction(BasicsEditorAction.KeepEditing) }) {
        EditorField(state.firstName, { onAction(BasicsEditorAction.FirstNameChanged(it)) }, Res.string.profile_first_name, state.invalidFields.contains(ProfileField.FIRST_NAME), Res.string.profile_required)
        EditorField(state.lastName, { onAction(BasicsEditorAction.LastNameChanged(it)) }, Res.string.profile_last_name)
        EditorField(state.headline, { onAction(BasicsEditorAction.HeadlineChanged(it)) }, Res.string.profile_headline, state.invalidFields.contains(ProfileField.HEADLINE), Res.string.profile_required)
        EditorField(state.summary, { onAction(BasicsEditorAction.SummaryChanged(it)) }, Res.string.profile_about, minLines = 3)
        EditorField(state.address, { onAction(BasicsEditorAction.AddressChanged(it)) }, Res.string.profile_address)
    }
}

@Composable
fun ContactEditorScreen(state: ContactEditorState, onAction: (ContactEditorAction) -> Unit) {
    TarmoqdaBackHandler { onAction(ContactEditorAction.Back) }
    EditorLayout(Res.string.profile_edit_contact, state.isLoading, state.isSaving, state.error, state.showDiscardDialog, { onAction(ContactEditorAction.Back) }, { onAction(ContactEditorAction.Save) }, { onAction(ContactEditorAction.DiscardChanges) }, { onAction(ContactEditorAction.KeepEditing) }) {
        EditorField(state.phone, { onAction(ContactEditorAction.PhoneChanged(it)) }, Res.string.profile_phone, keyboardType = KeyboardType.Phone)
        EditorField(state.website, { onAction(ContactEditorAction.WebsiteChanged(it)) }, Res.string.profile_website, keyboardType = KeyboardType.Uri)
        EditorField(state.linkedin, { onAction(ContactEditorAction.LinkedinChanged(it)) }, Res.string.profile_linkedin, keyboardType = KeyboardType.Uri)
        EditorField(state.telegram, { onAction(ContactEditorAction.TelegramChanged(it)) }, Res.string.profile_telegram)
        EditorField(state.github, { onAction(ContactEditorAction.GithubChanged(it)) }, Res.string.profile_github, keyboardType = KeyboardType.Uri)
    }
}

@Composable
fun SkillsEditorScreen(state: SkillsEditorState, onAction: (SkillsEditorAction) -> Unit) {
    TarmoqdaBackHandler { onAction(SkillsEditorAction.Back) }
    EditorLayout(Res.string.profile_edit_skills, state.isLoading, state.isSaving, state.error, state.showDiscardDialog, { onAction(SkillsEditorAction.Back) }, { onAction(SkillsEditorAction.Save) }, { onAction(SkillsEditorAction.DiscardChanges) }, { onAction(SkillsEditorAction.KeepEditing) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
            SkillGroup.entries.forEach { group ->
                FilterChip(
                    selected = group == state.selectedGroup,
                    onClick = { onAction(SkillsEditorAction.SelectGroup(group)) },
                    modifier = Modifier.weight(1f),
                    label = {
                    Text(stringResource(group.label()), maxLines = 1)
                    },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
            TarmoqdaTextField(
                value = state.input,
                onValueChange = { onAction(SkillsEditorAction.InputChanged(it)) },
                label = stringResource(state.selectedGroup.label()),
                modifier = Modifier.weight(1f),
            )
            TarmoqdaButton(text = stringResource(Res.string.profile_add), onClick = { onAction(SkillsEditorAction.Add) }, enabled = state.input.isNotBlank())
        }
        val values = when (state.selectedGroup) { SkillGroup.SKILLS -> state.skills; SkillGroup.LANGUAGES -> state.languages; SkillGroup.INTERESTS -> state.interests }
        if (values.isEmpty()) StatePanel { Text(stringResource(Res.string.profile_collection_empty), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        else GroupedSurface {
            values.forEachIndexed { index, value ->
                Row(Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(value, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    OutlinedButton(onClick = { onAction(SkillsEditorAction.Remove(state.selectedGroup, value)) }) { Text(stringResource(Res.string.profile_remove)) }
                }
                if (index != values.lastIndex) GroupDivider()
            }
        }
    }
}

@Composable
fun ExperienceEditorScreen(state: ExperienceEditorState, onAction: (ExperienceEditorAction) -> Unit) {
    TarmoqdaBackHandler { onAction(ExperienceEditorAction.Back) }
    TimelineDialogs(state.pendingDeleteIndex, state.pendingDeleteIndex?.let { state.items.getOrNull(it - 1)?.title }, state.showDiscardDialog, { onAction(ExperienceEditorAction.ConfirmDelete) }, { onAction(ExperienceEditorAction.CancelDelete) }, { onAction(ExperienceEditorAction.DiscardChanges) }, { onAction(ExperienceEditorAction.KeepEditing) })
    TimelineEditorLayout(Res.string.profile_experience, state.isLoading, state.isMutating, state.error, Res.string.profile_add_experience, { onAction(ExperienceEditorAction.Back) }, { onAction(ExperienceEditorAction.Add) }) {
        state.items.forEachIndexed { index, item -> TimelineItem(item.title, item.company, state.isMutating) { onAction(ExperienceEditorAction.RequestDelete(index + 1)) } }
        SectionHeader(stringResource(Res.string.profile_add_experience))
        EditorField(state.title, { onAction(ExperienceEditorAction.TitleChanged(it)) }, Res.string.profile_role, ProfileField.EXPERIENCE_TITLE in state.invalidFields, Res.string.profile_required)
        EditorField(state.company, { onAction(ExperienceEditorAction.CompanyChanged(it)) }, Res.string.profile_company, ProfileField.COMPANY in state.invalidFields, Res.string.profile_required)
        EditorField(state.location, { onAction(ExperienceEditorAction.LocationChanged(it)) }, Res.string.profile_location)
        DateField(Res.string.profile_start_date, state.startEpochMillis) { onAction(ExperienceEditorAction.StartDateChanged(it)) }
        if (!state.current) DateField(Res.string.profile_end_date, state.endEpochMillis) { onAction(ExperienceEditorAction.EndDateChanged(it)) }
        if (state.dateRangeInvalid) Text(stringResource(Res.string.profile_date_invalid), color = MaterialTheme.colorScheme.error)
        EditorField(state.description, { onAction(ExperienceEditorAction.DescriptionChanged(it)) }, Res.string.profile_description, minLines = 3)
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(state.current, { onAction(ExperienceEditorAction.CurrentChanged(it)) }); Text(stringResource(Res.string.profile_current_role)) }
    }
}

@Composable
fun EducationEditorScreen(state: EducationEditorState, onAction: (EducationEditorAction) -> Unit) {
    TarmoqdaBackHandler { onAction(EducationEditorAction.Back) }
    TimelineDialogs(state.pendingDeleteIndex, state.pendingDeleteIndex?.let { state.items.getOrNull(it - 1)?.school }, state.showDiscardDialog, { onAction(EducationEditorAction.ConfirmDelete) }, { onAction(EducationEditorAction.CancelDelete) }, { onAction(EducationEditorAction.DiscardChanges) }, { onAction(EducationEditorAction.KeepEditing) })
    TimelineEditorLayout(Res.string.profile_education, state.isLoading, state.isMutating, state.error, Res.string.profile_add_education, { onAction(EducationEditorAction.Back) }, { onAction(EducationEditorAction.Add) }) {
        state.items.forEachIndexed { index, item -> TimelineItem(item.school, item.degree, state.isMutating) { onAction(EducationEditorAction.RequestDelete(index + 1)) } }
        SectionHeader(stringResource(Res.string.profile_add_education))
        EditorField(state.school, { onAction(EducationEditorAction.SchoolChanged(it)) }, Res.string.profile_school, ProfileField.SCHOOL in state.invalidFields, Res.string.profile_required)
        EditorField(state.degree, { onAction(EducationEditorAction.DegreeChanged(it)) }, Res.string.profile_degree, ProfileField.DEGREE in state.invalidFields, Res.string.profile_required)
        EditorField(state.fieldOfStudy, { onAction(EducationEditorAction.FieldChanged(it)) }, Res.string.profile_field_of_study)
        DateField(Res.string.profile_start_date, state.startEpochMillis) { onAction(EducationEditorAction.StartDateChanged(it)) }
        DateField(Res.string.profile_end_date, state.endEpochMillis) { onAction(EducationEditorAction.EndDateChanged(it)) }
        if (state.dateRangeInvalid) Text(stringResource(Res.string.profile_date_invalid), color = MaterialTheme.colorScheme.error)
        EditorField(state.grade, { onAction(EducationEditorAction.GradeChanged(it)) }, Res.string.profile_grade)
        EditorField(state.description, { onAction(EducationEditorAction.DescriptionChanged(it)) }, Res.string.profile_description, minLines = 3)
    }
}

@Composable
fun JobPreferenceEditorScreen(state: JobPreferenceEditorState, onAction: (JobPreferenceEditorAction) -> Unit) {
    TarmoqdaBackHandler { onAction(JobPreferenceEditorAction.Back) }
    EditorLayout(Res.string.profile_preferences, state.isLoading, state.isSaving, state.error, state.showDiscardDialog, { onAction(JobPreferenceEditorAction.Back) }, { onAction(JobPreferenceEditorAction.Save) }, { onAction(JobPreferenceEditorAction.DiscardChanges) }, { onAction(JobPreferenceEditorAction.KeepEditing) }) {
        SectionHeader(stringResource(Res.string.profile_job_type))
        // Backend jobtype codes: 1 full-time, 2 part-time, 3 internship, 4 contract (see
        // ProfileModels.kt's JobPreference doc comment) — note 3/4 do not match this row's
        // left-to-right label order.
        listOf(1 to Res.string.profile_full_time, 2 to Res.string.profile_part_time, 4 to Res.string.profile_contract, 3 to Res.string.profile_internship).chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                row.forEach { (value, label) ->
                    FilterChip(
                        selected = state.jobType == value,
                        onClick = { onAction(JobPreferenceEditorAction.JobTypeChanged(if (state.jobType == value) null else value)) },
                        modifier = Modifier.weight(1f),
                        enabled = !state.isSaving,
                        label = { Text(stringResource(label)) },
                    )
                }
            }
        }
        Text(stringResource(Res.string.profile_salary_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        EditorField(state.minimumSalary, { onAction(JobPreferenceEditorAction.MinimumSalaryChanged(it)) }, Res.string.profile_salary_min, state.salaryRangeInvalid, Res.string.profile_salary_invalid, keyboardType = KeyboardType.Number)
        EditorField(state.maximumSalary, { onAction(JobPreferenceEditorAction.MaximumSalaryChanged(it)) }, Res.string.profile_salary_max, state.salaryRangeInvalid, Res.string.profile_salary_invalid, keyboardType = KeyboardType.Number)
        TarmoqdaCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.sm, vertical = TarmoqdaSpacing.xs), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(state.remote, { onAction(JobPreferenceEditorAction.RemoteChanged(it)) })
                Text(stringResource(Res.string.profile_remote), style = MaterialTheme.typography.bodyLarge)
            }
        }
        Text(stringResource(Res.string.profile_preserved_filters), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun TimelineItem(primary: String, secondary: String, pending: Boolean, onDelete: () -> Unit) {
    TarmoqdaCard(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md), horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(primary, style = MaterialTheme.typography.titleMedium); Text(secondary, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            OutlinedButton(onClick = onDelete, enabled = !pending) { Text(stringResource(Res.string.profile_remove)) }
        }
    }
}

@Composable private fun TimelineDialogs(index: Int?, label: String?, discard: Boolean, onDelete: () -> Unit, onCancelDelete: () -> Unit, onDiscard: () -> Unit, onKeep: () -> Unit) {
    if (index != null) AlertDialog(onDismissRequest = onCancelDelete, title = { Text(stringResource(Res.string.profile_delete_title)) }, text = { Text(stringResource(Res.string.profile_delete_message, label.orEmpty())) }, confirmButton = { Button(onClick = onDelete) { Text(stringResource(Res.string.profile_remove)) } }, dismissButton = { OutlinedButton(onClick = onCancelDelete) { Text(stringResource(Res.string.profile_keep_editing)) } })
    if (discard) AlertDialog(onDismissRequest = onKeep, title = { Text(stringResource(Res.string.profile_unsaved_title)) }, text = { Text(stringResource(Res.string.profile_unsaved_message)) }, confirmButton = { Button(onClick = onDiscard) { Text(stringResource(Res.string.profile_discard)) } }, dismissButton = { OutlinedButton(onClick = onKeep) { Text(stringResource(Res.string.profile_keep_editing)) } })
}

@Composable private fun DateField(label: StringResource, value: Long?, onChange: (Long?) -> Unit) {
    var open by remember { mutableStateOf(false) }
    OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) {
        Text("${stringResource(label)}: ${value?.asIsoDate() ?: stringResource(Res.string.profile_date_not_set)}")
    }
    if (open) {
        val pickerState = androidx.compose.material3.rememberDatePickerState(initialSelectedDateMillis = value)
        DatePickerDialog(onDismissRequest = { open = false }, confirmButton = { Button(onClick = { onChange(pickerState.selectedDateMillis); open = false }) { Text(stringResource(Res.string.profile_date_select)) } }, dismissButton = { OutlinedButton(onClick = { onChange(null); open = false }) { Text(stringResource(Res.string.profile_date_clear)) } }) { DatePicker(state = pickerState) }
    }
}

private fun Long.asIsoDate(): String = Instant.fromEpochMilliseconds(this).toLocalDateTime(TimeZone.UTC).date.toString()

@Composable
private fun TimelineEditorLayout(
    title: StringResource,
    isLoading: Boolean,
    isMutating: Boolean,
    error: ProfileEditorError?,
    actionLabel: StringResource,
    onBack: () -> Unit,
    onAdd: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxSize().premiumBackground().imePadding()) {
        ScreenHeader(
            title = stringResource(title),
            onBack = onBack,
            modifier = Modifier.padding(horizontal = TarmoqdaSpacing.sm),
            backContentDescription = stringResource(Res.string.profile_back),
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
        ) {
            if (isLoading) StatePanel { CircularProgressIndicator() } else content()
            error?.let { StatePanel { Text(stringResource(it.resource()), color = MaterialTheme.colorScheme.error) } }
        }
        Surface(color = MaterialTheme.colorScheme.background) {
            TarmoqdaButton(
                text = stringResource(actionLabel),
                onClick = onAdd,
                modifier = Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
                enabled = !isLoading && !isMutating,
                loading = isMutating,
            )
        }
    }
}

@Composable
private fun EditorLayout(
    title: StringResource, isLoading: Boolean, isSaving: Boolean, error: ProfileEditorError?, showDiscardDialog: Boolean,
    onBack: () -> Unit, onSave: () -> Unit, onDiscard: () -> Unit, onKeepEditing: () -> Unit,
    content: @Composable () -> Unit,
) {
    if (showDiscardDialog) AlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text(stringResource(Res.string.profile_unsaved_title)) },
        text = { Text(stringResource(Res.string.profile_unsaved_message)) },
        confirmButton = { Button(onClick = onDiscard) { Text(stringResource(Res.string.profile_discard)) } },
        dismissButton = { OutlinedButton(onClick = onKeepEditing) { Text(stringResource(Res.string.profile_keep_editing)) } },
    )
    Column(Modifier.fillMaxSize().premiumBackground().imePadding()) {
        ScreenHeader(
            title = stringResource(title),
            onBack = onBack,
            modifier = Modifier.padding(horizontal = TarmoqdaSpacing.sm),
            backContentDescription = stringResource(Res.string.profile_back),
        )
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
        ) {
            Text(stringResource(Res.string.profile_editor_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (isLoading) StatePanel { CircularProgressIndicator() } else content()
            error?.let { StatePanel { Text(stringResource(it.resource()), color = MaterialTheme.colorScheme.error) } }
        }
        Surface(color = MaterialTheme.colorScheme.background) {
            TarmoqdaButton(
                text = stringResource(Res.string.profile_save),
                onClick = onSave,
                enabled = !isLoading && !isSaving,
                loading = isSaving,
                modifier = Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
            )
        }
    }
}

private fun SkillGroup.label(): StringResource = when (this) {
    SkillGroup.SKILLS -> Res.string.profile_skills
    SkillGroup.LANGUAGES -> Res.string.profile_languages
    SkillGroup.INTERESTS -> Res.string.profile_interests
}

@Composable
private fun EditorField(
    value: String, onValueChange: (String) -> Unit, label: StringResource,
    isError: Boolean = false, errorText: StringResource? = null, minLines: Int = 1,
    keyboardType: KeyboardType = KeyboardType.Text,
) {
    TarmoqdaTextField(
        value = value,
        onValueChange = onValueChange,
        label = stringResource(label),
        isError = isError,
        supportingText = errorText?.takeIf { isError }?.let { stringResource(it) },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        singleLine = minLines == 1,
        minLines = minLines,
    )
}

internal fun ProfileEditorError.resource(): StringResource = when (this) {
    ProfileEditorError.OFFLINE -> Res.string.profile_error_offline
    ProfileEditorError.UNAUTHORIZED -> Res.string.profile_error_session
    ProfileEditorError.RATE_LIMITED -> Res.string.profile_error_rate_limit
    ProfileEditorError.SERVER -> Res.string.profile_error_server
    ProfileEditorError.FILE_TOO_LARGE -> Res.string.profile_error_file_too_large
    ProfileEditorError.UNKNOWN -> Res.string.profile_error_unknown
}
