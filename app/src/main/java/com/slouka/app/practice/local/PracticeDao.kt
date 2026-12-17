package com.slouka.app.practice.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.slouka.app.practice.PracticeFinishReason
import com.slouka.app.practice.PracticeMode

@Dao
internal interface PracticeDao {
    @Query("""
        SELECT accepted_at FROM practice_answers
        WHERE account_id = :accountId AND is_confirmed = 1 AND accepted_at IS NOT NULL
        ORDER BY julianday(accepted_at) DESC LIMIT 1
    """)
    suspend fun lastReview(accountId: String): String?

    @Query("SELECT * FROM practice_sessions WHERE account_id = :accountId AND id = :sessionId")
    suspend fun session(accountId: String, sessionId: String): PracticeSessionEntity?

    @Query("""
        SELECT * FROM practice_sessions
        WHERE account_id = :accountId AND deck_id = :deckId AND mode = :mode AND finished_at IS NULL AND finish_reason IS NULL
        ORDER BY julianday(started_at) DESC, id LIMIT 1
    """)
    suspend fun activeSession(accountId: String, deckId: String, mode: PracticeMode): PracticeSessionEntity?

    @Query("SELECT * FROM practice_session_cards WHERE account_id = :accountId AND session_id = :sessionId ORDER BY position, id")
    suspend fun cards(accountId: String, sessionId: String): List<PracticeSessionCardEntity>

    @Query("SELECT * FROM practice_answers WHERE account_id = :accountId AND session_id = :sessionId")
    suspend fun answers(accountId: String, sessionId: String): List<PracticeAnswerEntity>

    @Query("SELECT * FROM practice_answers WHERE account_id = :accountId AND session_id = :sessionId AND session_card_id = :cardId")
    suspend fun answer(accountId: String, sessionId: String, cardId: String): PracticeAnswerEntity?

    @Upsert
    suspend fun upsertSession(session: PracticeSessionEntity)

    @Upsert
    suspend fun upsertCards(cards: List<PracticeSessionCardEntity>)

    @Upsert
    suspend fun upsertAnswer(answer: PracticeAnswerEntity)

    @Query("DELETE FROM practice_session_cards WHERE account_id = :accountId AND session_id = :sessionId")
    suspend fun deleteCards(accountId: String, sessionId: String)

    @Query("DELETE FROM practice_answers WHERE account_id = :accountId AND session_id = :sessionId AND session_card_id = :cardId")
    suspend fun deleteAnswer(accountId: String, sessionId: String, cardId: String)

    @Query("UPDATE practice_session_cards SET grade = :grade WHERE account_id = :accountId AND session_id = :sessionId AND id = :cardId")
    suspend fun updateGrade(accountId: String, sessionId: String, cardId: String, grade: Int)

    @Query("""
        UPDATE practice_sessions SET finished_at = :acceptedAt, finish_reason = :reason
        WHERE account_id = :accountId AND id = :sessionId AND finished_at IS NULL AND finish_reason IS NULL
          AND NOT EXISTS (
              SELECT 1 FROM practice_session_cards
              WHERE account_id = :accountId AND session_id = :sessionId AND card_id IS NOT NULL AND grade IS NULL
          )
    """)
    suspend fun completeIfAnswered(accountId: String, sessionId: String, acceptedAt: String, reason: PracticeFinishReason)
}
