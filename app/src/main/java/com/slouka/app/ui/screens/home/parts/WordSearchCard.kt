package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.slouka.app.R
import com.slouka.app.ui.screens.home.model.HomeViewEvent
import com.slouka.app.ui.screens.home.model.WordDetailViewState
import com.slouka.app.ui.views.cards.WordCard
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.cards.wordCardAnchor
import com.slouka.app.words.WordCardSelection
import com.slouka.app.words.WordDefinition
import com.slouka.app.words.WordSearchResult
import com.slouka.app.words.WordSummary
import com.slouka.app.words.WordTranslation

@Composable
internal fun WordSearchCard(
    result: WordSearchResult,
    maxHeight: Dp,
    onAdd: ((WordCardSelection, WordCardAnchor?) -> Unit)?,
    modifier: Modifier = Modifier,
    detail: WordDetailViewState? = null,
    onOpenWord: (HomeViewEvent.OpenWord) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val container = lerp(colors.surfaceContainerHigh, colors.onSurface, 0.16f)
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val summary = result as? WordSummary
    val translation = result as? WordTranslation
    val linked = summary != null && detail != null && summary.id != detail.id
    val word = detail?.word
    var excluded by remember(detail?.id) { mutableStateOf(emptySet<WordDefinition>()) }
    val card = remember(word, translation, excluded) {
        word?.cardSelection(excluded) ?: translation?.cardSelection()
    }

    Box(modifier) {
        key(detail?.id) {
            WordCard(
                title = word?.title ?: detail?.title ?: result.title,
                meanings = translation?.meanings.orEmpty(),
                maxHeight = maxHeight,
                modifier = Modifier.onGloballyPositioned { coordinates = it },
                forms = translation?.forms ?: partOfSpeech(word?.partOfSpeech ?: summary?.takeUnless { linked }?.partOfSpeech),
                source = translation?.dictionaryName,
                containerColor = container,
                footer = if (summary == null) null else {
                    {
                        DictionaryContent(
                            summary = summary.takeUnless { linked },
                            detail = detail,
                            excluded = excluded,
                            onToggle = { excluded = if (it in excluded) excluded - it else excluded + it },
                            onOpenWord = onOpenWord
                        )
                    }
                }
            ) {
                if (linked) {
                    IconButton(onClick = { onOpenWord(HomeViewEvent.OpenWord(summary.id, summary.title)) }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                    }
                }
                FilledTonalIconButton(
                    onClick = {
                        if (card != null) onAdd?.invoke(card, coordinates?.wordCardAnchor(container))
                    },
                    enabled = onAdd != null && card != null,
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = colors.primaryContainer,
                        contentColor = colors.onPrimaryContainer
                    )
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.home_search_add_word))
                }
            }
        }
    }
}
