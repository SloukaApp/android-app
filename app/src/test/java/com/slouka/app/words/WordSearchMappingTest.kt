package com.slouka.app.words

import com.slouka.app.network.api.responses.WordDetailResponse
import com.slouka.app.network.api.responses.WordPageResponse
import com.slouka.app.network.api.responses.WordSearchResponse
import com.slouka.app.network.api.responses.WordTranslationEntryResponse
import java.util.UUID
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Self-contained copies of SloukaApp/backend tests/fixtures/words.
internal fun wordFixture(name: String): String =
    checkNotNull(WordSearchMappingTest::class.java.getResourceAsStream("/words/$name.json"))
        .bufferedReader().use { it.readText() }

class WordSearchMappingTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun summariesPreserveServerOrderHomonymsAmbiguousReadingsAndNullablePreview() {
        val page = json.decodeFromString<WordPageResponse>(wordFixture("lookup")).toPage()
        val words = page.results.filterIsInstance<WordSummary>()
        assertEquals(listOf("каса́ I", "каса́ II", "ка́са"), words.map { it.title })
        assertEquals(3, words.map { it.id }.distinct().size)
        assertEquals(listOf("lemma", "form"), words[1].matches.map { it.kind })
        assertEquals("nominative", words[1].matches.last().features["case"])
        assertNull(words.last().preview)
        assertEquals(3, page.totalArticles)
        assertNull(page.nextRequest)
    }

    @Test
    fun inflectedSpellingRetainsItsGrammarAndReadingsMayOmitOptionalFields() {
        val page = json.decodeFromString<WordPageResponse>(
            """
            {
                "query": "сабакамі", "items": [{
                    "id": "019b0000-0000-7000-8000-000000000010", "lemma": "саба́ка",
                    "homonym": null, "part_of_speech": "NOUN", "preview": null,
                    "matches": [
                        {"kind": "form", "spelling": "саба́камі", "tag": "IP",
                         "features": {"number": "plural", "case": "instrumental"}},
                        {"kind": "variant", "spelling": "сабакамі"}
                    ]
                }],
                "total": 1, "offset": 0, "limit": 20, "suggestions": []
            }
            """
        ).toPage()
        val word = page.results.single() as WordSummary
        assertEquals("саба́ка", word.title)
        assertEquals("саба́камі", word.matches.first().spelling)
        assertEquals("instrumental", word.matches.first().features["case"])
        assertEquals("plural", word.matches.first().features["number"])
        assertTrue(word.matches.last().features.isEmpty())
    }

    @Test
    fun emptyPageKeepsSuggestionsInServerOrder() {
        val page = json.decodeFromString<WordPageResponse>(wordFixture("lookup_empty")).toPage()
        assertTrue(page.results.isEmpty())
        assertEquals(listOf("сне́жань", "сне́жны"), page.suggestions)
        assertNull(page.nextRequest)
    }

    @Test
    fun detailKeepsSourceSpecificDefinitionsExamplesPhrasesAndLinkedOrUnlinkedSynonyms() {
        val detail = json.decodeFromString<WordDetailResponse>(wordFixture("detail")).toDetail()
        val definitions = detail.senses.single().definitions
        assertEquals("каса́ II", detail.title)
        assertEquals(listOf("Вастрыць касу."), detail.sources.first().phrases)
        assertEquals(listOf("касе́ц"), detail.sources.first().related)
        assertEquals("ж.", detail.sources.first().grammar)
        assertEquals(2, definitions.size)
        val group = detail.synonyms.single()
        assertEquals("абл.", group.members.first().label)
        assertEquals(UUID.fromString("019b0000-0000-7000-8000-000000000004"), group.members.first().wordId)
        assertNull(group.members.last().wordId)
        val card = checkNotNull(detail.cardSelection(emptySet()))
        assertEquals("каса́", card.word)
        assertEquals(listOf("Навучальны прыклад А", "Навучальны прыклад Б"), card.meanings.map { it.dictionaryName })
        assertEquals(listOf(WordExample("Касу пакінулі ў хляве.")), card.meanings.first().examples)
        assertTrue(card.meanings.last().examples.isEmpty())
        assertEquals(listOf(card.meanings.last()), detail.cardSelection(setOf(definitions.first()))?.meanings)
        assertNull(detail.cardSelection(definitions.toSet()))
    }

    @Test
    fun wordWithOnlyMorphologyStartsAManualCardWithoutInventingDefinitions() {
        val detail = json.decodeFromString<WordDetailResponse>(wordFixture("detail_morphology")).toDetail()
        assertEquals("ка́са", detail.forms.single().spelling)
        assertEquals("singular", detail.forms.single().features["number"])
        assertEquals("NCIINF2", detail.sources.single().tag)
        assertEquals(WordCardSelection("ка́са", emptyList()), detail.cardSelection(emptySet()))
    }

    @Test
    fun translationKeepsBothMeaningsExamplesAndDictionaryAndDoesNotTreatAnEstimateAsTheLastPage() {
        val response = json.decodeFromString<WordSearchResponse<WordTranslationEntryResponse>>(
            """
            {
                "query": "собака",
                "items": [{
                    "word": "соба́ка",
                    "source": {"dictionary_id": "test", "dictionary_name": "Слоўнік", "article_id": "123"},
                    "homonym": null, "grammar": ", ж.",
                    "translations": [
                        {"number": 1, "text": "саба́ка", "examples": ["вялікі сабака", ""]},
                        {"number": 2, "text": "пёс", "examples": []}
                    ]
                }],
                "suggestions": [],
                "pagination": {"requested_page": 1, "upstream_current": 1, "upstream_total": 1, "upstream_relation": "gte"}
            }
            """
        )
        val page = response.toPage(1)
        assertNull(page.totalArticles)
        assertEquals(WordSearchRequest.Translation(2), page.nextRequest)
        val result = page.results.single() as WordTranslation
        assertEquals("ж.", result.forms)
        assertEquals(listOf(
            WordMeaning("саба́ка", "Слоўнік", listOf(WordExample("вялікі сабака"))),
            WordMeaning("пёс", "Слоўнік")
        ), result.cardSelection().meanings)
    }
}
