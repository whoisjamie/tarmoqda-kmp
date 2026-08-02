package uz.tarmoqda.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.AuthScreenScaffold
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.resources.Res
import uz.tarmoqda.resources.language_continue
import uz.tarmoqda.resources.language_en
import uz.tarmoqda.resources.language_ru
import uz.tarmoqda.resources.language_selection_heading
import uz.tarmoqda.resources.language_selection_supporting
import uz.tarmoqda.resources.language_uz
import uz.tarmoqda.resources.onboarding_title
import uz.tarmoqda.resources.onboarding_supporting
import uz.tarmoqda.resources.onboarding_profile
import uz.tarmoqda.resources.onboarding_discover
import uz.tarmoqda.resources.onboarding_progress

@Composable
fun LanguageSelectionScreen(state: LanguageSelectionState, onSelect: (AppLanguage) -> Unit, onContinue: () -> Unit) {
    AuthScreenScaffold(
        onBack = null,
        footerText = stringResource(Res.string.language_continue),
        onFooterClick = onContinue,
        footerEnabled = state.selected != null,
    ) {
        Text(
            text = stringResource(Res.string.onboarding_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(Res.string.onboarding_supporting),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = TarmoqdaSpacing.xs, bottom = TarmoqdaSpacing.md),
        )
        TarmoqdaCard(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().padding(TarmoqdaSpacing.md),
                verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.sm),
            ) {
                BenefitText(stringResource(Res.string.onboarding_profile))
                BenefitText(stringResource(Res.string.onboarding_discover))
                BenefitText(stringResource(Res.string.onboarding_progress))
            }
        }
        Text(
            text = stringResource(Res.string.language_selection_heading),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = TarmoqdaSpacing.xl),
        )
        Text(
            text = stringResource(Res.string.language_selection_supporting),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = TarmoqdaSpacing.xs, bottom = TarmoqdaSpacing.lg),
        )
        LanguageRow(AppLanguage.UZBEK, Res.string.language_uz, state.selected == AppLanguage.UZBEK, onSelect)
        LanguageRow(AppLanguage.RUSSIAN, Res.string.language_ru, state.selected == AppLanguage.RUSSIAN, onSelect)
        LanguageRow(AppLanguage.ENGLISH, Res.string.language_en, state.selected == AppLanguage.ENGLISH, onSelect)
    }
}

@Composable
private fun BenefitText(text: String) {
    Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
}

@Composable
private fun LanguageRow(language: AppLanguage, label: StringResource, selected: Boolean, onSelect: (AppLanguage) -> Unit) {
    TarmoqdaCard(
        modifier = Modifier.fillMaxWidth().padding(top = TarmoqdaSpacing.xs),
        onClick = { onSelect(language) },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            RadioButton(
                selected = selected,
                onClick = null,
                colors = RadioButtonDefaults.colors(selectedColor = MaterialTheme.colorScheme.secondary),
            )
        }
    }
}
