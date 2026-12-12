package com.slouka.app.ui.screens.home.parts

import android.content.Intent
import androidx.core.content.IntentCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DeckShareIntentTest {
    @Test
    fun chooserSendsTheShareUrlAsText() {
        val id = "713c7ad3-ce5e-4c8c-8cd0-150ed89a568a"
        val chooser = deckShareIntent(id, "Everyday words")
        val send = checkNotNull(IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java))

        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals("text/plain", send.type)
        assertEquals("Everyday words", send.getStringExtra(Intent.EXTRA_TITLE))
        assertEquals(
            "https://api.slouka.csmmark.me/api/v1/decks/$id/shared",
            send.getStringExtra(Intent.EXTRA_TEXT)
        )
    }
}
