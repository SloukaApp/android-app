package com.slouka.app.words

import java.util.UUID

sealed interface WordSearchResult {
    val word: String
    val homonym: String?
    val preview: String?
    val title: String
        get() = listOfNotNull(word, homonym).joinToString(" ")
}

data class WordSummary(
    val id: UUID,
    override val word: String,
    override val homonym: String?,
    override val preview: String?,
    val partOfSpeech: String?,
    val matches: List<WordReading>
) : WordSearchResult

data class WordReading(
    val kind: String,
    val spelling: String,
    val tag: String?,
    val features: Map<String, String>
) {
    internal fun isPlainLemma(lemma: String): Boolean =
        kind == "lemma" && spelling == lemma && tag.isNullOrBlank() && features.isEmpty()
}

data class WordTranslation(
    override val word: String,
    override val homonym: String?,
    val forms: String?,
    val meanings: List<WordMeaning>,
    val dictionaryId: String,
    val dictionaryName: String,
    val articleId: String
) : WordSearchResult {
    override val preview: String? get() = meanings.firstOrNull()?.definition

    fun cardSelection() = WordCardSelection(
        word, meanings.map { it.copy(dictionaryName = dictionaryName.takeIf(String::isNotBlank)) }
    )
}

data class WordCardSelection(val word: String, val meanings: List<WordMeaning>)
