package com.slouka.app.ui.screens.deckcards

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import com.slouka.app.R
import com.slouka.app.ui.views.buttons.CreationFab
import com.slouka.app.ui.views.buttons.CreationFabShape
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.cards.wordCardAnchor

@Composable
internal fun CreateCardAction(
    listState: LazyListState,
    enabled: Boolean,
    reveal: State<Float>?,
    onClick: (WordCardAnchor?) -> Unit
) {
    val color = MaterialTheme.colorScheme.primaryContainer
    var anchor by remember { mutableStateOf<WordCardAnchor?>(null) }

    CreationFab(
        label = R.string.word_card_editor_add,
        listState = listState,
        enabled = enabled,
        reveal = reveal,
        onClick = { onClick(anchor) },
        modifier = Modifier.onGloballyPositioned { anchor = it.wordCardAnchor(color, CreationFabShape) }
    )
}
