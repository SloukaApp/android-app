package com.slouka.app.words

sealed interface WordSearchRequest {
    data class Words(val offset: Int = 0, val limit: Int = 20) : WordSearchRequest
    data class Translation(val page: Int = 1) : WordSearchRequest
}

data class WordSearchPage(
    val results: List<WordSearchResult>,
    val totalArticles: Int?,
    val suggestions: List<String>,
    val nextRequest: WordSearchRequest?
)
