package com.slouka.app.ui.validation

import com.slouka.app.R
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewState
import com.slouka.app.ui.screens.wordcard.model.WordCardField

internal fun wordCardErrors(draft: WordCardEditorViewState): Map<WordCardField, Int> = buildMap {
    val word = draft.word.trim()
    if (!draft.isEditing && (word.isEmpty() || '\u0000' in word || Character.codePointCount(word, 0, word.length) > 512)) {
        put(WordCardField.Word, R.string.word_card_editor_word_error)
    }
    if (!draft.isEditing && draft.meanings.isEmpty()) {
        put(WordCardField.Definition(0), R.string.word_card_editor_meaning_error)
    }
    draft.meanings.forEachIndexed { index, meaning ->
        if (meaning.definition.isBlank() || '\u0000' in meaning.definition) {
            put(WordCardField.Definition(index), R.string.word_card_editor_meaning_error)
        }
        if ('\u0000' in meaning.dictionaryName.orEmpty()) {
            put(WordCardField.Dictionary(index), R.string.word_card_editor_text_error)
        }
        meaning.examples.forEachIndexed { position, example ->
            if (example.text.isBlank() || '\u0000' in example.text) {
                put(WordCardField.Example(index, position), R.string.word_card_editor_example_error)
            }
        }
    }
    if ('\u0000' in draft.note) put(WordCardField.Note, R.string.word_card_editor_text_error)
}
