package com.slouka.app.ui.screens.home.model

import com.slouka.app.words.WordSearchMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WordSearchViewStateTest {
    @Test
    fun firstLongerPrefixWinsInEveryMode() {
        val suggestions = listOf("ябка", "ябл", "яблыня", "яблык")
        WordSearchMode.entries.forEach { mode ->
            val search = WordSearchViewState(query = "Ябл", mode = mode, suggestions = suggestions)
            assertEquals("яблыня", search.completion)
        }
    }

    @Test
    fun correctionsDoNotReplaceTheTypedPrefix() {
        val search = WordSearchViewState(query = "яблк", suggestions = listOf("яблык"))
        assertNull(search.completion)
        assertNull(search.copy(query = "").completion)
    }

    @Test
    fun chipsSkipDuplicatesCurrentQueryAndInvalidSearchTerms() {
        val suggestions = listOf("  ", "ЯБЛ", " яблык ", "Яблык", "яб\nлык", "я".repeat(201), "яблыня")
        assertEquals(listOf("яблык", "яблыня"), suggestions.forQuery("ябл"))
    }
}
