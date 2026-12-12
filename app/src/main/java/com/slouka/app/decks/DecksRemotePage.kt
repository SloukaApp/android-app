package com.slouka.app.decks

internal data class DecksRemotePage<T>(
    val items: List<T>,
    val total: Long,
    val offset: Long,
    val complete: Boolean = false,
    val coherent: Boolean = true
)
