package uz.tarmoqda.feature.profile.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.TarmoqdaButton
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.feature.profile.domain.ProfileSection
import uz.tarmoqda.feature.profile.domain.completion
import uz.tarmoqda.feature.profile.resources.Res
import uz.tarmoqda.feature.profile.resources.*

@Composable
fun ProfileOverviewScreen(state: ProfileOverviewState, onAction: (ProfileOverviewAction) -> Unit) {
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
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(stringResource(Res.string.profile_title), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        if (snapshot?.isOffline == true) StatusCard(stringResource(Res.string.profile_offline))
        else if (snapshot?.isStale == true) StatusCard(stringResource(Res.string.profile_stale))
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
            Text(stringResource(Res.string.profile_completion), style = MaterialTheme.typography.titleLarge)
            val progressDescription = "${completion.percent}%"
            LinearProgressIndicator(
                progress = { completion.percent / 100f },
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = progressDescription },
            )
            Text("${completion.percent}%", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(stringResource(if (completion.missing.isEmpty()) Res.string.profile_ready else Res.string.profile_missing))
            val editableSections = setOf(ProfileSection.BASICS, ProfileSection.CONTACT, ProfileSection.SKILLS, ProfileSection.EXPERIENCE, ProfileSection.EDUCATION, ProfileSection.JOB_PREFERENCES)
            val visibleSections = editableSections.toList() + completion.missing.filterNot(editableSections::contains)
            visibleSections.forEach { section ->
                SectionCard(
                    label = section.resource(),
                    enabled = section in editableSections,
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
        Row(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("○", modifier = Modifier.padding(end = 12.dp))
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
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
