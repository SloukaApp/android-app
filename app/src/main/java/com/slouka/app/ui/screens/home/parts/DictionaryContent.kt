package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.screens.home.model.HomeViewEvent
import com.slouka.app.ui.screens.home.model.WordDetailViewState
import com.slouka.app.ui.theme.dictionaryCaption
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.words.WordDefinition
import com.slouka.app.words.WordDetail
import com.slouka.app.words.WordSummary

@Composable
internal fun DictionaryContent(
    summary: WordSummary?,
    detail: WordDetailViewState?,
    excluded: Set<WordDefinition>,
    onToggle: (WordDefinition) -> Unit,
    onOpenWord: (HomeViewEvent.OpenWord) -> Unit
) {
    val word = detail?.word
    summary?.matches?.forEach { match ->
        if (match.kind != "lemma" || match.spelling != summary.word || match.features.isNotEmpty()) {
            Caption(readingText(match))
        }
    }
    when {
        detail?.error != null -> ErrorPlaceholder(
            detail.error,
            compact = true,
            onRetry = { onOpenWord(HomeViewEvent.OpenWord(detail.id, detail.title)) }
        )
        word == null -> {
            summary?.preview?.let { Text(it) }
            if (detail?.isLoading == true) CircularProgressIndicator()
        }
        else -> {
            val spellings = word.spellings.filterNot { it == word.word }
            if (spellings.isNotEmpty()) Caption(spellings.joinToString(" · "))
            if (word.senses.all { it.definitions.isEmpty() }) {
                Text(stringResource(R.string.home_search_no_definitions), style = MaterialTheme.typography.bodyMedium)
            } else {
                Caption(stringResource(R.string.home_search_select_definitions))
                word.senses.forEach { sense ->
                    if (sense.definitions.isNotEmpty()) {
                        Text(stringResource(R.string.home_search_sense, sense.number), style = MaterialTheme.typography.titleSmall)
                        sense.definitions.forEach { definition ->
                            DefinitionRow(definition, definition !in excluded) { onToggle(definition) }
                        }
                    }
                }
            }
            if (word.synonyms.isNotEmpty()) Synonyms(word, onOpenWord)
            WordGrammar(word)
        }
    }
}

@Composable
private fun DefinitionRow(definition: WordDefinition, selected: Boolean, onToggle: () -> Unit) {
    val selectable = definition.text.isNotBlank()
    Row(
        modifier = Modifier.fillMaxWidth().toggleable(
            value = selected, enabled = selectable, role = Role.Checkbox, onValueChange = { onToggle() }
        ).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectable) Checkbox(checked = selected, onCheckedChange = null)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (definition.labels.isNotEmpty()) Caption(definition.labels.joinToString(", "))
            if (selectable) Text(definition.text, style = MaterialTheme.typography.bodyLarge)
            definition.reference?.let { Caption(stringResource(R.string.home_search_reference, it)) }
            definition.notes.forEach { Caption(it) }
            definition.examples.forEach { example ->
                Text(example.text, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                example.citation?.let { Caption(it) }
            }
            Caption(definition.dictionaryName)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Synonyms(word: WordDetail, onOpenWord: (HomeViewEvent.OpenWord) -> Unit) {
    HorizontalDivider()
    Text(stringResource(R.string.home_search_synonyms), style = MaterialTheme.typography.titleSmall)
    word.synonyms.forEach { group ->
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            group.members.forEach { synonym ->
                val label = listOfNotNull(synonym.spelling, synonym.label).joinToString(" ")
                val id = synonym.wordId
                if (id == null || id == word.id) {
                    Text(label, Modifier.align(Alignment.CenterVertically), style = MaterialTheme.typography.bodyMedium)
                } else {
                    SuggestionChip(
                        onClick = { onOpenWord(HomeViewEvent.OpenWord(id, synonym.spelling)) },
                        label = { Text(label) }
                    )
                }
            }
        }
        Caption(group.dictionaryName)
    }
}

@Composable
private fun WordGrammar(word: WordDetail) {
    var expanded by rememberSaveable { mutableStateOf(word.senses.isEmpty()) }
    if (word.forms.isNotEmpty()) {
        HorizontalDivider()
        TextButton(onClick = { expanded = !expanded }) {
            Text(stringResource(if (expanded) R.string.home_search_hide_forms else R.string.home_search_show_forms))
        }
        if (expanded) {
            word.forms.forEach { form ->
                val info = listOfNotNull(grammarText(form.features, form.tag), form.kind, form.variant)
                Text(form.spelling, style = MaterialTheme.typography.bodyMedium)
                Caption(info.filter(String::isNotBlank).joinToString(" · "))
            }
        }
    }
    word.sources.forEach { source ->
        HorizontalDivider()
        Caption(listOf(source.name, source.version).filter(String::isNotBlank).joinToString(" · "))
        val grammar = listOfNotNull(
            source.title.takeUnless { it == word.title }, source.grammar, partOfSpeech(source.partOfSpeech),
            grammarText(source.features, source.tag)
        ) + source.labels
        if (grammar.isNotEmpty()) Caption(grammar.joinToString(" · "))
        source.phrases.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic) }
        if (source.related.isNotEmpty()) Caption(stringResource(R.string.home_search_related, source.related.joinToString(", ")))
    }
}

@Composable
private fun Caption(value: String) {
    Text(value, style = MaterialTheme.typography.labelSmall.dictionaryCaption, color = MaterialTheme.colorScheme.onSurfaceVariant)
}
