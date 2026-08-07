package uz.tarmoqda.feature.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.mohamedrejeb.calf.io.getName
import com.mohamedrejeb.calf.io.readByteArray
import com.mohamedrejeb.calf.picker.FilePickerFileType
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.mohamedrejeb.calf.picker.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.CachedStatusChip
import uz.tarmoqda.core.designsystem.GroupDivider
import uz.tarmoqda.core.designsystem.GroupedSurface
import uz.tarmoqda.core.designsystem.PillTone
import uz.tarmoqda.core.designsystem.TarmoqdaPill
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.TarmoqdaListSkeleton
import uz.tarmoqda.core.designsystem.TarmoqdaRefreshBox
import uz.tarmoqda.core.designsystem.ScreenTitle
import uz.tarmoqda.core.designsystem.StatePanel
import uz.tarmoqda.core.designsystem.TarmoqdaColors
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.feature.profile.domain.ProfileSection
import uz.tarmoqda.feature.profile.domain.completion
import uz.tarmoqda.feature.profile.resources.Res
import uz.tarmoqda.feature.profile.resources.*

@Composable
fun ProfileOverviewScreen(state: ProfileOverviewState, onAction: (ProfileOverviewAction) -> Unit, assetBaseUrl: String, onPreview: () -> Unit = {}) {
    val snapshot = state.snapshot
    if (state.isInitialLoading && snapshot == null) {
        // Keep the header — and therefore the back arrow — mounted while the first load runs, so a
        // slow or failing profile fetch never leaves the user with no way out but a system gesture.
        Column(
            Modifier.fillMaxSize().premiumBackground().padding(horizontal = TarmoqdaSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
        ) {
            ScreenHeader(
                title = stringResource(Res.string.profile_title),
                onBack = { onAction(ProfileOverviewAction.Back) },
            )
            TarmoqdaListSkeleton(count = 4)
        }
        return
    }
    val completion = snapshot?.let { it.profile.completion() }
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .padding(horizontal = TarmoqdaSpacing.lg),
    ) {
        // Profile is a pushed screen with no navigation bar, so it must carry its own back affordance.
        // NavigateBack was already handled by the host; without this nothing could fire it and the only
        // way out was the system gesture. It sits above the refresh box rather than inside the list so
        // the pull indicator cannot land on top of the title.
        ScreenHeader(
            title = stringResource(Res.string.profile_title),
            onBack = { onAction(ProfileOverviewAction.Back) },
            modifier = Modifier.padding(vertical = TarmoqdaSpacing.xs),
        )
        TarmoqdaRefreshBox(
            isRefreshing = state.isUserRefreshing,
            onRefresh = { onAction(ProfileOverviewAction.Refresh) },
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = TarmoqdaSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
            ) {
                item {
                    TarmoqdaCard(Modifier.fillMaxWidth()) {
                        Row(
                            Modifier.fillMaxWidth().padding(TarmoqdaSpacing.lg),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.md),
                        ) {
                            ProfileAvatar(
                                avatarUrl = snapshot?.profile?.avatarUrl?.let { resolveAssetUrl(assetBaseUrl, it) },
                                isUploading = state.isUploadingAvatar,
                                onImagePicked = { bytes, fileName, mimeType -> onAction(ProfileOverviewAction.UploadAvatar(bytes, fileName, mimeType)) },
                                onRemove = { onAction(ProfileOverviewAction.RemoveAvatar) },
                            )
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs)) {
                                val profile = snapshot?.profile
                                Text(
                                    listOfNotNull(profile?.firstName, profile?.lastName).filter(String::isNotBlank).joinToString(" ").ifBlank { stringResource(Res.string.profile_title) },
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                profile?.headline?.takeIf(String::isNotBlank)?.let {
                                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                CachedStatusChip(
                                    visible = snapshot?.isOffline == true || snapshot?.isStale == true,
                                    label = stringResource(if (snapshot?.isOffline == true) Res.string.profile_offline else Res.string.profile_stale),
                                )
                                if (profile != null) {
                                    TarmoqdaButton(
                                        text = stringResource(Res.string.profile_preview),
                                        onClick = onPreview,
                                        secondary = true,
                                    )
                                }
                            }
                        }
                    }
                }
                state.avatarError?.let { error ->
                    item { StatePanel { Text(stringResource(error.resource()), color = MaterialTheme.colorScheme.error) } }
                }
                if (state.refreshError != null && snapshot?.profile == null) {
                    item {
                        StatePanel {
                            Text(stringResource(Res.string.profile_error), color = MaterialTheme.colorScheme.error)
                            TarmoqdaButton(text = stringResource(Res.string.profile_retry), onClick = { onAction(ProfileOverviewAction.Refresh) }, secondary = true)
                        }
                    }
                }
                if (snapshot?.profile == null && state.refreshError == null) item { StatePanel { Text(stringResource(Res.string.profile_empty)) } }
                if (completion != null) {
                    item {
                        TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
                            Text(stringResource(Res.string.profile_completion), style = MaterialTheme.typography.titleMedium)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("${completion.percent}%", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = stringResource(if (completion.missing.isEmpty()) Res.string.profile_ready else Res.string.profile_missing),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (completion.missing.isEmpty()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            val progressDescription = "${completion.percent}%"
                            LinearProgressIndicator(
                                progress = { completion.percent / 100f },
                                modifier = Modifier.fillMaxWidth().semantics { contentDescription = progressDescription },
                                color = if (completion.missing.isEmpty()) TarmoqdaColors.Success else MaterialTheme.colorScheme.secondary,
                                trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            )
                        }
                    }
                    }
                    val editableSections = setOf(ProfileSection.BASICS, ProfileSection.CONTACT, ProfileSection.SKILLS, ProfileSection.EXPERIENCE, ProfileSection.EDUCATION, ProfileSection.JOB_PREFERENCES)
                    val visibleSections = editableSections.toList() + completion.missing.filterNot(editableSections::contains)
                    item {
                        GroupedSurface {
                            visibleSections.forEachIndexed { index, section ->
                                SectionRow(
                                    section = section,
                                    complete = section !in completion.missing,
                                    onClick = { onAction(ProfileOverviewAction.OpenSection(section)) },
                                )
                                if (index != visibleSections.lastIndex) GroupDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One profile section, carrying its own completion state.
 *
 * A section that still needs filling in is marked with an amber pill *and* an amber icon tile, so
 * the reader can act on the overall percentage instead of opening each section to find the gaps.
 * Status is never colour-only: the pill carries text, and the row announces its state.
 */
@Composable
private fun SectionRow(section: ProfileSection, complete: Boolean, onClick: () -> Unit) {
    val label = stringResource(section.resource())
    val missingLabel = stringResource(Res.string.profile_section_missing)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = if (complete) label else "$label, $missingLabel" }
            .padding(TarmoqdaSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(
                    if (complete) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        TarmoqdaColors.WarningContainer
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                section.icon(),
                contentDescription = null,
                tint = if (complete) MaterialTheme.colorScheme.secondary else TarmoqdaColors.Warning,
                modifier = Modifier.size(20.dp),
            )
        }
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f).clearAndSetSemantics { },
        )
        if (complete) {
            Icon(
                Icons.Default.Check,
                contentDescription = null,
                tint = TarmoqdaColors.Success,
                modifier = Modifier.size(20.dp),
            )
        } else {
            TarmoqdaPill(text = missingLabel, tone = PillTone.Attention)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun ProfileSection.icon(): ImageVector = when (this) {
    ProfileSection.BASICS, ProfileSection.SUMMARY -> Icons.Default.AccountCircle
    ProfileSection.CONTACT -> Icons.Default.Email
    ProfileSection.SKILLS -> Icons.Default.Star
    ProfileSection.EXPERIENCE -> Icons.Default.Build
    ProfileSection.EDUCATION -> Icons.AutoMirrored.Filled.List
    ProfileSection.JOB_PREFERENCES -> Icons.Default.Settings
}
private fun ProfileSection.resource(): StringResource = when (this) {
    ProfileSection.BASICS -> Res.string.profile_basics
    ProfileSection.SUMMARY -> Res.string.profile_summary
    ProfileSection.EXPERIENCE -> Res.string.profile_experience
    ProfileSection.EDUCATION -> Res.string.profile_education
    ProfileSection.SKILLS -> Res.string.profile_skills
    ProfileSection.CONTACT -> Res.string.profile_contact
    ProfileSection.JOB_PREFERENCES -> Res.string.profile_preferences
}

/**
 * Circular avatar with a tap-to-change affordance; shows an upload spinner while saving.
 * With an avatar set, tapping opens a change/remove menu; without one it opens the picker directly.
 */
@Composable
private fun ProfileAvatar(
    avatarUrl: String?,
    isUploading: Boolean,
    onImagePicked: (bytes: ByteArray, fileName: String, mimeType: String) -> Unit,
    onRemove: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var menuOpen by remember { mutableStateOf(false) }
    val pickerLauncher = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Single,
    ) { files ->
        val file = files.firstOrNull() ?: return@rememberFilePickerLauncher
        scope.launch {
            val fileName = file.getName() ?: "avatar.jpg"
            onImagePicked(file.readByteArray(), fileName, mimeTypeForFileName(fileName))
        }
    }
    val changePhotoLabel = stringResource(Res.string.profile_avatar_change)
    Box(
        modifier = Modifier
            .size(96.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = !isUploading, role = Role.Button) {
                if (avatarUrl != null) menuOpen = true else pickerLauncher.launch()
            }
            .semantics { contentDescription = changePhotoLabel },
        contentAlignment = Alignment.Center,
    ) {
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(changePhotoLabel) },
                onClick = { menuOpen = false; pickerLauncher.launch() },
            )
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.profile_avatar_remove)) },
                onClick = { menuOpen = false; onRemove() },
            )
        }
        if (avatarUrl != null) {
            AsyncImage(
                model = avatarUrl,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            Icon(Icons.Default.AddCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        }
        if (isUploading) {
            Box(
                modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.scrim.copy(alpha = 0.4f)),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp), color = MaterialTheme.colorScheme.onPrimary)
            }
        }
    }
}

/** Maps a picked file's extension to the MIME type sent as the upload's Content-Type. */
private fun mimeTypeForFileName(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "png" -> "image/png"
    "webp" -> "image/webp"
    "heic" -> "image/heic"
    "heif" -> "image/heif"
    else -> "image/jpeg"
}

/** Resolves a backend-relative asset path (e.g. `assets/avatar/x.png`) to an absolute URL. */
private fun resolveAssetUrl(assetBaseUrl: String, path: String): String =
    if (path.startsWith("http://") || path.startsWith("https://")) path
    else "${assetBaseUrl.trimEnd('/')}/${path.trimStart('/')}"
