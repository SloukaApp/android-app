package com.slouka.app.ui.screens.home.model

import com.slouka.app.ui.UiText
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.words.WordSearchMode
import com.slouka.app.words.WordSearchResult

data class WordSearchViewState(
    val query: String = "",
    val mode: WordSearchMode = WordSearchMode.DICTIONARY,
    val results: List<WordSearchResult> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val selectedIndex: Int = 0,
    val nextPage: Int? = null,
    val isLoading: Boolean = false,
    val hint: UiText? = null,
    val error: ErrorViewState? = null
) {
    val completion: String?
        get() = this.suggestions.firstOrNull {
            this.query.isNotBlank() && it.length > this.query.length && it.startsWith(this.query, ignoreCase = true)
        }
}
