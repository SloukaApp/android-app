package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.layout.onGloballyPositioned
import com.slouka.app.R
import com.slouka.app.ui.screens.home.model.DeckEditorViewState
import com.slouka.app.ui.screens.home.model.DecksViewEvent
import com.slouka.app.ui.views.buttons.CreationFab
import com.slouka.app.ui.views.buttons.CreationFabShape

@Composable
internal fun CreateDeckAction(
    editor: DeckEditorViewState?,
    listState: LazyListState,
    enabled: Boolean,
    onEvent: (DecksViewEvent) -> Unit
) {
    val draft = editor?.takeUnless { it.isEditing }
    var buttonBounds by remember { mutableStateOf<Rect?>(null) }

    CreationFab(
        label = R.string.decks_add,
        listState = listState,
        enabled = enabled,
        onClick = { onEvent(DecksViewEvent.OpenCreation) },
        modifier = Modifier.onGloballyPositioned { coordinates ->
            val origin = coordinates.localToScreen(Offset.Zero)
            if (origin.isSpecified && coordinates.size.width > 0 && coordinates.size.height > 0) {
                buttonBounds = Rect(origin, Size(coordinates.size.width.toFloat(), coordinates.size.height.toFloat()))
            }
        }
    )

    if (draft != null) {
        DeckEditorDialog(draft, buttonBounds, CreationFabShape, onEvent)
    }
}
