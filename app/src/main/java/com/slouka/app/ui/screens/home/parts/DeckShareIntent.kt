package com.slouka.app.ui.screens.home.parts

import android.content.Intent
import com.slouka.app.ui.navigation.SharedDeckLink

internal fun deckShareIntent(deckId: String, deckName: String): Intent {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_TEXT, SharedDeckLink.url(deckId))
        .putExtra(Intent.EXTRA_TITLE, deckName)
    return Intent.createChooser(send, null)
}
