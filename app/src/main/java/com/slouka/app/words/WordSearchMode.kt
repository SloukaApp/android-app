package com.slouka.app.words

enum class WordSearchMode {
    DICTIONARY,
    TRANSLATION;

    val firstRequest: WordSearchRequest
        get() = when (this) {
            DICTIONARY -> WordSearchRequest.Words()
            TRANSLATION -> WordSearchRequest.Translation()
        }
}
