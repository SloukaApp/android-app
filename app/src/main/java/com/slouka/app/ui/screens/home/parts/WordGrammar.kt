package com.slouka.app.ui.screens.home.parts

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.slouka.app.R
import com.slouka.app.words.WordReading

@Composable
internal fun partOfSpeech(code: String?): String? = when (code?.uppercase()) {
    "NOUN" -> stringResource(R.string.grammar_noun)
    "ADJ" -> stringResource(R.string.grammar_adj)
    "VERB" -> stringResource(R.string.grammar_verb)
    "NUM" -> stringResource(R.string.grammar_num)
    "PRON" -> stringResource(R.string.grammar_pron)
    "ADV" -> stringResource(R.string.grammar_adv)
    "CCONJ", "SCONJ", "CONJ" -> stringResource(R.string.grammar_conj)
    "ADP" -> stringResource(R.string.grammar_adp)
    "PART" -> stringResource(R.string.grammar_part)
    "INTJ" -> stringResource(R.string.grammar_intj)
    null, "X" -> null
    else -> code
}

@Composable
internal fun readingText(reading: WordReading): String {
    val kind = when (reading.kind) {
        "form" -> R.string.home_search_form
        "variant" -> R.string.home_search_variant
        "synonym" -> R.string.home_search_synonym
        else -> R.string.home_search_lemma
    }
    return listOfNotNull(stringResource(kind), reading.spelling, grammarText(reading.features, reading.tag))
        .joinToString(" · ")
}

private val readingFeatures = listOf(
    "case", "number", "gender", "person", "tense", "aspect", "mood", "verb_form", "voice", "degree", "animacy"
)

@Composable
internal fun grammarText(features: Map<String, String>, tag: String?): String? {
    val labels = readingFeatures.mapNotNull { key ->
        val value = features[key] ?: return@mapNotNull null
        when (value) {
            "nominative" -> stringResource(R.string.grammar_nominative)
            "genitive" -> stringResource(R.string.grammar_genitive)
            "dative" -> stringResource(R.string.grammar_dative)
            "accusative" -> stringResource(R.string.grammar_accusative)
            "instrumental" -> stringResource(R.string.grammar_instrumental)
            "locative" -> stringResource(R.string.grammar_locative)
            "vocative" -> stringResource(R.string.grammar_vocative)
            "singular" -> stringResource(R.string.grammar_singular)
            "plural" -> stringResource(R.string.grammar_plural)
            "masculine" -> stringResource(R.string.grammar_masculine)
            "feminine" -> stringResource(R.string.grammar_feminine)
            "neuter" -> stringResource(R.string.grammar_neuter)
            "common" -> stringResource(R.string.grammar_common)
            "animate" -> stringResource(R.string.grammar_animate)
            "inanimate" -> stringResource(R.string.grammar_inanimate)
            "perfective" -> stringResource(R.string.grammar_perfective)
            "imperfective" -> stringResource(R.string.grammar_imperfective)
            "present" -> stringResource(R.string.grammar_present)
            "past" -> stringResource(R.string.grammar_past)
            "future" -> stringResource(R.string.grammar_future)
            "pluperfect" -> stringResource(R.string.grammar_pluperfect)
            "first" -> stringResource(R.string.grammar_first)
            "second" -> stringResource(R.string.grammar_second)
            "third" -> stringResource(R.string.grammar_third)
            "impersonal" -> stringResource(R.string.grammar_impersonal)
            "infinitive" -> stringResource(R.string.grammar_infinitive)
            "converb" -> stringResource(R.string.grammar_converb)
            "imperative" -> stringResource(R.string.grammar_imperative)
            "positive" -> stringResource(R.string.grammar_positive)
            "comparative" -> stringResource(R.string.grammar_comparative)
            "superlative" -> stringResource(R.string.grammar_superlative)
            "active" -> stringResource(R.string.grammar_active)
            "passive" -> stringResource(R.string.grammar_passive)
            else -> value
        }
    }
    return (labels + listOfNotNull(tag?.takeIf(String::isNotBlank))).joinToString(" · ").ifBlank { null }
}
