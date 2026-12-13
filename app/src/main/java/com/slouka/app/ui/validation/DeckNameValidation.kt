package com.slouka.app.ui.validation

import androidx.annotation.StringRes
import com.slouka.app.R

private const val MaxDeckNameLength = 100

@StringRes
internal fun deckNameError(name: String): Int? = when {
    name.isEmpty() -> R.string.decks_name_required
    Character.codePointCount(name, 0, name.length) > MaxDeckNameLength -> R.string.decks_name_too_long
    '\u0000' in name -> R.string.decks_name_invalid
    else -> null
}
