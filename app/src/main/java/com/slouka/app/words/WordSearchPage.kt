package com.slouka.app.words

data class WordSearchPage(
    val results: List<WordSearchResult>,
    val totalArticles: Int?,
    val suggestions: List<String>
)
