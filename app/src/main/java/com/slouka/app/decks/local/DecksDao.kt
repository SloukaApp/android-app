package com.slouka.app.decks.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.slouka.app.decks.DeckVisibility
import kotlinx.coroutines.flow.Flow

@Dao
internal interface DecksDao {
    @Query("SELECT * FROM decks WHERE account_id = :accountId ORDER BY position IS NULL, position, id")
    fun observeDecks(accountId: String): Flow<List<DeckEntity>>

    @Query("SELECT * FROM cards WHERE account_id = :accountId AND deck_id = :deckId ORDER BY position IS NULL, position, id")
    fun observeCards(accountId: String, deckId: String): Flow<List<CardEntity>>

    @Query("SELECT EXISTS(SELECT 1 FROM decks WHERE account_id = :accountId AND id = :id)")
    suspend fun hasDeck(accountId: String, id: String): Boolean

    @Query("SELECT COUNT(*) FROM decks WHERE account_id = :accountId")
    suspend fun deckCount(accountId: String): Int

    @Query("SELECT COUNT(*) FROM cards WHERE account_id = :accountId")
    suspend fun cachedCardCount(accountId: String): Int

    @Query("SELECT COUNT(*) FROM cards WHERE account_id = :accountId AND deck_id = :deckId")
    suspend fun cardCount(accountId: String, deckId: String): Int

    @Query("SELECT id FROM decks WHERE account_id = :accountId")
    suspend fun deckIds(accountId: String): List<String>

    @Query("SELECT id FROM cards WHERE account_id = :accountId AND deck_id = :deckId")
    suspend fun cardIds(accountId: String, deckId: String): List<String>

    @Query("SELECT position FROM decks WHERE account_id = :accountId AND id = :id")
    suspend fun deckPosition(accountId: String, id: String): Long?

    @Query("SELECT position FROM cards WHERE account_id = :accountId AND deck_id = :deckId AND id = :id")
    suspend fun cardPosition(accountId: String, deckId: String, id: String): Long?

    @Query("SELECT * FROM cards WHERE account_id = :accountId AND deck_id = :deckId AND id = :id AND details_fetched_at IS NOT NULL")
    suspend fun cardDetails(accountId: String, deckId: String, id: String): CardEntity?

    @Query("SELECT * FROM card_meanings WHERE account_id = :accountId AND card_id = :cardId ORDER BY position")
    suspend fun cardMeanings(accountId: String, cardId: String): List<CardMeaningEntity>

    @Query("""
        SELECT card_examples.* FROM card_examples
        JOIN card_meanings ON card_meanings.account_id = card_examples.account_id AND card_meanings.id = card_examples.meaning_id
        WHERE card_meanings.account_id = :accountId AND card_meanings.card_id = :cardId
        ORDER BY card_examples.position
    """)
    suspend fun cardExamples(accountId: String, cardId: String): List<CardExampleEntity>

    @Upsert
    suspend fun upsertDecks(decks: List<DeckEntity>)

    @Upsert(entity = CardEntity::class)
    suspend fun upsertCardSummaries(cards: List<CardSummary>)

    @Upsert
    suspend fun upsertCard(card: CardEntity)

    @Insert
    suspend fun insertMeanings(meanings: List<CardMeaningEntity>)

    @Insert
    suspend fun insertExamples(examples: List<CardExampleEntity>)

    @Query("UPDATE decks SET name = :name, visibility = :visibility WHERE account_id = :accountId AND id = :id")
    suspend fun updateDeck(accountId: String, id: String, name: String, visibility: DeckVisibility)

    @Query("UPDATE cards SET note = :note WHERE account_id = :accountId AND deck_id = :deckId AND id = :id")
    suspend fun updateNote(accountId: String, deckId: String, id: String, note: String?)

    @Query("""
        UPDATE cards SET ease_factor = :easeFactor, interval = :interval, repetitions = :repetitions,
            is_new = :isNew, next_review_at = :nextReviewAt, learned_at = :learnedAt
        WHERE account_id = :accountId AND deck_id = :deckId AND id = :id
    """)
    suspend fun updateReview(
        accountId: String,
        deckId: String,
        id: String,
        easeFactor: String,
        interval: Int,
        repetitions: Int,
        isNew: Boolean,
        nextReviewAt: String?,
        learnedAt: String?
    )

    @Query("UPDATE card_meanings SET definition = :definition WHERE account_id = :accountId AND card_id = :cardId AND id = :id")
    suspend fun updateMeaning(accountId: String, cardId: String, id: String, definition: String)

    @Query("UPDATE card_examples SET text = :text WHERE account_id = :accountId AND meaning_id = :meaningId AND id = :id")
    suspend fun updateExample(accountId: String, meaningId: String, id: String, text: String)

    @Query("DELETE FROM decks WHERE account_id = :accountId AND id IN (:ids)")
    suspend fun deleteDecks(accountId: String, ids: List<String>)

    @Query("DELETE FROM cards WHERE account_id = :accountId AND deck_id = :deckId AND id IN (:ids)")
    suspend fun deleteCards(accountId: String, deckId: String, ids: List<String>)

    @Query("DELETE FROM card_meanings WHERE account_id = :accountId AND card_id = :cardId")
    suspend fun deleteMeanings(accountId: String, cardId: String)

    @Query("DELETE FROM card_examples WHERE account_id = :accountId AND meaning_id = :meaningId AND id = :id")
    suspend fun deleteExample(accountId: String, meaningId: String, id: String)

    @Query("UPDATE decks SET position = position - 1 WHERE account_id = :accountId AND position > :position")
    suspend fun shiftDecksAfter(accountId: String, position: Long)

    @Query("UPDATE cards SET position = position - 1 WHERE account_id = :accountId AND deck_id = :deckId AND position > :position")
    suspend fun shiftCardsAfter(accountId: String, deckId: String, position: Long)
}
