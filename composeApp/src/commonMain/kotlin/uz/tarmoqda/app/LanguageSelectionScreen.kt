package uz.tarmoqda.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import uz.tarmoqda.core.designsystem.AuthScreenScaffold
import uz.tarmoqda.core.designsystem.TarmoqdaCard
import uz.tarmoqda.resources.Res
import uz.tarmoqda.resources.language_continue
import uz.tarmoqda.resources.language_en
import uz.tarmoqda.resources.language_ru
import uz.tarmoqda.resources.language_selection_heading
import uz.tarmoqda.resources.language_selection_supporting
import uz.tarmoqda.resources.language_uz

@Composable
fun LanguageSelectionScreen(state: LanguageSelectionState, onSelect: (AppLanguage) -> Unit, onContinue: () -> Unit) {
    AuthScreenScaffold(
        onBack = {},
        footerText = stringResource(Res.string.language_continue),
        onFooterClick = onContinue,
    ) {
        Text(
            text = stringResource(Res.string.language_selection_heading),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
        )
        Text(
            text = stringResource(Res.string.language_selection_supporting),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp, bottom = 20.dp),
        )
        LanguageRow(AppLanguage.UZBEK, Res.string.language_uz, state.selected == AppLanguage.UZBEK, onSelect)
        LanguageRow(AppLanguage.RUSSIAN, Res.string.language_ru, state.selected == AppLanguage.RUSSIAN, onSelect)
        LanguageRow(AppLanguage.ENGLISH, Res.string.language_en, state.selected == AppLanguage.ENGLISH, onSelect)
    }
}

@Composable
private fun LanguageRow(language: AppLanguage, label: StringResource, selected: Boolean, onSelect: (AppLanguage) -> Unit) {
    TarmoqdaCard(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        onClick = { onSelect(language) },
    ) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
            if (selected) Text("✓", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}
