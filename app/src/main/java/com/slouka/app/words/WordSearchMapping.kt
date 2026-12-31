package com.slouka.app.words

import com.slouka.app.network.api.responses.WordArticleResponse
import com.slouka.app.network.api.responses.WordDetailResponse
import com.slouka.app.network.api.responses.WordPageResponse
import com.slouka.app.network.api.responses.WordSearchResponse
import com.slouka.app.network.api.responses.WordTranslationEntryResponse
import java.util.UUID

internal fun WordPageResponse.toPage(): WordSearchPage {
    val nextOffset = offset.toLong() + items.size
    return WordSearchPage(
        results = items.map { item ->
            WordSummary(
                id = UUID.fromString(item.id),
                word = item.lemma,
                homonym = item.homonym,
                preview = item.preview,
                partOfSpeech = item.partOfSpeech,
                matches = item.matches.map { WordReading(it.kind, it.spelling, it.tag, it.features) }
            )
        },
        totalArticles = total,
        suggestions = suggestions,
        nextRequest = if (items.isNotEmpty() && nextOffset < total) {
            WordSearchRequest.Words(offset = nextOffset.toInt(), limit = limit)
        } else null
    )
}

internal fun WordSearchResponse<WordTranslationEntryResponse>.toPage(page: Int): WordSearchPage =
    WordSearchPage(
        results = items.map { item ->
            val source = item.source
            WordTranslation(
                word = item.word,
                homonym = item.homonym?.takeIf { it.isNotBlank() },
                forms = item.grammar?.trim()?.trimStart(',')?.trimStart()?.takeIf { it.isNotBlank() },
                meanings = item.translations.filter { it.text.isNotBlank() }.map { translation ->
                    WordMeaning(
                        definition = translation.text,
                        examples = translation.examples.filter { it.isNotBlank() }.map { WordExample(it) }
                    )
                },
                dictionaryId = source.dictionaryId,
                dictionaryName = source.dictionaryName,
                articleId = source.articleId
            )
        },
        // Verbum counts pages. Each page can contain multiple translated entries.
        totalArticles = null,
        suggestions = suggestions,
        nextRequest = if (items.isNotEmpty() && (pagination.relation != "eq" || page < pagination.total)) {
            WordSearchRequest.Translation(page + 1)
        } else null
    )

private val WordArticleResponse.name: String get() = attribution.ifBlank { source }

internal fun WordDetailResponse.toDetail(): WordDetail {
    fun dictionaryName(code: String, locator: String): String =
        sources.firstOrNull { it.source == code && it.locator == locator }?.name
            ?: sources.firstOrNull { it.source == code }?.name
            // A reverse synonym group may refer to a source outside the selected word.
            ?: if (code == "klyshka") "М. Клышка. Слоўнік сінонімаў і блізказначных слоў" else code

    return WordDetail(
        id = UUID.fromString(id),
        word = lemma,
        homonym = homonym,
        partOfSpeech = partOfSpeech,
        spellings = spellings,
        sources = sources.map { source ->
            WordArticle(
                name = source.name,
                version = source.version,
                title = listOfNotNull(source.lemma, source.homonym).joinToString(" "),
                grammar = source.grammar,
                partOfSpeech = source.partOfSpeech,
                tag = source.tag,
                features = source.features,
                labels = source.labels,
                phrases = source.phrases,
                related = source.related
            )
        },
        forms = forms.map { WordForm(it.spelling, it.tag, it.variant, it.kind, it.features) },
        senses = senses.map { sense ->
            WordSense(sense.number, sense.definitions.map { definition ->
                WordDefinition(
                    dictionaryName = dictionaryName(definition.source, definition.locator),
                    locator = definition.locator,
                    number = definition.number,
                    text = definition.text,
                    labels = definition.labels,
                    notes = definition.notes,
                    examples = definition.examples.filter { it.text.isNotBlank() }.map {
                        DefinitionExample(it.text, it.citation)
                    },
                    reference = definition.reference?.let { listOfNotNull(it, definition.referenceNumber).joinToString(" ") }
                )
            })
        },
        synonyms = synonyms.map { group ->
            SynonymGroup(dictionaryName(group.source, group.locator), group.members.map {
                Synonym(it.spelling, it.label, it.wordId?.let(UUID::fromString))
            })
        }
    )
}
