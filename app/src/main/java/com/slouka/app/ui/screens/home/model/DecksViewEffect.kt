package com.slouka.app.ui.screens.home.model

internal sealed interface DecksViewEffect {
    data class DeckDeleted(val id: String) : DecksViewEffect
}
