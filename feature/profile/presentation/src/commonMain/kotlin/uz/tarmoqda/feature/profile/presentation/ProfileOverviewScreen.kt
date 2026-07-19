package uz.tarmoqda.feature.profile.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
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
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.feature.profile.domain.ProfileSection
import uz.tarmoqda.feature.profile.domain.completion
import uz.tarmoqda.feature.profile.resources.Res
import uz.tarmoqda.feature.profile.resources.*

@Composable
fun ProfileOverviewScreen(state: ProfileOverviewState, onAction: (ProfileOverviewAction) -> Unit, assetBaseUrl: String) {
    val snapshot = state.snapshot
    if (state.isInitialLoading && snapshot == null) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            CircularProgressIndicator()
            Text(stringResource(Res.string.profile_loading), Modifier.padding(top = 16.dp))
        }
        return
    }
    val completion = snapshot?.let { it.profile.completion() }
    Column(
        Modifier
            .fillMaxSize()
            .premiumBackground()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(Res.string.profile_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        ProfileAvatar(
            avatarUrl = snapshot?.profile?.avatarUrl?.let { resolveAssetUrl(assetBaseUrl, it) },
            isUploading = state.isUploadingAvatar,
            onImagePicked = { bytes, fileName, mimeType -> onAction(ProfileOverviewAction.UploadAvatar(bytes, fileName, mimeType)) },
            onRemove = { onAction(ProfileOverviewAction.RemoveAvatar) },
        )
        state.avatarError?.let { Text(stringResource(it.resource()), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium) }

        CachedStatusChip(
            visible = snapshot?.isOffline == true || snapshot?.isStale == true,
            label = stringResource(if (snapshot?.isOffline == true) Res.string.profile_offline else Res.string.profile_stale)
        )

        if (state.refreshError != null && snapshot?.profile == null) {
            StatusCard(stringResource(Res.string.profile_error))
            TarmoqdaButton(
                text = stringResource(Res.string.profile_retry),
                onClick = { onAction(ProfileOverviewAction.Refresh) },
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (snapshot?.profile == null && state.refreshError == null) Text(stringResource(Res.string.profile_empty))
        if (completion != null) {
            TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(Res.string.profile_completion), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("${completion.percent}%", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            val editableSections = setOf(ProfileSection.BASICS, ProfileSection.CONTACT, ProfileSection.SKILLS, ProfileSection.EXPERIENCE, ProfileSection.EDUCATION, ProfileSection.JOB_PREFERENCES)
            val visibleSections = editableSections.toList() + completion.missing.filterNot(editableSections::contains)
            visibleSections.forEach { section ->
                // Every section routes somewhere: SUMMARY has no dedicated editor and opens the Basics editor.
                SectionCard(
                    label = section.resource(),
                    enabled = true,
                    onClick = { onAction(ProfileOverviewAction.OpenSection(section)) },
                )
            }
        }
        if (snapshot?.isRefreshing == true) LinearProgressIndicator(Modifier.fillMaxWidth())
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatusCard(message: String) {
    TarmoqdaCard(modifier = Modifier.fillMaxWidth()) {
        Text(message, Modifier.padding(16.dp))
    }
}

@Composable
private fun SectionCard(label: StringResource, enabled: Boolean, onClick: () -> Unit) {
    TarmoqdaCard(
        modifier = Modifier.fillMaxWidth().height(56.dp),
        onClick = if (enabled) onClick else null
    ) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 16.dp), 
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "✦",
                    color = if (enabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(end = 12.dp),
                    style = MaterialTheme.typography.titleMedium
                )
                Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            }
            if (enabled) {
                Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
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
            Text("+", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
