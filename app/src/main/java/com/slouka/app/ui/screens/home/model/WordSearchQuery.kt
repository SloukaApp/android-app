package com.slouka.app.ui.screens.home.model

private const val MaxSearchLength = 200

internal fun isValidSearchQuery(value: String, length: Int): Boolean =
    length <= MaxSearchLength && value.none { it.code < 32 || it.code == 127 }

internal fun List<String>.forQuery(term: String): List<String> =
    this.map { it.trim() }.filter {
        it.isNotEmpty() && !it.equals(term, ignoreCase = true) &&
            isValidSearchQuery(it, Character.codePointCount(it, 0, it.length))
    }.distinctBy { it.lowercase() }
