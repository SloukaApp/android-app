package com.slouka.app.words

data class WordSearchResult(
    val word: String,
    val homonym: String?,
    val forms: String?,
    val meanings: List<WordMeaning>,
    val dictionaryId: String,
    val dictionaryName: String,
    val articleId: String
) {
    val title: String
        get() = listOfNotNull(word, homonym).joinToString(" ")
}
