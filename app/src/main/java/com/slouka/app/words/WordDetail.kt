package com.slouka.app.words

import java.util.UUID

data class WordDetail(
    val id: UUID,
    val word: String,
    val homonym: String?,
    val partOfSpeech: String?,
    val spellings: List<String>,
    val sources: List<WordArticle>,
    val forms: List<WordForm>,
    val senses: List<WordSense>,
    val synonyms: List<SynonymGroup>
) {
    val title: String get() = listOfNotNull(word, homonym).joinToString(" ")

    fun cardSelection(excluded: Set<WordDefinition>): WordCardSelection? {
        val definitions = senses.flatMap { it.definitions }.filter { it.text.isNotBlank() }
        val meanings = definitions.filterNot { it in excluded }.map { definition ->
            WordMeaning(
                definition = definition.text,
                dictionaryName = definition.dictionaryName,
                examples = definition.examples.map { example ->
                    WordExample(listOfNotNull(example.text, example.citation?.takeIf(String::isNotBlank)).joinToString(" "))
                }
            )
        }
        // A morphology-only entry can still start a manual card.
        if (definitions.isNotEmpty() && meanings.isEmpty()) return null
        return WordCardSelection(word, meanings)
    }
}

data class WordArticle(
    val name: String,
    val version: String,
    val title: String,
    val grammar: String?,
    val partOfSpeech: String?,
    val tag: String?,
    val features: Map<String, String>,
    val labels: List<String>,
    val phrases: List<String>,
    val related: List<String>
)

data class WordForm(
    val spelling: String,
    val tag: String,
    val variant: String,
    val kind: String?,
    val features: Map<String, String>
)

data class WordSense(val number: Int, val definitions: List<WordDefinition>)

data class WordDefinition(
    val dictionaryName: String,
    val locator: String,
    val number: String?,
    val text: String,
    val labels: List<String>,
    val notes: List<String>,
    val examples: List<DefinitionExample>,
    val reference: String?
)

data class DefinitionExample(val text: String, val citation: String?)

data class SynonymGroup(val dictionaryName: String, val members: List<Synonym>)

data class Synonym(val spelling: String, val label: String?, val wordId: UUID?)
