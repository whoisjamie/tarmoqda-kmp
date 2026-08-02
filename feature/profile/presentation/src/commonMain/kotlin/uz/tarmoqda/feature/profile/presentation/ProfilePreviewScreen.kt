package uz.tarmoqda.feature.profile.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.GroupDivider
import uz.tarmoqda.core.designsystem.GroupedSurface
import uz.tarmoqda.core.designsystem.ScreenHeader
import uz.tarmoqda.core.designsystem.SectionHeader
import uz.tarmoqda.core.designsystem.StatePanel
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.core.designsystem.premiumBackground
import uz.tarmoqda.feature.profile.domain.CandidateProfile
import uz.tarmoqda.feature.profile.resources.Res
import uz.tarmoqda.feature.profile.resources.*

@Composable
fun ProfilePreviewScreen(profile: CandidateProfile?, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().premiumBackground()) {
        ScreenHeader(
            title = stringResource(Res.string.profile_preview_title),
            onBack = onBack,
            modifier = Modifier.padding(horizontal = TarmoqdaSpacing.sm),
        )
        if (profile == null) {
            StatePanel(Modifier.padding(TarmoqdaSpacing.lg)) { Text(stringResource(Res.string.profile_empty)) }
            return@Column
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = TarmoqdaSpacing.lg, vertical = TarmoqdaSpacing.md),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.lg),
        ) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.extraLarge,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                ) {
                    Column(Modifier.padding(TarmoqdaSpacing.lg), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs)) {
                        Text(profile.fullName(), style = MaterialTheme.typography.headlineMedium)
                        profile.headline.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
                        profile.address.takeIf(String::isNotBlank)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onPrimary.copy(alpha = .78f)) }
                    }
                }
            }
            item { Text(stringResource(Res.string.profile_preview_supporting), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            profile.summary.takeIf(String::isNotBlank)?.let { summary ->
                item { PreviewSection(stringResource(Res.string.profile_about), listOf(summary)) }
            }
            if (profile.skills.isNotEmpty() || profile.languages.isNotEmpty() || profile.interests.isNotEmpty()) {
                item {
                    SectionHeader(stringResource(Res.string.profile_skills))
                    GroupedSurface {
                        PreviewValue(stringResource(Res.string.profile_skills), profile.skills.joinToString(", "))
                        if (profile.languages.isNotEmpty()) { GroupDivider(); PreviewValue(stringResource(Res.string.profile_languages), profile.languages.joinToString(", ")) }
                        if (profile.interests.isNotEmpty()) { GroupDivider(); PreviewValue(stringResource(Res.string.profile_interests), profile.interests.joinToString(", ")) }
                    }
                }
            }
            if (profile.experience.isNotEmpty()) {
                item { SectionHeader(stringResource(Res.string.profile_experience)) }
                items(profile.experience) { experience ->
                    PreviewSection(experience.title, listOf(experience.company, experience.location, experience.description).filter(String::isNotBlank))
                }
            }
            if (profile.education.isNotEmpty()) {
                item { SectionHeader(stringResource(Res.string.profile_education)) }
                items(profile.education) { education ->
                    PreviewSection(education.school, listOf(education.degree, education.fieldOfStudy, education.description).filter(String::isNotBlank))
                }
            }
            profile.contact?.let { contact ->
                val contactValues = listOfNotNull(contact.website, contact.linkedin, contact.telegram, contact.github).filter(String::isNotBlank)
                if (contactValues.isNotEmpty()) item { PreviewSection(stringResource(Res.string.profile_contact), contactValues) }
            }
            item { androidx.compose.foundation.layout.Spacer(Modifier.padding(bottom = TarmoqdaSpacing.lg)) }
        }
    }
}

@Composable
private fun PreviewSection(title: String, values: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm)) {
        SectionHeader(title)
        GroupedSurface {
            values.forEachIndexed { index, value ->
                Text(value, Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md), style = MaterialTheme.typography.bodyLarge)
                if (index != values.lastIndex) GroupDivider()
            }
        }
    }
}

@Composable
private fun PreviewValue(label: String, value: String) {
    Column(Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md), verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xxs)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyLarge)
    }
}

private fun CandidateProfile.fullName(): String =
    listOf(firstName, lastName).filter(String::isNotBlank).joinToString(" ").ifBlank { headline }
