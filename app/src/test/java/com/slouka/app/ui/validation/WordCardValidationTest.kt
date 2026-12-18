package com.slouka.app.ui.validation

import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewState
import com.slouka.app.ui.screens.wordcard.model.WordCardField
import com.slouka.app.words.WordExample
import com.slouka.app.words.WordMeaning
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WordCardValidationTest {
    @Test
    fun returnsEveryInvalidFieldInDisplayOrder() {
        val draft = WordCardEditorViewState(
            word = " ",
            meanings = listOf(
                WordMeaning("плод", examples = listOf(WordExample("яблык"), WordExample(""))),
                WordMeaning("", dictionaryName = "назва\u0000")
            ),
            note = "\u0000"
        )
        assertEquals(
            listOf(
                WordCardField.Word,
                WordCardField.Example(0, 1),
                WordCardField.Definition(1),
                WordCardField.Dictionary(1),
                WordCardField.Note
            ),
            wordCardErrors(draft).keys.toList()
        )
    }

    @Test
    fun countsCodePointsAndClearsCorrectedFields() {
        val draft = WordCardEditorViewState("🍏".repeat(512), listOf(WordMeaning("плод")))
        assertEquals(setOf(WordCardField.Word), wordCardErrors(draft.copy(word = draft.word + "a")).keys)
        assertTrue(wordCardErrors(draft).isEmpty())
    }

    @Test
    fun editingDoesNotRejectTheReadOnlyWord() {
        val draft = WordCardEditorViewState("", listOf(WordMeaning(" ")), cardId = "saved")
        assertEquals(setOf(WordCardField.Definition(0)), wordCardErrors(draft).keys)
    }
}
