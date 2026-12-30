package com.slouka.app.network.api.responses

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class WordDetailResponse(
    val id: String,
    val lemma: String,
    val homonym: String?,
    @SerialName("part_of_speech") val partOfSpeech: String?,
    val sources: List<WordArticleResponse>,
    val spellings: List<String>,
    val forms: List<WordFormResponse>,
    val senses: List<WordSenseResponse>,
    val synonyms: List<SynonymGroupResponse>
)

@Serializable
internal data class WordArticleResponse(
    val source: String,
    val version: String,
    val attribution: String,
    val locator: String,
    val lemma: String,
    val homonym: String?,
    val grammar: String?,
    @SerialName("part_of_speech") val partOfSpeech: String?,
    val tag: String?,
    val features: Map<String, String>,
    val labels: List<String>,
    val phrases: List<String>,
    val related: List<String>
)

@Serializable
internal data class WordFormResponse(
    val spelling: String,
    val tag: String,
    val variant: String,
    val kind: String?,
    val features: Map<String, String>,
    val locator: String
)

@Serializable
internal data class WordSenseResponse(
    val number: Int,
    val definitions: List<WordDefinitionResponse>
)

@Serializable
internal data class SynonymGroupResponse(
    val source: String,
    val locator: String,
    val members: List<SynonymResponse>
)

@Serializable
internal data class SynonymResponse(
    val spelling: String,
    val label: String?,
    @SerialName("word_id") val wordId: String?
)
