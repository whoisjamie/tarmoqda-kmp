package uz.tarmoqda.feature.settings.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.common.DataError
import uz.tarmoqda.core.preferences.ThemeMode
import uz.tarmoqda.feature.settings.domain.*
import uz.tarmoqda.feature.settings.resources.Res
import uz.tarmoqda.feature.settings.resources.*
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.SectionHeader
import uz.tarmoqda.core.designsystem.StatePanel
import uz.tarmoqda.core.designsystem.GroupDivider
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.TarmoqdaTextField
import uz.tarmoqda.core.designsystem.premiumBackground

@Composable
fun SettingsScreen(
    state: SettingsState,
    metadata: AppMetadata,
    capabilities: SettingsCapabilities,
    onBack: (() -> Unit)?,
    onAction: (SettingsAction) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onLogout: () -> Unit,
) {
    if (state.showLogoutConfirmation) AlertDialog(
        onDismissRequest = { onAction(SettingsAction.DismissLogout) },
        title = { Text(stringResource(Res.string.settings_logout_title)) },
        text = { Text(stringResource(Res.string.settings_logout_body)) },
        confirmButton = { TextButton(onLogout) { Text(stringResource(Res.string.settings_logout_confirm)) } },
        dismissButton = { TextButton({ onAction(SettingsAction.DismissLogout) }) { Text(stringResource(Res.string.settings_cancel)) } },
    )
    if (state.showLanguagePicker) AlertDialog(
        onDismissRequest = { onAction(SettingsAction.DismissLanguagePicker) },
        title = { Text(stringResource(Res.string.settings_language_picker_title)) },
        text = {
            Column {
                PickerOption(stringResource(Res.string.settings_language_device), state.languageCode == null) { onAction(SettingsAction.SelectLanguage(null)) }
                PickerOption(stringResource(Res.string.settings_language_uz), state.languageCode == "uz") { onAction(SettingsAction.SelectLanguage("uz")) }
                PickerOption(stringResource(Res.string.settings_language_ru), state.languageCode == "ru") { onAction(SettingsAction.SelectLanguage("ru")) }
                PickerOption(stringResource(Res.string.settings_language_en), state.languageCode == "en") { onAction(SettingsAction.SelectLanguage("en")) }
            }
        },
        confirmButton = { TextButton({ onAction(SettingsAction.DismissLanguagePicker) }) { Text(stringResource(Res.string.settings_close)) } },
    )
    if (state.showThemePicker) AlertDialog(
        onDismissRequest = { onAction(SettingsAction.DismissThemePicker) },
        title = { Text(stringResource(Res.string.settings_theme_picker_title)) },
        text = {
            Column {
                PickerOption(stringResource(Res.string.settings_appearance_device), state.themeMode == ThemeMode.SYSTEM) { onAction(SettingsAction.SelectThemeMode(ThemeMode.SYSTEM)) }
                PickerOption(stringResource(Res.string.settings_theme_light), state.themeMode == ThemeMode.LIGHT) { onAction(SettingsAction.SelectThemeMode(ThemeMode.LIGHT)) }
                PickerOption(stringResource(Res.string.settings_theme_dark), state.themeMode == ThemeMode.DARK) { onAction(SettingsAction.SelectThemeMode(ThemeMode.DARK)) }
            }
        },
        confirmButton = { TextButton({ onAction(SettingsAction.DismissThemePicker) }) { Text(stringResource(Res.string.settings_close)) } },
    )
    if (state.showEmailEditor) AlertDialog(
        onDismissRequest = { onAction(SettingsAction.DismissEmailEditor) },
        title = { Text(stringResource(Res.string.settings_email_edit_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TarmoqdaTextField(
                    value = state.emailDraft,
                    onValueChange = { onAction(SettingsAction.EmailDraftChanged(it)) },
                    label = stringResource(Res.string.settings_email_label),
                    singleLine = true,
                    isError = state.emailInvalid,
                    enabled = !state.isSavingAccount,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    supportingText = stringResource(Res.string.settings_email_invalid).takeIf { state.emailInvalid },
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onAction(SettingsAction.SaveEmail) }, enabled = !state.isSavingAccount) {
                if (state.isSavingAccount) CircularProgressIndicator(Modifier.size(16.dp)) else Text(stringResource(Res.string.settings_save))
            }
        },
        dismissButton = { TextButton({ onAction(SettingsAction.DismissEmailEditor) }) { Text(stringResource(Res.string.settings_cancel)) } },
    )
    if (state.showSupportDialog) AlertDialog(
        onDismissRequest = { onAction(SettingsAction.DismissSupportDialog) },
        title = { Text(stringResource(Res.string.settings_support)) },
        text = {
            if (state.supportSent) {
                Text(stringResource(Res.string.settings_support_sent))
            } else {
                Column(
                    Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
                ) {
                    TarmoqdaTextField(
                        value = state.supportName,
                        onValueChange = { onAction(SettingsAction.SupportNameChanged(it)) },
                        label = stringResource(Res.string.settings_support_name),
                        singleLine = true,
                        isError = SupportField.NAME in state.supportInvalidFields,
                        enabled = !state.isSubmittingSupport,
                    )
                    TarmoqdaTextField(
                        value = state.supportEmail,
                        onValueChange = { onAction(SettingsAction.SupportEmailChanged(it)) },
                        label = stringResource(Res.string.settings_email_label),
                        singleLine = true,
                        isError = SupportField.EMAIL in state.supportInvalidFields,
                        enabled = !state.isSubmittingSupport,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        supportingText = stringResource(Res.string.settings_email_invalid).takeIf { SupportField.EMAIL in state.supportInvalidFields },
                    )
                    TarmoqdaTextField(
                        value = state.supportText,
                        onValueChange = { onAction(SettingsAction.SupportTextChanged(it)) },
                        label = stringResource(Res.string.settings_support_message),
                        singleLine = false,
                        minLines = 3,
                        isError = SupportField.TEXT in state.supportInvalidFields,
                        enabled = !state.isSubmittingSupport,
                        supportingText = "${state.supportText.length}/3000",
                    )
                    state.supportError?.let {
                        Text(stringResource(it.settingsResource()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        },
        confirmButton = {
            if (state.supportSent) {
                TextButton({ onAction(SettingsAction.DismissSupportDialog) }) { Text(stringResource(Res.string.settings_close)) }
            } else {
                TextButton(onClick = { onAction(SettingsAction.SubmitSupport) }, enabled = !state.isSubmittingSupport) {
                    if (state.isSubmittingSupport) CircularProgressIndicator(Modifier.size(16.dp)) else Text(stringResource(Res.string.settings_support_send))
                }
            }
        },
        dismissButton = {
            if (!state.supportSent) {
                TextButton({ onAction(SettingsAction.DismissSupportDialog) }) { Text(stringResource(Res.string.settings_cancel)) }
            }
        },
    )
    if (state.showDeleteAccountConfirmation) AlertDialog(
        onDismissRequest = { if (!state.isDeletingAccount) onAction(SettingsAction.DismissDeleteAccount) },
        title = { Text(stringResource(Res.string.settings_delete_account_confirm_title)) },
        text = { Text(stringResource(Res.string.settings_delete_account_confirm_body)) },
        confirmButton = {
            TextButton(onClick = { onAction(SettingsAction.ConfirmDeleteAccount) }, enabled = !state.isDeletingAccount) {
                if (state.isDeletingAccount) {
                    CircularProgressIndicator(Modifier.size(16.dp))
                } else {
                    Text(stringResource(Res.string.settings_delete_account_confirm), color = MaterialTheme.colorScheme.error)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { onAction(SettingsAction.DismissDeleteAccount) }, enabled = !state.isDeletingAccount) {
                Text(stringResource(Res.string.settings_cancel))
            }
        },
    )
    if (state.showDiagnostics) AlertDialog(
        onDismissRequest = { onAction(SettingsAction.DismissDiagnostics) },
        title = { Text(stringResource(Res.string.settings_diagnostics)) },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
                Text(stringResource(Res.string.settings_diagnostics_safety), style = MaterialTheme.typography.bodySmall)
                Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
                    Text(DiagnosticSnapshot(metadata, true).safeText(), Modifier.padding(12.dp), fontFamily = FontFamily.Monospace)
                }
            }
        },
        confirmButton = { TextButton({ onAction(SettingsAction.DismissDiagnostics) }) { Text(stringResource(Res.string.settings_close)) } },
    )

    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = TarmoqdaSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.lg)
    ) {
        ScreenHeader(
            title = stringResource(Res.string.settings_title),
            onBack = onBack,
            titleModifier = Modifier.semantics { heading() }
        )
        SettingsSection(Res.string.settings_preferences) {
            SettingsRow(Res.string.settings_language, languageLabelResource(state.languageCode), onClick = { onAction(SettingsAction.ShowLanguagePicker) })
            GroupDivider()
            SettingsRow(Res.string.settings_appearance, themeLabelResource(state.themeMode), onClick = { onAction(SettingsAction.ShowThemePicker) })
        }
        SettingsSection(Res.string.settings_notification_preferences) {
            val prefs = state.account?.notificationPreferences
            val enabled = prefs != null && !state.isAccountLoading
            NotificationSwitchRow(Res.string.settings_notification_push, prefs?.push == true, enabled) { onAction(SettingsAction.ToggleNotification(NotificationChannel.PUSH, it)) }
            GroupDivider()
            NotificationSwitchRow(Res.string.settings_notification_email, prefs?.email == true, enabled) { onAction(SettingsAction.ToggleNotification(NotificationChannel.EMAIL, it)) }
            GroupDivider()
            NotificationSwitchRow(Res.string.settings_notification_sms, prefs?.sms == true, enabled) { onAction(SettingsAction.ToggleNotification(NotificationChannel.SMS, it)) }
            GroupDivider()
            NotificationSwitchRow(Res.string.settings_notification_messages, prefs?.messages == true, enabled) { onAction(SettingsAction.ToggleNotification(NotificationChannel.MESSAGES, it)) }
            GroupDivider()
            NotificationSwitchRow(Res.string.settings_notification_application_updates, prefs?.applicationUpdates == true, enabled) { onAction(SettingsAction.ToggleNotification(NotificationChannel.APPLICATION_UPDATES, it)) }
            GroupDivider()
            NotificationSwitchRow(Res.string.settings_notification_interviews, prefs?.interviews == true, enabled) { onAction(SettingsAction.ToggleNotification(NotificationChannel.INTERVIEWS, it)) }
        }
        state.accountError?.let { StatePanel { Text(stringResource(it.settingsResource()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) } }
        SettingsSection(Res.string.settings_help_legal) {
            SettingsRow(Res.string.settings_support, Res.string.settings_support_value, onClick = { onAction(SettingsAction.ShowSupportDialog) })
            GroupDivider(); SettingsRow(Res.string.settings_privacy, null, onOpenPrivacy)
            GroupDivider(); SettingsRow(Res.string.settings_terms, null, onOpenTerms)
            GroupDivider(); SettingsRow(Res.string.settings_diagnostics, Res.string.settings_diagnostics_subtitle, onClick = { onAction(SettingsAction.ShowDiagnostics) })
        }
        SettingsSection(Res.string.settings_account) {
            SettingsRow(
                Res.string.settings_email,
                null,
                onClick = { onAction(SettingsAction.ShowEmailEditor) },
                valueText = state.account?.email?.takeIf(String::isNotBlank),
                placeholderText = stringResource(Res.string.settings_email_add),
            )
            GroupDivider()
            SettingsRow(Res.string.settings_logout, Res.string.settings_logout_subtitle, onClick = { onAction(SettingsAction.RequestLogout) })
            GroupDivider()
            SettingsRow(
                Res.string.settings_delete_account,
                if (capabilities.accountDeletion) null else Res.string.settings_delete_unavailable,
                onClick = if (capabilities.accountDeletion) { { onAction(SettingsAction.RequestDeleteAccount) } } else null,
                enabled = capabilities.accountDeletion,
                destructive = true,
            )
        }
        state.deleteAccountError?.let { Text(stringResource(it.settingsResource()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        Text(stringResource(Res.string.settings_version, metadata.versionName, metadata.buildNumber), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.align(Alignment.CenterHorizontally))
    }
}

@Composable private fun SettingsSection(title: StringResource, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
        SectionHeader(stringResource(title))
        TarmoqdaCard(Modifier.fillMaxWidth()) { Column(content = content) }
    }
}

@Composable private fun SettingsRow(
    title: StringResource,
    subtitle: StringResource?,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    valueText: String? = null,
    placeholderText: String? = null,
) {
    val modifier = Modifier.fillMaxWidth().sizeIn(minHeight = 64.dp).then(if (onClick != null && enabled) Modifier.clickable(onClick = onClick) else Modifier).padding(horizontal = TarmoqdaSpacing.md, vertical = TarmoqdaSpacing.sm)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(title), color = when { !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = .48f); destructive -> MaterialTheme.colorScheme.error; else -> MaterialTheme.colorScheme.onSurface })
            subtitle?.let { Text(stringResource(it), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis) }
            (valueText ?: placeholderText)?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onClick != null && enabled) Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun languageLabelResource(languageCode: String?): StringResource = when (languageCode) {
    "uz" -> Res.string.settings_language_uz
    "ru" -> Res.string.settings_language_ru
    "en" -> Res.string.settings_language_en
    else -> Res.string.settings_language_device
}

private fun themeLabelResource(themeMode: ThemeMode): StringResource = when (themeMode) {
    ThemeMode.SYSTEM -> Res.string.settings_appearance_device
    ThemeMode.LIGHT -> Res.string.settings_theme_light
    ThemeMode.DARK -> Res.string.settings_theme_dark
}

@Composable private fun PickerOption(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick).padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, Modifier.weight(1f))
        if (selected) Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable private fun NotificationSwitchRow(title: StringResource, checked: Boolean, enabled: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .sizeIn(minHeight = 56.dp)
            // The whole row is the toggle target: a larger touch area, and TalkBack/VoiceOver
            // announce label + switch as one element instead of an unlabeled switch.
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(title),
            Modifier.weight(1f),
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(alpha = .48f),
        )
        Switch(checked = checked, onCheckedChange = null, enabled = enabled)
    }
}

private fun DataError.settingsResource(): StringResource = when (this) {
    DataError.Network.OFFLINE, DataError.Network.TIMEOUT -> Res.string.settings_account_error_offline
    DataError.Network.UNAUTHORIZED, DataError.Network.FORBIDDEN -> Res.string.settings_account_error_session
    DataError.Network.RATE_LIMITED -> Res.string.settings_account_error_rate_limit
    DataError.Network.SERVER -> Res.string.settings_account_error_server
    else -> Res.string.settings_account_error_unknown
}
