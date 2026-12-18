package com.slouka.app.ui.adaptive

internal enum class DeckCreationPlacement {
    FAB,
    HEADER,
    LIST;

    fun listIndex(deckIndex: Int): Int =
        if (this == LIST && deckIndex >= 0) deckIndex + 1 else deckIndex
}
