package com.slouka.app.ui.screens.wordcard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewEvent
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewState
import com.slouka.app.ui.screens.wordcard.model.WordCardField
import com.slouka.app.words.WordMeaning

@Composable
internal fun WordCardMeaningFields(
    meaning: WordMeaning,
    index: Int,
    state: WordCardEditorViewState,
    canRemove: Boolean,
    enabled: Boolean,
    onEvent: (WordCardEditorViewEvent) -> Unit
) {
    Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.word_card_editor_meaning, index + 1),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                if (canRemove) {
                    IconButton(onClick = { onEvent(WordCardEditorViewEvent.RemoveMeaning(index)) }, enabled = enabled) {
                        Icon(Icons.Rounded.Close, stringResource(R.string.word_card_editor_remove_meaning, index + 1))
                    }
                }
            }
            WordCardTextField(
                state = state,
                field = WordCardField.Definition(index),
                value = meaning.definition,
                onValueChange = { onEvent(WordCardEditorViewEvent.DefinitionChanged(index, it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.word_card_editor_definition)) },
                enabled = enabled
            )
            if (!state.isEditing || !meaning.dictionaryName.isNullOrBlank()) {
                WordCardTextField(
                    state = state,
                    field = WordCardField.Dictionary(index),
                    value = meaning.dictionaryName.orEmpty(),
                    onValueChange = { onEvent(WordCardEditorViewEvent.DictionaryChanged(index, it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.word_card_editor_dictionary)) },
                    enabled = enabled,
                    readOnly = state.isEditing,
                    singleLine = true
                )
            }
            meaning.examples.forEachIndexed { exampleIndex, example ->
                WordCardTextField(
                    state = state,
                    field = WordCardField.Example(index, exampleIndex),
                    value = example.text,
                    onValueChange = { onEvent(WordCardEditorViewEvent.ExampleChanged(index, exampleIndex, it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.word_card_editor_example, exampleIndex + 1)) },
                    enabled = enabled,
                    trailingIcon = {
                        IconButton(
                            onClick = { onEvent(WordCardEditorViewEvent.RemoveExample(index, exampleIndex)) },
                            enabled = enabled
                        ) {
                            Icon(Icons.Rounded.Close, stringResource(R.string.word_card_editor_remove_example, exampleIndex + 1))
                        }
                    }
                )
            }
            if (!state.isEditing) {
                TextButton(onClick = { onEvent(WordCardEditorViewEvent.AddExample(index)) }, enabled = enabled) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text(stringResource(R.string.word_card_editor_add_example), Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}
