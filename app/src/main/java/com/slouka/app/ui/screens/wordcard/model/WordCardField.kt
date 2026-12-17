package com.slouka.app.ui.screens.wordcard.model

internal sealed interface WordCardField {
    data object Word : WordCardField
    data class Definition(val meaning: Int) : WordCardField
    data class Dictionary(val meaning: Int) : WordCardField
    data class Example(val meaning: Int, val example: Int) : WordCardField
    data object Note : WordCardField
}
