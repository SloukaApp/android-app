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
import java.net.UnknownHostException
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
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
    fun overlappingPagesContinueUntilAllDistinctUuidsAreLoaded() {
        val firstPage = lookup.copy(items = lookup.items.take(2), total = 4)
        val partial = initial.append(firstPage.toPage(), "каса", first)
        val overlap = lookup.copy(items = lookup.items.drop(1), offset = 2, total = 4)
        val more = partial.append(overlap.toPage(), "каса", checkNotNull(partial.nextRequest))
        assertEquals(WordSearchRequest.Words(offset = 4), more.nextRequest)
        val last = lookup.items.first().copy(id = UUID.randomUUID().toString(), homonym = "III")
        val finalPage = lookup.copy(items = listOf(last), offset = 4, total = 4)
        val complete = more.append(finalPage.toPage(), "каса", checkNotNull(more.nextRequest))
        assertEquals(listOf("каса́ I", "каса́ II", "ка́са", "каса́ III"), complete.results.map { it.title })
        assertNull(complete.nextRequest)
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
        assertSame(pending, pending.finishDetail(request, detail.copy(id = words[2].id), null))
        assertEquals(detail, pending.finishDetail(request, detail, null).detail?.word)
    }

    @Test
    fun reopeningTheSameWordIgnoresBothSuccessAndFailureFromTheOriginalRequest() {
        val detail = json.decodeFromString<WordDetailResponse>(wordFixture("detail")).toDetail()
        val original = WordDetailViewState(detail.id, detail.title)
        val reopened = WordDetailViewState(detail.id, detail.title)
        val state = initial.append(lookup.toPage(), "каса", first).copy(selectedIndex = 1, detail = reopened)
        val failure = UnknownHostException().wordSearchError(state.mode, detail = true)

        assertSame(state, state.finishDetail(original, detail, null))
        assertSame(state, state.finishDetail(original, null, failure))
        assertEquals(detail, state.finishDetail(reopened, detail, null).detail?.word)
    }

    @Test
    fun aSuccessfulEmptyLookupKeepsSuggestionsWithoutAnErrorOrAnotherPage() {
        val page = json.decodeFromString<WordPageResponse>(wordFixture("lookup_empty"))
        val state = initial.copy(query = page.query, isLoading = true).append(page.toPage(), page.query, first)
        assertTrue(state.results.isEmpty())
        assertEquals(listOf("сне́жань", "сне́жны"), state.suggestions)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertNull(state.detail)
        assertNull(state.nextRequest)
    }

    @Test
    fun translationUsesIndependentOneBasedPagesAndStopsAtTheExactUpstreamCount() {
        val mode = WordSearchMode.TRANSLATION
        assertEquals(WordSearchRequest.Translation(1), mode.firstRequest)
        val response = json.decodeFromString<WordSearchResponse<WordTranslationEntryResponse>>(wordFixture("translate"))
        val entry = response.items.single()
        val other = entry.copy(word = "коса́ч", homonym = null, source = entry.source.copy(articleId = "other"))
        val firstPage = response.copy(items = listOf(entry, other), pagination = response.pagination.copy(total = 2))
        val secondPage = firstPage.copy(items = listOf(entry.copy(
            homonym = "I", source = entry.source.copy(articleId = "example-2")
        )))
        val state = WordSearchViewState(query = "коса", mode = mode, nextRequest = mode.firstRequest)
        val partial = state.append(firstPage.toPage(1), "коса", mode.firstRequest)
        assertNull(partial.total)
        val next = checkNotNull(partial.nextRequest)
        assertEquals(WordSearchRequest.Translation(2), next)
        assertSame(partial, partial.append(lookup.toPage(), "коса", WordSearchRequest.Words(offset = 2)))
        val result = partial.append(secondPage.toPage(2), "коса", next)
        assertEquals(listOf("коса́ II", "коса́ч", "коса́ I"), result.results.map { it.title })
        assertNull(result.nextRequest)
        assertNull(result.detail)
    }

    @Test(expected = CancellationException::class)
    fun cancelledWordRequestDoesNotProduceAnError() {
        CancellationException().wordSearchError(WordSearchMode.DICTIONARY, detail = true)
    }

    @Test
    fun unavailableAndMissingDetailsHaveDistinctMessagesAndOtherFailuresUseSharedHandling() {
        fun error(code: Int) = HttpException(Response.error<Unit>(code, "".toResponseBody()))
        val mode = WordSearchMode.DICTIONARY
        val missing = error(404).wordSearchError(mode, detail = true)
        assertEquals(NetworkError.NOT_FOUND, missing.reason)
        assertEquals(UiText.Resource(R.string.home_search_missing_word), missing.title)
        assertEquals(UiText.Resource(R.string.home_search_unavailable), error(503).wordSearchError(mode).title)
        assertEquals(UiText.Resource(R.string.home_search_unavailable), error(503).wordSearchError(mode, true).title)
        assertEquals(UiText.Resource(R.string.home_search_detail_error), error(500).wordSearchError(mode, true).title)
        assertEquals(NetworkError.RATE_LIMIT, error(429).wordSearchError(mode).reason)
        assertEquals(UiText.Resource(R.string.auth_error_rate_limit), error(429).wordSearchError(mode, true).description)
        assertEquals(NetworkError.CONNECTION, UnknownHostException().wordSearchError(mode).reason)
        assertEquals(NetworkError.INVALID_INPUT, error(422).wordSearchError(mode).reason)
    }
}
