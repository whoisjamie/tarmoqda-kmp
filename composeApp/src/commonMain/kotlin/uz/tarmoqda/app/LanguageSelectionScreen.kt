package uz.tarmoqda.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.AuthScreenScaffold
import uz.tarmoqda.core.designsystem.TarmoqdaSizes
import uz.tarmoqda.core.designsystem.TarmoqdaSpacing
import uz.tarmoqda.resources.Res
import uz.tarmoqda.resources.language_continue
import uz.tarmoqda.resources.language_en
import uz.tarmoqda.resources.language_ru
import uz.tarmoqda.resources.language_selection_heading
import uz.tarmoqda.resources.language_selection_supporting
import uz.tarmoqda.resources.language_uz

/**
 * First screen of a first run: pick a language before anything else is shown.
 *
 * The value proposition that used to sit above this picker now follows it as [OnboardingScreen],
 * because presenting English marketing copy to someone who has not yet said they read English was
 * backwards — everything after this screen renders in the language chosen here.
 */
@Composable
fun LanguageSelectionScreen(state: LanguageSelectionState, onSelect: (AppLanguage) -> Unit, onContinue: () -> Unit) {
    AuthScreenScaffold(
        onBack = null,
        footerText = stringResource(Res.string.language_continue),
        onFooterClick = onContinue,
        footerEnabled = state.selected != null,
    ) {
        Text(
            text = stringResource(Res.string.language_selection_heading),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = stringResource(Res.string.language_selection_supporting),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = TarmoqdaSpacing.xs, bottom = TarmoqdaSpacing.lg),
        )
        Column(
            Modifier.selectableGroup(),
            verticalArrangement = Arrangement.spacedBy(TarmoqdaSpacing.xs),
        ) {
            LanguageRow(AppLanguage.UZBEK, Res.string.language_uz, state.selected == AppLanguage.UZBEK, onSelect)
            LanguageRow(AppLanguage.RUSSIAN, Res.string.language_ru, state.selected == AppLanguage.RUSSIAN, onSelect)
            LanguageRow(AppLanguage.ENGLISH, Res.string.language_en, state.selected == AppLanguage.ENGLISH, onSelect)
        }
    }
}

/**
 * Selection is carried by the whole row, not just the radio, and the row is the single semantic
 * node — otherwise a screen reader announces the label and the control separately.
 */
@Composable
private fun LanguageRow(
    language: AppLanguage,
    label: StringResource,
    selected: Boolean,
    onSelect: (AppLanguage) -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = TarmoqdaSizes.minimumTouchTarget)
            .selectable(selected = selected, role = Role.RadioButton, onClick = { onSelect(language) }),
        shape = MaterialTheme.shapes.medium,
        color = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = androidx.compose.foundation.BorderStroke(
            width = 1.5.dp,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = TarmoqdaSpacing.md, vertical = TarmoqdaSpacing.sm),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            RadioButton(selected = selected, onClick = null)
        }
    }
}
