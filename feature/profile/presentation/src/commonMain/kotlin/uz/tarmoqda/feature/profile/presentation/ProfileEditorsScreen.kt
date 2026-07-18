@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class, androidx.compose.material3.ExperimentalMaterial3Api::class)
@file:Suppress("DEPRECATION")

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.backhandler.BackHandler
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.feature.profile.domain.ProfileField
import uz.tarmoqda.feature.profile.resources.Res
import uz.tarmoqda.feature.profile.resources.*
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Instant

@Composable
fun BasicsEditorScreen(state: BasicsEditorState, onAction: (BasicsEditorAction) -> Unit) {
    BackHandler { onAction(BasicsEditorAction.Back) }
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
    BackHandler { onAction(ContactEditorAction.Back) }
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
    BackHandler { onAction(SkillsEditorAction.Back) }
    EditorLayout(Res.string.profile_edit_skills, state.isLoading, state.isSaving, state.error, state.showDiscardDialog, { onAction(SkillsEditorAction.Back) }, { onAction(SkillsEditorAction.Save) }, { onAction(SkillsEditorAction.DiscardChanges) }, { onAction(SkillsEditorAction.KeepEditing) }) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SkillGroup.entries.forEach { group ->
                OutlinedButton(onClick = { onAction(SkillsEditorAction.SelectGroup(group)) }, enabled = group != state.selectedGroup, modifier = Modifier.weight(1f)) {
                    Text(stringResource(group.label()), maxLines = 1)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(state.input, { onAction(SkillsEditorAction.InputChanged(it)) }, Modifier.weight(1f), label = { Text(stringResource(state.selectedGroup.label())) }, singleLine = true)
            Button(onClick = { onAction(SkillsEditorAction.Add) }, enabled = state.input.isNotBlank()) { Text(stringResource(Res.string.profile_add)) }
        }
        val values = when (state.selectedGroup) { SkillGroup.SKILLS -> state.skills; SkillGroup.LANGUAGES -> state.languages; SkillGroup.INTERESTS -> state.interests }
        if (values.isEmpty()) Text(stringResource(Res.string.profile_collection_empty), color = MaterialTheme.colorScheme.onSurfaceVariant)
        values.forEach { value ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(value, modifier = Modifier.weight(1f))
                OutlinedButton(onClick = { onAction(SkillsEditorAction.Remove(state.selectedGroup, value)) }) { Text(stringResource(Res.string.profile_remove)) }
            }
        }
    }
}

@Composable
fun ExperienceEditorScreen(state: ExperienceEditorState, onAction: (ExperienceEditorAction) -> Unit) {
    BackHandler { onAction(ExperienceEditorAction.Back) }
    TimelineDialogs(state.pendingDeleteIndex, state.pendingDeleteIndex?.let { state.items.getOrNull(it - 1)?.title }, state.showDiscardDialog, { onAction(ExperienceEditorAction.ConfirmDelete) }, { onAction(ExperienceEditorAction.CancelDelete) }, { onAction(ExperienceEditorAction.DiscardChanges) }, { onAction(ExperienceEditorAction.KeepEditing) })
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EditorHeader(Res.string.profile_experience, state.isMutating) { onAction(ExperienceEditorAction.Back) }
        state.items.forEachIndexed { index, item -> TimelineItem(item.title, item.company, state.isMutating) { onAction(ExperienceEditorAction.RequestDelete(index + 1)) } }
        Text(stringResource(Res.string.profile_add_experience), style = MaterialTheme.typography.titleMedium)
        EditorField(state.title, { onAction(ExperienceEditorAction.TitleChanged(it)) }, Res.string.profile_role, ProfileField.EXPERIENCE_TITLE in state.invalidFields, Res.string.profile_required)
        EditorField(state.company, { onAction(ExperienceEditorAction.CompanyChanged(it)) }, Res.string.profile_company, ProfileField.COMPANY in state.invalidFields, Res.string.profile_required)
        EditorField(state.location, { onAction(ExperienceEditorAction.LocationChanged(it)) }, Res.string.profile_location)
        DateField(Res.string.profile_start_date, state.startEpochMillis) { onAction(ExperienceEditorAction.StartDateChanged(it)) }
        if (!state.current) DateField(Res.string.profile_end_date, state.endEpochMillis) { onAction(ExperienceEditorAction.EndDateChanged(it)) }
        if (state.dateRangeInvalid) Text(stringResource(Res.string.profile_date_invalid), color = MaterialTheme.colorScheme.error)
        EditorField(state.description, { onAction(ExperienceEditorAction.DescriptionChanged(it)) }, Res.string.profile_description, minLines = 3)
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(state.current, { onAction(ExperienceEditorAction.CurrentChanged(it)) }); Text(stringResource(Res.string.profile_current_role)) }
        state.error?.let { Text(stringResource(it.resource()), color = MaterialTheme.colorScheme.error) }
        Button({ onAction(ExperienceEditorAction.Add) }, enabled = !state.isLoading && !state.isMutating, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.profile_add_experience)) }
    }
}

@Composable
fun EducationEditorScreen(state: EducationEditorState, onAction: (EducationEditorAction) -> Unit) {
    BackHandler { onAction(EducationEditorAction.Back) }
    TimelineDialogs(state.pendingDeleteIndex, state.pendingDeleteIndex?.let { state.items.getOrNull(it - 1)?.school }, state.showDiscardDialog, { onAction(EducationEditorAction.ConfirmDelete) }, { onAction(EducationEditorAction.CancelDelete) }, { onAction(EducationEditorAction.DiscardChanges) }, { onAction(EducationEditorAction.KeepEditing) })
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EditorHeader(Res.string.profile_education, state.isMutating) { onAction(EducationEditorAction.Back) }
        state.items.forEachIndexed { index, item -> TimelineItem(item.school, item.degree, state.isMutating) { onAction(EducationEditorAction.RequestDelete(index + 1)) } }
        Text(stringResource(Res.string.profile_add_education), style = MaterialTheme.typography.titleMedium)
        EditorField(state.school, { onAction(EducationEditorAction.SchoolChanged(it)) }, Res.string.profile_school, ProfileField.SCHOOL in state.invalidFields, Res.string.profile_required)
        EditorField(state.degree, { onAction(EducationEditorAction.DegreeChanged(it)) }, Res.string.profile_degree, ProfileField.DEGREE in state.invalidFields, Res.string.profile_required)
        EditorField(state.fieldOfStudy, { onAction(EducationEditorAction.FieldChanged(it)) }, Res.string.profile_field_of_study)
        DateField(Res.string.profile_start_date, state.startEpochMillis) { onAction(EducationEditorAction.StartDateChanged(it)) }
        DateField(Res.string.profile_end_date, state.endEpochMillis) { onAction(EducationEditorAction.EndDateChanged(it)) }
        if (state.dateRangeInvalid) Text(stringResource(Res.string.profile_date_invalid), color = MaterialTheme.colorScheme.error)
        EditorField(state.grade, { onAction(EducationEditorAction.GradeChanged(it)) }, Res.string.profile_grade)
        EditorField(state.description, { onAction(EducationEditorAction.DescriptionChanged(it)) }, Res.string.profile_description, minLines = 3)
        state.error?.let { Text(stringResource(it.resource()), color = MaterialTheme.colorScheme.error) }
        Button({ onAction(EducationEditorAction.Add) }, enabled = !state.isLoading && !state.isMutating, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.profile_add_education)) }
    }
}

@Composable
fun JobPreferenceEditorScreen(state: JobPreferenceEditorState, onAction: (JobPreferenceEditorAction) -> Unit) {
    BackHandler { onAction(JobPreferenceEditorAction.Back) }
    if (state.showDiscardDialog) AlertDialog(onDismissRequest = { onAction(JobPreferenceEditorAction.KeepEditing) }, title = { Text(stringResource(Res.string.profile_unsaved_title)) }, text = { Text(stringResource(Res.string.profile_unsaved_message)) }, confirmButton = { Button({ onAction(JobPreferenceEditorAction.DiscardChanges) }) { Text(stringResource(Res.string.profile_discard)) } }, dismissButton = { OutlinedButton({ onAction(JobPreferenceEditorAction.KeepEditing) }) { Text(stringResource(Res.string.profile_keep_editing)) } })
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        EditorHeader(Res.string.profile_preferences, state.isSaving) { onAction(JobPreferenceEditorAction.Back) }
        Text(stringResource(Res.string.profile_job_type), style = MaterialTheme.typography.titleMedium)
        listOf(1 to Res.string.profile_full_time, 2 to Res.string.profile_part_time, 3 to Res.string.profile_contract, 4 to Res.string.profile_internship).chunked(2).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) { row.forEach { (value, label) -> OutlinedButton({ onAction(JobPreferenceEditorAction.JobTypeChanged(if (state.jobType == value) null else value)) }, modifier = Modifier.weight(1f), enabled = !state.isSaving) { Text(stringResource(label)) } } }
        }
        Text(stringResource(Res.string.profile_salary_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        EditorField(state.minimumSalary, { onAction(JobPreferenceEditorAction.MinimumSalaryChanged(it)) }, Res.string.profile_salary_min, state.salaryRangeInvalid, Res.string.profile_salary_invalid, keyboardType = KeyboardType.Number)
        EditorField(state.maximumSalary, { onAction(JobPreferenceEditorAction.MaximumSalaryChanged(it)) }, Res.string.profile_salary_max, state.salaryRangeInvalid, Res.string.profile_salary_invalid, keyboardType = KeyboardType.Number)
        Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(state.remote, { onAction(JobPreferenceEditorAction.RemoteChanged(it)) }); Text(stringResource(Res.string.profile_remote)) }
        Text(stringResource(Res.string.profile_preserved_filters), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        state.error?.let { Text(stringResource(it.resource()), color = MaterialTheme.colorScheme.error) }
        Button({ onAction(JobPreferenceEditorAction.Save) }, enabled = !state.isLoading && !state.isSaving, modifier = Modifier.fillMaxWidth()) { Text(stringResource(Res.string.profile_save)) }
    }
}

@Composable private fun EditorHeader(title: StringResource, pending: Boolean, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(onClick = onBack, enabled = !pending) { Text(stringResource(Res.string.profile_back)) }
        Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
    }
}

@Composable private fun TimelineItem(primary: String, secondary: String, pending: Boolean, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(primary, style = MaterialTheme.typography.titleSmall); Text(secondary, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        OutlinedButton(onClick = onDelete, enabled = !pending) { Text(stringResource(Res.string.profile_remove)) }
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
    Column(Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack, enabled = !isSaving) { Text(stringResource(Res.string.profile_back)) }
            Text(stringResource(title), style = MaterialTheme.typography.titleLarge)
        }
        Text(stringResource(Res.string.profile_editor_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (isLoading) CircularProgressIndicator(Modifier.align(Alignment.CenterHorizontally)) else content()
        error?.let { Text(stringResource(it.resource()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }
        Button(onClick = onSave, enabled = !isLoading && !isSaving, modifier = Modifier.fillMaxWidth()) {
            if (isSaving) CircularProgressIndicator() else Text(stringResource(Res.string.profile_save))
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
    OutlinedTextField(
        value = value, onValueChange = onValueChange, modifier = Modifier.fillMaxWidth(),
        label = { Text(stringResource(label)) }, singleLine = minLines == 1, minLines = minLines,
        isError = isError, supportingText = errorText?.takeIf { isError }?.let { { Text(stringResource(it)) } },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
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
