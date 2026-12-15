package com.slouka.app.practice.local

import androidx.room.withTransaction
import com.slouka.app.decks.local.DecksDatabase
import com.slouka.app.practice.PracticeCardContent
import com.slouka.app.practice.PracticeFinishReason
import com.slouka.app.practice.PracticeMode
import com.slouka.app.practice.PracticeSession
import com.slouka.app.practice.PracticeSessionCard
import com.slouka.app.practice.ReviewGrade
import com.slouka.app.practice.ReviewSchedule
import javax.inject.Inject
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

internal class PracticeLocalDataSource @Inject constructor(private val database: DecksDatabase) {
    private val dao = this.database.practiceDao()

    fun observeSession(accountId: String, sessionId: String) = this.observe { dao.session(accountId, sessionId) }

    fun observeActiveSession(accountId: String, deckId: String, mode: PracticeMode) =
        this.observe { dao.activeSession(accountId, deckId, mode) }

    suspend fun getSession(accountId: String, sessionId: String): PracticeSession? = this.database.withTransaction {
        dao.session(accountId, sessionId)?.let { readSession(it) }
    }

    suspend fun getAnswer(accountId: String, sessionId: String, sessionCardId: String): PracticeAnswerEntity? =
        this.dao.answer(accountId, sessionId, sessionCardId)

    suspend fun saveAnswer(answer: PracticeAnswerEntity) = this.dao.upsertAnswer(answer)

    suspend fun saveSession(accountId: String, session: PracticeSession): PracticeSession = this.database.withTransaction {
        val oldCards = dao.cards(accountId, session.id).associateBy(PracticeSessionCardEntity::id)
        val answers = dao.answers(accountId, session.id).associateBy(PracticeAnswerEntity::sessionCardId)
        val saved = PracticeSessionEntity(
            accountId, session.id, session.deckId, session.mode, session.startedAt, session.finishedAt,
            session.finishReason, session.answered, session.successful
        )
        dao.upsertSession(saved)
        dao.deleteCards(accountId, session.id)
        dao.upsertCards(session.cards.map { card ->
            val previous = oldCards[card.id]?.takeIf { card.cardId != null && it.cardId == card.cardId }
            val confirmedGrade = answers[card.id]?.takeIf { it.isConfirmed }?.grade
            PracticeSessionCardEntity(
                accountId, session.id, card.id, card.originalCardId, card.cardId, card.position,
                card.grade?.value ?: confirmedGrade, card.content?.word ?: previous?.word,
                card.content?.let { Json.encodeToString(it.definitions) } ?: previous?.definitionsJson
            )
        })
        val currentCards = session.cards.associateBy(PracticeSessionCard::id)
        if (answers.values.any { !it.isConfirmed && currentCards[it.sessionCardId]?.grade != null }) {
            database.statsDao().invalidateAfterReview(accountId)
        }
        for (answer in answers.values.filterNot(PracticeAnswerEntity::isConfirmed)) {
            val card = currentCards[answer.sessionCardId]
            val grade = card?.grade?.value
            when {
                grade == answer.grade -> dao.upsertAnswer(answer.copy(isConfirmed = true))
                grade != null || card?.cardId == null || (session.isFinished && session.finishReason != PracticeFinishReason.INTERRUPTED) ->
                    dao.deleteAnswer(accountId, session.id, answer.sessionCardId)
            }
        }
        readSession(saved)
    }

    suspend fun confirmAnswer(
        answer: PracticeAnswerEntity,
        acceptedAt: String,
        deckId: String?,
        cardId: String,
        schedule: ReviewSchedule
    ) = this.database.withTransaction {
        dao.upsertAnswer(answer.copy(isConfirmed = true, acceptedAt = acceptedAt))
        database.statsDao().invalidateAfterReview(answer.accountId)
        dao.updateGrade(answer.accountId, answer.sessionId, answer.sessionCardId, answer.grade)
        dao.completeIfAnswered(answer.accountId, answer.sessionId, acceptedAt, PracticeFinishReason.COMPLETED)
        if (deckId != null) updateSchedule(answer.accountId, deckId, cardId, schedule)
    }

    suspend fun updateSchedule(accountId: String, deckId: String, cardId: String, schedule: ReviewSchedule) {
        this.database.decksDao().updateReview(
            accountId, deckId, cardId, schedule.easeFactor, schedule.interval,
            schedule.repetitions, schedule.isNew, schedule.nextReviewAt, schedule.learnedAt
        )
    }

    private fun observe(read: suspend () -> PracticeSessionEntity?) =
        this.database.invalidationTracker.createFlow("practice_sessions", "practice_session_cards", "practice_answers").map {
            this.database.withTransaction { read()?.let { readSession(it) } }
        }.distinctUntilChanged()

    private suspend fun readSession(session: PracticeSessionEntity): PracticeSession {
        val pending = this.dao.answers(session.accountId, session.id)
            .filterNot(PracticeAnswerEntity::isConfirmed).associateBy(PracticeAnswerEntity::sessionCardId)
        val cards = this.dao.cards(session.accountId, session.id).map { card ->
            val content = card.word?.let { word ->
                PracticeCardContent(word, card.definitionsJson?.let { Json.decodeFromString<List<String>>(it) }.orEmpty())
            }
            PracticeSessionCard(
                card.id, card.originalCardId, card.cardId, card.position, card.grade?.let(ReviewGrade::fromValue),
                content, pending[card.id]?.grade?.let(ReviewGrade::fromValue)
            )
        }
        return PracticeSession(
            session.id, session.deckId, session.mode, session.startedAt, session.finishedAt, session.finishReason,
            cards, maxOf(session.answered, cards.count { it.grade != null }),
            maxOf(session.successful, cards.count { it.grade?.isSuccessful == true })
        )
    }
}
