package com.slouka.app.decks.local

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckCardDetails
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.words.WordExample
import com.slouka.app.words.WordMeaning
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DecksLocalDataSourceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val deck = Deck("deck", "Test deck", DeckVisibility.PRIVATE, DeckCardCounts(2, 2, 0))
    private val details = DeckCardDetails(
        DeckCard("card", "слова", isNew = true),
        listOf(WordMeaning("Значэнне", "Слоўнік", listOf(WordExample("Прыклад", "example")), "meaning")),
        "Private note"
    )

    @Test
    fun partialPagePreservesUnlistedCardsAndCachedDetailsAfterReopen() = runBlocking<Unit> {
        val name = "decks-test-${UUID.randomUUID()}.db"
        val olderCard = DeckCard("older_card", "іншае", isNew = false)
        val updated = details.card.copy(isNew = false, repetitions = 2)
        try {
            Room.databaseBuilder(context, DecksDatabase::class.java, name).build().useDatabase { database ->
                val local = DecksLocalDataSource(database)
                local.saveDecks("owner", listOf(deck), 0L)
                local.saveCards("owner", deck.id, listOf(details.card, olderCard), 0L, complete = true)
                local.saveCardDetails("owner", deck.id, details)
                local.saveCards("owner", deck.id, listOf(updated), 0L, complete = false)
            }
            Room.databaseBuilder(context, DecksDatabase::class.java, name).build().useDatabase { database ->
                val local = DecksLocalDataSource(database)
                assertEquals(listOf(deck), local.observeDecks("owner").first())
                assertEquals(listOf(updated, olderCard), local.observeCards("owner", deck.id).first())
                assertEquals(details.copy(card = updated), local.observeCardDetails("owner", deck.id, updated.id).first())
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun completeRefreshCascadesForOnlyTheMatchedAccount() = runBlocking<Unit> {
        Room.inMemoryDatabaseBuilder(context, DecksDatabase::class.java).build().useDatabase { database ->
            val local = DecksLocalDataSource(database)
            local.saveDecks("first", listOf(deck), 0L)
            local.saveDecks("second", listOf(deck), 0L)
            local.saveCardDetails("first", deck.id, details)
            val secondDetails = details.copy(note = "Other account")
            local.saveCardDetails("second", deck.id, secondDetails)

            local.saveDecks("first", emptyList(), 0L, complete = true)

            assertEquals(emptyList<Deck>(), local.observeDecks("first").first())
            assertNull(local.observeCardDetails("first", deck.id, details.card.id).first())
            assertEquals(emptyList<CardMeaningEntity>(), local.dao.cardMeanings("first", details.card.id))
            assertEquals(secondDetails, local.observeCardDetails("second", deck.id, details.card.id).first())
        }
    }

    private suspend fun DecksDatabase.useDatabase(test: suspend (DecksDatabase) -> Unit) {
        try {
            test(this)
        } finally {
            this.close()
        }
    }
}
