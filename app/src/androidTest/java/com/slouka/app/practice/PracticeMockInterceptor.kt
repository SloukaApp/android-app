package com.slouka.app.practice

import com.slouka.app.network.api.requests.PracticeAnswerRequest
import com.slouka.app.network.api.requests.StartPracticeSessionRequest
import com.slouka.app.network.api.responses.AccountProfileResponse
import com.slouka.app.network.api.responses.DeckCardDetailsResponse
import com.slouka.app.network.api.responses.PracticeCardContentResponse
import com.slouka.app.network.api.responses.PracticeReviewResponse
import com.slouka.app.network.api.responses.PracticeSessionCardResponse
import com.slouka.app.network.api.responses.PracticeSessionResponse
import java.io.IOException
import kotlinx.serialization.json.Json
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer

internal class PracticeMockInterceptor : Interceptor {
    val accountId = "test-account"
    val deckId = "test-deck"
    val cardId = "test-card"
    val sessionCardId = "test-session-card"
    val requests = mutableListOf<PracticeAnswerRequest>()
    var loseRequest = false
    var loseResponse = false
    var loseFinishResponse = false
    var finishRequests = 0
    var includeSecondCard = false
    private var accepted: PracticeReviewResponse? = null
    private var active: PracticeSessionResponse? = null

    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val route = request.url.encodedPath.removePrefix("/api/v1/")
        return when {
            route == "users/me" -> this.json(request, 200, AccountProfileResponse(this.accountId))
            route == "practice/sessions/" -> this.start(request)
            route.endsWith("/answers/") -> this.answer(request)
            route.endsWith("/finish") -> {
                this.finishRequests++
                val current = checkNotNull(this.active)
                val session = if (current.finishedAt == null) current.copy(
                    finishedAt = "2026-12-03T12:15:00Z", finishReason = PracticeFinishReason.INTERRUPTED
                ) else current
                this.active = session
                if (this.loseFinishResponse) {
                    this.loseFinishResponse = false
                    throw IOException("Test connection closed after finishing practice")
                }
                this.json(request, 200, session)
            }
            route == "practice/sessions/test-session" -> this.json(request, 200, checkNotNull(this.active))
            route == "decks/$deckId/cards/$cardId" -> {
                val review = checkNotNull(this.accepted)
                this.json(request, 200, DeckCardDetailsResponse(
                    this.cardId, "яблык", review.isNew, emptyList(), null, review.easeFactor,
                    review.interval, review.repetitions, review.nextReviewAt, review.learnedAt
                ))
            }
            else -> error("Unexpected test route: $route")
        }
    }

    private fun start(request: Request): Response {
        val start = Json.decodeFromString<StartPracticeSessionRequest>(request.readBody())
        check(start.deckId == this.deckId)
        if (this.accepted != null) return this.response(request, 204, "")
        val card = PracticeSessionCardResponse(
            this.sessionCardId, this.cardId, this.cardId, 0, null,
            PracticeCardContentResponse("яблык", listOf("Плод яблыні."))
        )
        val cards = if (this.includeSecondCard) listOf(card, card.copy(
            id = "second", cardId = "pear", originalCardId = "pear", position = 1,
            content = PracticeCardContentResponse("груша", listOf("Плод грушавага дрэва."))
        )) else listOf(card)
        val session = PracticeSessionResponse(
            "test-session", this.deckId, start.mode, "2026-12-03T12:00:00Z", null, null, cards, 0, 0
        )
        this.active = session
        return this.json(request, 201, session)
    }

    private fun answer(request: Request): Response {
        val body = Json.decodeFromString<PracticeAnswerRequest>(request.readBody())
        check(body.sessionCardId == this.sessionCardId && body.grade in setOf(1, 2, 4, 5))
        this.requests += body
        if (this.loseRequest) {
            this.loseRequest = false
            throw IOException("Test connection closed before accepting the answer")
        }
        this.accepted?.let { review ->
            return if (review.eventId == body.eventId && review.grade == body.grade) this.json(request, 200, review)
            else this.response(request, 409, "{}")
        }
        val review = PracticeReviewResponse(
            "2.50", 1, 1, false, "2026-12-04T12:00:00Z", null,
            body.eventId, body.sessionCardId, "2026-12-03T12:01:00Z", body.grade
        )
        this.accepted = review
        val session = checkNotNull(this.active)
        this.active = session.copy(
            cards = session.cards.map { if (it.id == body.sessionCardId) it.copy(grade = body.grade) else it },
            answered = 1,
            successful = if (ReviewGrade.fromValue(body.grade).isSuccessful) 1 else 0,
            finishedAt = session.finishedAt ?: review.acceptedAt.takeIf { session.cards.size == 1 },
            finishReason = session.finishReason ?: PracticeFinishReason.COMPLETED.takeIf { session.cards.size == 1 }
        )
        if (this.loseResponse) {
            this.loseResponse = false
            throw IOException("Test connection closed after accepting the answer")
        }
        return this.json(request, 200, review)
    }

    private fun Request.readBody(): String = Buffer().also { checkNotNull(this.body).writeTo(it) }.readUtf8()

    private inline fun <reified T> json(request: Request, code: Int, value: T) =
        this.response(request, code, Json.encodeToString(value))

    private fun response(request: Request, code: Int, body: String) = Response.Builder()
        .request(request)
        .protocol(Protocol.HTTP_1_1)
        .code(code)
        .message("Practice mock")
        .body(body.toResponseBody("application/json".toMediaType()))
        .build()
}
