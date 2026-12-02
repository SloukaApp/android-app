package com.slouka.app.decks.local

import androidx.room.withTransaction
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckCardDetails
import com.slouka.app.words.WordExample
import com.slouka.app.words.WordMeaning
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal class DecksLocalDataSource @Inject constructor(private val database: DecksDatabase) {
    val dao = this.database.decksDao()

    fun observeDecks(accountId: String) = this.dao.observeDecks(accountId).map { decks ->
        decks.map { Deck(it.id, it.name, it.visibility, DeckCardCounts(it.totalCards, it.newCards, it.dueCards)) }
    }.distinctUntilChanged()

    fun observeCards(accountId: String, deckId: String) = this.dao.observeCards(accountId, deckId).map { cards ->
        cards.map { it.toCard() }
    }.distinctUntilChanged()

    fun observeCardDetails(accountId: String, deckId: String, cardId: String) =
        this.database.invalidationTracker.createFlow("cards", "card_meanings", "card_examples").map {
            this.database.withTransaction {
                val card = dao.cardDetails(accountId, deckId, cardId) ?: return@withTransaction null
                val examplesByMeaning = dao.cardExamples(accountId, cardId).groupBy(CardExampleEntity::meaningId)
                val meanings = dao.cardMeanings(accountId, cardId).map { meaning ->
                    val examples = examplesByMeaning[meaning.id].orEmpty().map { WordExample(it.text, it.id) }
                    WordMeaning(meaning.definition, meaning.dictionaryName, examples, meaning.id)
                }
                DeckCardDetails(card.toCard(), meanings, card.note)
            }
        }.distinctUntilChanged()

    suspend fun saveDecks(accountId: String, decks: List<Deck>, offset: Long?, complete: Boolean = false) {
        this.database.withTransaction {
            dao.upsertDecks(decks.mapIndexed { index, deck ->
                DeckEntity(
                    accountId, deck.id, deck.name, deck.visibility, deck.cardCounts.total, deck.cardCounts.new,
                    deck.cardCounts.due, offset?.plus(index) ?: dao.deckPosition(accountId, deck.id)
                )
            })
            if (complete) {
                val received = decks.mapTo(hashSetOf()) { it.id }
                dao.deckIds(accountId).filterNot(received::contains).chunked(500).forEach { dao.deleteDecks(accountId, it) }
            }
        }
    }

    suspend fun saveCards(accountId: String, deckId: String, cards: List<DeckCard>, offset: Long, complete: Boolean) {
        this.database.withTransaction {
            dao.upsertCardSummaries(cards.mapIndexed { index, card ->
                CardSummary(
                    accountId, card.id, deckId, card.word, card.isNew, card.easeFactor, card.interval,
                    card.repetitions, card.nextReviewAt, card.learnedAt, offset + index
                )
            })
            if (complete) {
                val received = cards.mapTo(hashSetOf()) { it.id }
                dao.cardIds(accountId, deckId).filterNot(received::contains).chunked(500).forEach {
                    dao.deleteCards(accountId, deckId, it)
                }
            }
        }
    }

    suspend fun saveCardDetails(accountId: String, deckId: String, details: DeckCardDetails) {
        this.database.withTransaction {
            val card = details.card
            dao.upsertCard(
                CardEntity(
                    accountId, card.id, deckId, card.word, card.isNew, card.easeFactor, card.interval,
                    card.repetitions, card.nextReviewAt, card.learnedAt, dao.cardPosition(accountId, deckId, card.id),
                    details.note, System.currentTimeMillis()
                )
            )
            dao.deleteMeanings(accountId, card.id)
            dao.insertMeanings(details.meanings.mapIndexed { index, meaning ->
                CardMeaningEntity(accountId, checkNotNull(meaning.id), card.id, meaning.definition, meaning.dictionaryName, index)
            })
            dao.insertExamples(details.meanings.flatMap { meaning ->
                meaning.examples.mapIndexed { index, example ->
                    CardExampleEntity(accountId, checkNotNull(example.id), checkNotNull(meaning.id), example.text, index)
                }
            })
        }
    }

    suspend fun deleteDeck(accountId: String, deckId: String): Long? = this.database.withTransaction {
        val position = dao.deckPosition(accountId, deckId)
        dao.deleteDecks(accountId, listOf(deckId))
        if (position != null) dao.shiftDecksAfter(accountId, position)
        position
    }

    suspend fun deleteCard(accountId: String, deckId: String, cardId: String): Long? = this.database.withTransaction {
        val position = dao.cardPosition(accountId, deckId, cardId)
        dao.deleteCards(accountId, deckId, listOf(cardId))
        if (position != null) dao.shiftCardsAfter(accountId, deckId, position)
        position
    }

    private fun CardEntity.toCard() = DeckCard(
        this.id, this.word, this.isNew, this.easeFactor, this.interval, this.repetitions, this.nextReviewAt, this.learnedAt
    )
}
