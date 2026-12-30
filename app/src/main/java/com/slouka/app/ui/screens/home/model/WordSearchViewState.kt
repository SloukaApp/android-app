package com.slouka.app.ui.screens.home.model

import com.slouka.app.R
import com.slouka.app.ui.UiText
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.errors.errorState
import com.slouka.app.words.WordDetail
import com.slouka.app.words.WordSearchMode
import com.slouka.app.words.WordSearchPage
import com.slouka.app.words.WordSearchRequest
import com.slouka.app.words.WordSearchResult
import com.slouka.app.words.WordSummary
import com.slouka.app.words.WordTranslation
import java.text.Normalizer
import java.util.UUID
import retrofit2.HttpException

data class WordDetailViewState(
    val id: UUID,
    val title: String,
    val word: WordDetail? = null,
    val error: ErrorViewState? = null
) {
    val isLoading: Boolean get() = word == null && error == null
}

data class WordSearchViewState(
    val query: String = "",
    val mode: WordSearchMode = WordSearchMode.DICTIONARY,
    val results: List<WordSearchResult> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val selectedIndex: Int = 0,
    val nextRequest: WordSearchRequest? = null,
    val total: Int? = null,
    val detail: WordDetailViewState? = null,
    val isLoading: Boolean = false,
    val hint: UiText? = null,
    val error: ErrorViewState? = null
) {
    val completion: String?
        get() = this.suggestions.firstOrNull {
            this.query.isNotBlank() && it.length > this.query.length && it.startsWith(this.query, ignoreCase = true)
        }

    internal fun append(page: WordSearchPage, term: String, request: WordSearchRequest): WordSearchViewState {
        if (request != nextRequest || term != query.trim().lowercase()) return this
        val merged = (results + page.results).distinctBy { if (it is WordSummary) it.id else it }
        val articleCount = if (mode == WordSearchMode.DICTIONARY) merged.size else {
            merged.filterIsInstance<WordTranslation>().distinctBy { it.dictionaryId to it.articleId }.size
        }
        val hasMore = merged.size > results.size && (page.totalArticles == null || articleCount < page.totalArticles)
        val index = if (results.isEmpty() && mode == WordSearchMode.TRANSLATION) {
            val normalized = normalizeHeadword(term)
            merged.indexOfFirst { normalizeHeadword(it.word) == normalized }.coerceAtLeast(0)
        } else selectedIndex
        return copy(
            results = merged,
            suggestions = if (results.isEmpty()) page.suggestions.forQuery(term) else suggestions,
            selectedIndex = index,
            nextRequest = page.nextRequest.takeIf { hasMore },
            total = page.totalArticles,
            isLoading = false,
            error = null
        )
    }

    internal fun finishDetail(request: WordDetailViewState, word: WordDetail?, error: ErrorViewState?): WordSearchViewState {
        if (detail != request || (word != null && word.id != request.id)) return this
        return copy(detail = request.copy(word = word, error = error))
    }
}

private fun normalizeHeadword(value: String): String =
    Normalizer.normalize(value.replace("\u0301", "").lowercase(), Normalizer.Form.NFC)

internal fun Throwable.wordSearchError(mode: WordSearchMode, detail: Boolean = false): ErrorViewState {
    val code = (this as? HttpException)?.code()
    val title = when {
        mode == WordSearchMode.DICTIONARY && code == 503 -> R.string.home_search_unavailable
        detail && code == 404 -> R.string.home_search_missing_word
        detail -> R.string.home_search_detail_error
        else -> R.string.home_search_error
    }
    return errorState(title)
}
