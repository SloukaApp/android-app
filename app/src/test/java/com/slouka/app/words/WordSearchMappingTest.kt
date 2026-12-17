package com.slouka.app.words

import com.slouka.app.network.api.responses.WordSearchEntryResponse
import com.slouka.app.network.api.responses.WordSearchResponse
import com.slouka.app.network.api.responses.WordSynonymsEntryResponse
import com.slouka.app.network.api.responses.WordTranslationEntryResponse
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class WordSearchMappingTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun emptyPageKeepsSuggestionsInServerOrder() {
        val response = this.json.decodeFromString<WordSearchResponse<WordSearchEntryResponse>>(
            """
            {
                "items": [],
                "suggestions": ["яблык", "яблыня"],
                "pagination": {"upstream_total": 0, "upstream_relation": "eq"}
            }
            """
        )
        val page = response.toPage { it.toResult() }
        assertEquals(listOf("яблык", "яблыня"), page.suggestions)
    }

    @Test
    fun dictionaryKeepsExamplesAndForms() {
        val response = this.page<WordSearchEntryResponse>(
            """
            "homonym": "1", "grammar": ", -а, м.",
            "definitions": [{"text": "Будынак", "examples": [{"text": "Новы дом", "citation": null}]}]
            """
        )
        val page = response.toPage { it.toResult() }
        val result = page.results.single()
        assertEquals("дом 1", result.title)
        assertEquals("-а, м.", result.forms)
        assertEquals("Новы дом", result.meanings.single().examples.single().text)
        assertEquals(1, page.totalArticles)
    }

    @Test
    fun translationKeepsEachMeaningWithItsOwnExamples() {
        val response = this.page<WordTranslationEntryResponse>(
            """
            "homonym": null, "grammar": null,
            "translations": [
                {"number": 1, "text": "дом", "examples": ["вялікі дом", ""]},
                {"number": 2, "text": "хата", "examples": []}
            ]
            """
        )
        val result = response.toPage { it.toResult() }.results.single()
        assertEquals("дом", result.title)
        assertEquals(listOf(WordMeaning("дом", examples = listOf(WordExample("вялікі дом"))), WordMeaning("хата")), result.meanings)
    }

    @Test
    fun synonymsKeepTheSourceTextAndDoNotTreatAnEstimateAsTheLastPage() {
        val response = this.page<WordSynonymsEntryResponse>(""" "synonyms": "хата, будынак; жытло" """, "gte")
        val page = response.toPage { it.toResult() }
        assertNull(page.totalArticles)
        val result = page.results.single()
        assertEquals("хата, будынак; жытло", result.meanings.single().definition)
        assertEquals("Слоўнік", result.dictionaryName)
        assertEquals("123", result.articleId)
    }

    private inline fun <reified T> page(fields: String, relation: String = "eq"): WordSearchResponse<T> =
        this.json.decodeFromString(
            """
            {
                "query": "дом",
                "items": [{
                    "word": "дом",
                    "source": {"dictionary_id": "test", "dictionary_name": "Слоўнік", "article_id": "123"},
                    $fields
                }],
                "suggestions": [],
                "pagination": {"requested_page": 1, "upstream_current": 1, "upstream_total": 1, "upstream_relation": "$relation"}
            }
            """
        )
}
