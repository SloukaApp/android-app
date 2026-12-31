package com.slouka.app.ui.screens.home.parts

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.slouka.app.R
import com.slouka.app.ui.screens.home.model.HomeViewEvent
import com.slouka.app.ui.screens.home.model.WordDetailViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.words.DefinitionExample
import com.slouka.app.words.Synonym
import com.slouka.app.words.SynonymGroup
import com.slouka.app.words.WordCardSelection
import com.slouka.app.words.WordDefinition
import com.slouka.app.words.WordDetail
import com.slouka.app.words.WordSense
import com.slouka.app.words.WordSummary
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WordSearchCardTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun onlyLoadedDefinitionsCanBeSelectedAndOnlyResolvedSynonymsOpen() {
        val summary = WordSummary(UUID.randomUUID(), "саба́ка", null, "Кароткае апісанне", "NOUN", emptyList())
        val first = WordDefinition("А", "1", null, "Першае", emptyList(), emptyList(), emptyList(), null)
        val second = first.copy(dictionaryName = "Б", text = "Другое", examples = listOf(DefinitionExample("Прыклад", null)))
        val linked = UUID.randomUUID()
        val word = WordDetail(
            summary.id, summary.word, null, "NOUN", emptyList(), emptyList(), emptyList(),
            senses = listOf(WordSense(1, listOf(first, second))),
            synonyms = listOf(SynonymGroup("Слоўнік", listOf(Synonym("пёс", null, linked), Synonym("гаўкала", null, null))))
        )
        val detail = mutableStateOf(WordDetailViewState(summary.id, summary.title))
        var opened: HomeViewEvent.OpenWord? = null
        var selection: WordCardSelection? = null
        val add = InstrumentationRegistry.getInstrumentation().targetContext.getString(R.string.home_search_add_word)
        compose.setContent {
            SloukaTheme {
                WordSearchCard(
                    result = summary,
                    maxHeight = 480.dp,
                    detail = detail.value,
                    onAdd = { card, _ -> selection = card },
                    onOpenWord = { opened = it }
                )
            }
        }
        compose.onNodeWithContentDescription(add).assertIsNotEnabled()
        compose.runOnIdle { detail.value = detail.value.copy(word = word) }
        compose.onNodeWithText("Першае").performScrollTo().performClick()
        compose.onNodeWithContentDescription(add).performClick()
        compose.runOnIdle { assertEquals(word.cardSelection(setOf(first)), selection) }
        compose.onNodeWithText("гаўкала").assertHasNoClickAction()
        compose.onNodeWithText("пёс").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(HomeViewEvent.OpenWord(linked, "пёс"), opened) }
    }
}
