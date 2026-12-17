package com.slouka.app.words

import com.slouka.app.network.api.responses.WordSearchEntryResponse
import com.slouka.app.network.api.responses.WordSearchResponse
import com.slouka.app.network.api.responses.WordSourceResponse
import com.slouka.app.network.api.responses.WordSynonymsEntryResponse
import com.slouka.app.network.api.responses.WordTranslationEntryResponse

internal fun <T> WordSearchResponse<T>.toPage(transform: (T) -> WordSearchResult): WordSearchPage =
    WordSearchPage(
        results = this.items.map(transform),
        totalArticles = this.pagination.total.takeIf { this.pagination.relation == "eq" },
        suggestions = this.suggestions
    )

internal fun WordSearchEntryResponse.toResult(): WordSearchResult =
    this.source.result(this.word, this.homonym, this.grammar, this.definitions.mapNotNull { definition ->
        meaning(definition.text, definition.examples.map { it.text })
    })

internal fun WordTranslationEntryResponse.toResult(): WordSearchResult =
    this.source.result(this.word, this.homonym, this.grammar, this.translations.mapNotNull { translation ->
        meaning(translation.text, translation.examples)
    })

internal fun WordSynonymsEntryResponse.toResult(): WordSearchResult =
    this.source.result(this.word, meanings = listOfNotNull(meaning(this.synonyms)))

private fun meaning(text: String, examples: List<String> = emptyList()): WordMeaning? =
    if (text.isBlank()) null else WordMeaning(
        definition = text,
        examples = examples.filter { it.isNotBlank() }.map { WordExample(it) }
    )

private fun WordSourceResponse.result(
    word: String,
    homonym: String? = null,
    grammar: String? = null,
    meanings: List<WordMeaning>
): WordSearchResult = WordSearchResult(
    word = word,
    homonym = homonym?.takeIf { it.isNotBlank() },
    forms = grammar?.trim()?.trimStart(',')?.trimStart()?.takeIf { it.isNotBlank() },
    meanings = meanings,
    dictionaryId = this.dictionaryId,
    dictionaryName = this.dictionaryName,
    articleId = this.articleId
)
