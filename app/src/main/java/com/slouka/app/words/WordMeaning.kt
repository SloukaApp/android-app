package com.slouka.app.words

data class WordMeaning(
    val definition: String,
    val dictionaryName: String? = null,
    val examples: List<WordExample> = emptyList(),
    val id: String? = null
)
