package com.slouka.app.practice

import com.slouka.app.account.session.AccountDataRequests
import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.DecksApi
import com.slouka.app.network.api.PracticeApi
import com.slouka.app.network.api.requests.PracticeAnswerRequest
import com.slouka.app.network.api.requests.StartPracticeSessionRequest
import com.slouka.app.network.api.responses.PracticeSessionResponse
import com.slouka.app.practice.local.PracticeAnswerEntity
import com.slouka.app.practice.local.PracticeLocalDataSource
import java.io.IOException
import java.net.HttpURLConnection.HTTP_CONFLICT
import java.net.HttpURLConnection.HTTP_NO_CONTENT
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Instant
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException

@Singleton
internal class PracticeRepository @Inject constructor(
    private val api: PracticeApi,
    private val decksApi: DecksApi,
    private val requests: AccountDataRequests,
    private val local: PracticeLocalDataSource
) {
    fun observeSession(sessionId: String): Flow<PracticeSession?> =
        this.requests.observe(null) { accountId -> this.local.observeSession(accountId, sessionId) }

    fun observeActiveSession(deckId: String, mode: PracticeMode): Flow<PracticeSession?> =
        this.requests.observe(null) { accountId -> this.local.observeActiveSession(accountId, deckId, mode) }

    // A successful null represents HTTP 204: no cards are currently available.
    suspend fun startSession(deckId: String, mode: PracticeMode): Result<PracticeSession?> =
        this.requests.request { session, accountId ->
            val response = this.api.startSession(StartPracticeSessionRequest(deckId, mode), session)
            if (!response.isSuccessful) throw HttpException(response)
            if (response.code() == HTTP_NO_CONTENT) return@request null

            val started = checkNotNull(response.body()).toSession()
            check(started.deckId == deckId && started.mode == mode)
            this.requests.save(session) { this.local.saveSession(accountId, started) }
        }

    suspend fun resumeSession(sessionId: String): Result<PracticeSession> = this.requests.request { session, accountId ->
        this.refreshSession(session, accountId, sessionId)
    }

    suspend fun finishSession(sessionId: String): Result<PracticeSession> = this.requests.request { session, accountId ->
        val finished = this.api.finishSession(sessionId, session).toSession()
        check(finished.id == sessionId && finished.isFinished)
        this.requests.save(session) { this.local.saveSession(accountId, finished) }
    }

    suspend fun submitAnswer(sessionId: String, sessionCardId: String, grade: ReviewGrade): Result<PracticeAnswerResult> =
        this.requests.request { session, accountId ->
            val stored = this.local.getSession(accountId, sessionId) ?: this.refreshSession(session, accountId, sessionId)
            stored.card(sessionCardId).grade?.let { return@request PracticeAnswerResult(it) }
            val existing = this.local.getAnswer(accountId, sessionId, sessionCardId)
            // An earlier POST may have succeeded even if its response never arrived.
            val current = if (existing == null) stored else this.refreshSession(session, accountId, sessionId)
            val card = current.card(sessionCardId)
            card.grade?.let { return@request PracticeAnswerResult(it) }
            check(!current.isFinished || (existing != null && current.finishReason == PracticeFinishReason.INTERRUPTED))
            val cardId = checkNotNull(card.cardId)
            val answer = existing ?: PracticeAnswerEntity(accountId, sessionId, sessionCardId, UUID.randomUUID().toString(), grade.value)
            require(answer.grade == grade.value)
            if (existing == null) this.local.saveAnswer(answer)

            val review = try {
                val request = PracticeAnswerRequest(sessionCardId, answer.eventId, answer.grade)
                this.api.acceptAnswer(sessionId, request, session)
            } catch (failure: HttpException) {
                if (failure.code() != HTTP_CONFLICT) throw failure
                val reconciled = this.refreshSession(session, accountId, sessionId)
                val accepted = reconciled.cards.firstOrNull { it.id == sessionCardId }?.grade ?: throw failure
                return@request PracticeAnswerResult(accepted)
            }
            check(review.eventId == answer.eventId && review.sessionCardId == sessionCardId && review.grade == answer.grade)
            val schedule = ReviewSchedule(
                review.easeFactor, review.interval, review.repetitions, review.isNew, review.nextReviewAt, review.learnedAt
            )
            this.requests.save(session) { this.local.confirmAnswer(answer, review.acceptedAt, current.deckId, cardId, schedule) }
            PracticeAnswerResult(grade, runCatching { Instant.parse(review.acceptedAt) }.getOrNull())
        }

    private suspend fun refreshSession(session: SessionTokens, accountId: String, sessionId: String): PracticeSession {
        val pendingIds = this.local.getSession(accountId, sessionId)?.cards.orEmpty()
            .filter { it.pendingGrade != null }.mapTo(hashSetOf(), PracticeSessionCard::id)
        val refreshed = this.api.getSession(sessionId, session).toSession()
        check(refreshed.id == sessionId)
        val saved = this.requests.save(session) { this.local.saveSession(accountId, refreshed) }
        val deckId = saved.deckId ?: return saved
        for (card in saved.cards) {
            val cardId = card.cardId ?: continue
            if (card.id in pendingIds && card.grade != null) this.refreshSchedule(session, accountId, deckId, cardId)
        }
        return saved
    }

    private suspend fun refreshSchedule(session: SessionTokens, accountId: String, deckId: String, cardId: String) {
        val details = try {
            this.decksApi.getCard(deckId, cardId, session)
        } catch (_: IOException) {
            return
        } catch (_: HttpException) {
            return
        }
        val schedule = ReviewSchedule(
            details.easeFactor ?: return, details.interval ?: return, details.repetitions ?: return,
            details.isNew, details.nextReviewAt, details.learnedAt
        )
        this.requests.save(session) { this.local.updateSchedule(accountId, deckId, cardId, schedule) }
    }

    private fun PracticeSession.card(id: String) = checkNotNull(this.cards.firstOrNull { it.id == id })

    private fun PracticeSessionResponse.toSession() = PracticeSession(
        this.id, this.deckId, this.mode, this.startedAt, this.finishedAt, this.finishReason,
        this.cards.map { card ->
            PracticeSessionCard(
                card.id, card.originalCardId, card.cardId, card.position, card.grade?.let(ReviewGrade::fromValue),
                card.content?.let { PracticeCardContent(it.word, it.definitions) }
            )
        },
        this.answered, this.successful
    )
}
