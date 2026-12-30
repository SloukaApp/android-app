package com.slouka.app.ui.screens.home.model

import com.slouka.app.R
import com.slouka.app.network.api.responses.WordDetailResponse
import com.slouka.app.network.api.responses.WordPageResponse
import com.slouka.app.network.api.responses.WordSearchResponse
import com.slouka.app.network.api.responses.WordTranslationEntryResponse
import com.slouka.app.network.errors.NetworkError
import com.slouka.app.ui.UiText
import com.slouka.app.words.WordSearchMode
import com.slouka.app.words.WordSearchRequest
import com.slouka.app.words.WordSummary
import com.slouka.app.words.toDetail
import com.slouka.app.words.toPage
import com.slouka.app.words.wordFixture
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response

class WordSearchPagingTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val lookup = json.decodeFromString<WordPageResponse>(wordFixture("lookup"))
    private val first = WordSearchMode.DICTIONARY.firstRequest
    private val initial = WordSearchViewState(query = " КАСА ", nextRequest = first)

    @Test
    fun offsetAdvancesByRowsReceivedAndPreservesOrderSelectionAndSuggestions() {
        assertEquals(WordSearchRequest.Words(offset = 0, limit = 20), first)
        val firstPage = lookup.copy(items = lookup.items.take(2), suggestions = listOf("каса́"))
        val state = initial.append(firstPage.toPage(), "каса", first).copy(selectedIndex = 1)
        assertEquals(WordSearchRequest.Words(offset = 2, limit = 20), state.nextRequest)
        val next = lookup.copy(offset = 2, items = lookup.items.drop(2))
        val complete = state.append(next.toPage(), "каса", checkNotNull(state.nextRequest))
        assertEquals(lookup.toPage().results, complete.results)
        assertEquals(1, complete.selectedIndex)
        assertEquals(3, complete.total)
        assertEquals(listOf("каса́"), complete.suggestions)
        assertNull(complete.nextRequest)
    }

    @Test
    fun offsetCountsRowsButListMergesByUuidAndStopsOnAnEmptyPage() {
        val page = lookup.copy(items = listOf(lookup.items.first(), lookup.items.first().copy(preview = "new")))
        val state = initial.append(page.toPage(), "каса", first)
        assertEquals(1, state.results.size)
        assertEquals(WordSearchRequest.Words(offset = 2), state.nextRequest)
        val empty = lookup.copy(items = emptyList(), offset = 2)
        assertNull(state.append(empty.toPage(), "каса", checkNotNull(state.nextRequest)).nextRequest)
    }

    @Test
    fun staleSearchOrDetailCannotReplaceANewQueryModeOrSelectedWord() {
        val otherTerm = initial.copy(query = "каса́")
        assertSame(otherTerm, otherTerm.append(lookup.toPage(), "каса", first))
        val mode = WordSearchMode.TRANSLATION
        val otherMode = initial.copy(mode = mode, nextRequest = mode.firstRequest)
        assertSame(otherMode, otherMode.append(lookup.toPage(), "каса", first))
        val selected = initial.append(lookup.toPage(), "каса", first)
        val words = selected.results.filterIsInstance<WordSummary>()
        val request = WordDetailViewState(words[1].id, words[1].title)
        val pending = selected.copy(detail = request, selectedIndex = 1)
        val away = pending.copy(detail = WordDetailViewState(words[2].id, words[2].title), selectedIndex = 2)
        val detail = json.decodeFromString<WordDetailResponse>(wordFixture("detail")).toDetail()
        assertSame(away, away.finishDetail(request, detail, null))
        assertEquals(detail, pending.finishDetail(request, detail, null).detail?.word)
    }

    @Test
    fun translationUsesOneBasedPagesAndStopsAtTheExactUpstreamCount() {
        val mode = WordSearchMode.TRANSLATION
        assertEquals(WordSearchRequest.Translation(1), mode.firstRequest)
        val response = json.decodeFromString<WordSearchResponse<WordTranslationEntryResponse>>(wordFixture("translate"))
        val state = WordSearchViewState(query = "коса", mode = mode, nextRequest = mode.firstRequest)
        val result = state.append(response.toPage(1), "коса", mode.firstRequest)
        assertEquals("коса́ II", result.results.single().title)
        assertNull(result.nextRequest)
        assertNull(result.detail)
    }

    @Test
    fun unavailableAndMissingDetailsHaveDistinctMessagesAndOtherFailuresUseSharedHandling() {
        fun error(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody()))
        val mode = WordSearchMode.DICTIONARY
        val missing = error(404).wordSearchError(mode, detail = true)
        assertEquals(NetworkError.NOT_FOUND, missing.reason)
        assertEquals(UiText.Resource(R.string.home_search_missing_word), missing.title)
        assertEquals(UiText.Resource(R.string.home_search_unavailable), error(503).wordSearchError(mode).title)
        assertEquals(UiText.Resource(R.string.home_search_detail_error), error(500).wordSearchError(mode, true).title)
        assertEquals(NetworkError.RATE_LIMIT, error(429).wordSearchError(mode).reason)
        assertEquals(NetworkError.INVALID_INPUT, error(422).wordSearchError(mode).reason)
    }
}
