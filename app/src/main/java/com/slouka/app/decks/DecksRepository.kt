package com.slouka.app.decks

import com.slouka.app.account.session.AccountDataRequests
import com.slouka.app.account.session.SessionTokens
import com.slouka.app.decks.local.DecksLocalDataSource
import com.slouka.app.network.api.DecksApi
import com.slouka.app.network.api.requests.CreateDeckCardMeaningRequest
import com.slouka.app.network.api.requests.CreateDeckCardRequest
import com.slouka.app.network.api.requests.CreateDeckRequest
import com.slouka.app.network.api.requests.UpdateDeckCardExampleRequest
import com.slouka.app.network.api.requests.UpdateDeckCardMeaningRequest
import com.slouka.app.network.api.requests.UpdateDeckCardNoteRequest
import com.slouka.app.network.api.requests.UpdateDeckRequest
import com.slouka.app.network.api.responses.DeckCardDetailsResponse
import com.slouka.app.network.api.responses.DeckCardMeaningResponse
import com.slouka.app.words.WordExample
import com.slouka.app.words.WordMeaning
import java.net.HttpURLConnection.HTTP_NOT_FOUND
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import retrofit2.HttpException

@Singleton
class DecksRepository @Inject internal constructor(
    private val api: DecksApi,
    private val requests: AccountDataRequests,
    private val local: DecksLocalDataSource
) {
    internal val accountId = this.requests.accountId

    fun observeDecks(): Flow<List<Deck>> = this.requests.observe(emptyList(), this.local::observeDecks)

    fun observeCards(deckId: String): Flow<List<DeckCard>> =
        this.requests.observe(emptyList()) { accountId -> this.local.observeCards(accountId, deckId) }

    fun observeCardDetails(deckId: String, cardId: String): Flow<DeckCardDetails?> =
        this.requests.observe<DeckCardDetails?>(null) { accountId -> this.local.observeCardDetails(accountId, deckId, cardId) }

    suspend fun listDecks(limit: Int = 10, offset: Long = 0L, refreshCached: Boolean = false): Result<DeckPage> =
        this.requests.request { session, accountId ->
            val minimum = if (refreshCached && offset == 0L) this.local.dao.deckCount(accountId) else 0
            val page = this.fetchDecks(session, limit, offset, minimum)
            this.requests.checkSession(session)
            this.local.saveDecks(accountId, page.items, page.offset, page.complete)
            DeckPage(page.items, page.total, limit, page.offset)
        }

    suspend fun listCards(deckId: String, limit: Int, offset: Long, refreshCached: Boolean = false): Result<DeckCardsPage> =
        this.requests.request { session, accountId ->
            this.ensureDeckCached(session, accountId, deckId)
            val minimum = if (refreshCached && offset == 0L) this.local.dao.cardCount(accountId, deckId) else 0
            val page = this.fetchPages(offset, minimum, DeckCard::id) { requestedOffset ->
                val response = this.api.listCards(deckId, limit, requestedOffset, session)
                val cards = response.items.map {
                    DeckCard(it.id, it.word, it.isNew, it.easeFactor, it.interval, it.repetitions, it.nextReviewAt, it.learnedAt)
                }
                DecksRemotePage(cards, response.total, response.offset)
            }
            this.requests.checkSession(session)
            this.local.saveCards(accountId, deckId, page.items, page.offset, page.complete)
            DeckCardsPage(page.items, page.total, limit, page.offset)
        }

    suspend fun refreshCardDetails(deckId: String, cardId: String): Result<Unit> = this.requests.request { session, accountId ->
        this.ensureDeckCached(session, accountId, deckId)
        val details = this.api.getCard(deckId, cardId, session).toCardDetails()
        this.requests.checkSession(session)
        this.local.saveCardDetails(accountId, deckId, details)
    }

    suspend fun deleteCard(deckId: String, cardId: String): Result<Long?> = this.requests.request { session, accountId ->
        this.deleteIfPresent { this.api.deleteCard(deckId, cardId, session) }
        this.requests.save(session) { this.local.deleteCard(accountId, deckId, cardId) }
    }

    suspend fun createCard(deckId: String, word: String, meanings: List<WordMeaning>): Result<DeckCardDetails> =
        this.requests.request { session, accountId ->
            this.ensureDeckCached(session, accountId, deckId)
            val request = CreateDeckCardRequest(word, meanings.map { meaning ->
                CreateDeckCardMeaningRequest(meaning.definition, meaning.dictionaryName, meaning.examples.map { it.text })
            })
            val details = this.api.createCard(deckId, request, session).toCardDetails()
            this.requests.save(session) { this.local.saveCardDetails(accountId, deckId, details) }
            details
        }

    suspend fun updateCardMeaning(deckId: String, cardId: String, meaningId: String, definition: String): Result<WordMeaning> =
        this.requests.request { session, accountId ->
            val meaning = this.api.updateCardMeaning(
                deckId, cardId, meaningId, UpdateDeckCardMeaningRequest(definition), session
            ).toWordMeaning()
            this.requests.save(session) { this.local.dao.updateMeaning(accountId, cardId, meaningId, meaning.definition) }
            meaning
        }

    suspend fun updateCardExample(
        deckId: String,
        cardId: String,
        meaningId: String,
        exampleId: String,
        text: String
    ): Result<WordExample> = this.requests.request { session, accountId ->
        val example = this.api.updateCardExample(deckId, cardId, meaningId, exampleId, UpdateDeckCardExampleRequest(text), session)
        this.requests.save(session) { this.local.dao.updateExample(accountId, meaningId, exampleId, example.text) }
        WordExample(example.text, example.id)
    }

    suspend fun deleteCardExample(deckId: String, cardId: String, meaningId: String, exampleId: String): Result<Unit> =
        this.requests.request { session, accountId ->
            this.deleteIfPresent { this.api.deleteCardExample(deckId, cardId, meaningId, exampleId, session) }
            this.requests.save(session) { this.local.dao.deleteExample(accountId, meaningId, exampleId) }
        }

    suspend fun updateCardNote(deckId: String, cardId: String, note: String?): Result<String?> =
        this.requests.request { session, accountId ->
            val saved = this.api.updateCardNote(deckId, cardId, UpdateDeckCardNoteRequest(note), session).note
            this.requests.save(session) { this.local.dao.updateNote(accountId, deckId, cardId, saved) }
            saved
        }

    suspend fun createDeck(name: String): Result<Deck> = this.requests.request { session, accountId ->
        val response = this.api.createDeck(CreateDeckRequest(name), session)
        val deck = Deck(response.id, response.name, response.visibility, DeckCardCounts(total = 0, new = 0, due = 0))
        this.requests.save(session) { this.local.saveDecks(accountId, listOf(deck), offset = null) }
        deck
    }

    suspend fun renameDeck(deck: Deck, name: String): Result<Deck> =
        this.updateDeck(deck, name = name)

    suspend fun changeDeckVisibility(deck: Deck, visibility: DeckLinkVisibility): Result<Deck> =
        this.updateDeck(deck, visibility = visibility)

    suspend fun updateDeck(deck: Deck, name: String? = null, visibility: DeckLinkVisibility? = null): Result<Deck> =
        this.requests.request { session, accountId ->
            val response = this.api.updateDeck(deck.id, UpdateDeckRequest(name, visibility), session)
            this.requests.save(session) { this.local.dao.updateDeck(accountId, response.id, response.name, response.visibility) }
            deck.copy(name = response.name, visibility = response.visibility)
        }

    suspend fun deleteDeck(id: String): Result<Long?> = this.requests.request { session, accountId ->
        this.deleteIfPresent { this.api.deleteDeck(id, session) }
        this.requests.save(session) { this.local.deleteDeck(accountId, id) }
    }

    suspend fun getSharedDeck(deckId: String): Result<SharedDeck> = this.requests.request { session, _ ->
        val response = this.api.getSharedDeck(deckId, session)
        this.requests.checkSession(session)
        SharedDeck(response.id, response.name)
    }

    suspend fun listSharedCards(deckId: String, limit: Int, offset: Long): Result<SharedDeckCardsPage> =
        this.requests.request { session, _ ->
            val page = this.api.listSharedCards(deckId, limit, offset, session)
            this.requests.checkSession(session)
            SharedDeckCardsPage(
                page.items.map { SharedDeckCard(it.id, it.word) }, page.total, page.limit, page.offset
            )
        }

    suspend fun getSharedCard(deckId: String, cardId: String): Result<SharedDeckCardDetails> =
        this.requests.request { session, _ ->
            val card = this.api.getSharedCard(deckId, cardId, session)
            this.requests.checkSession(session)
            SharedDeckCardDetails(SharedDeckCard(card.id, card.word), card.meanings.map { it.toWordMeaning() })
        }

    suspend fun cloneDeck(deckId: String, name: String): Result<DeckCloneResult> = this.requests.request { session, accountId ->
        val cloned = this.api.cloneDeck(deckId, CreateDeckRequest(name), session)
        // The server has already created the copy if the list refresh fails.
        val (cachedDeck, refreshError) = try {
            val minimum = this.local.dao.deckCount(accountId) + 1
            val page = this.fetchDecks(session, limit = 50, offset = 0L, minimum = minimum, deckId = cloned.id)
            check(page.coherent && (page.complete || page.items.size >= minimum))
            val deck = page.items.first { it.id == cloned.id }
            this.requests.save(session) { this.local.saveDecks(accountId, page.items, page.offset, page.complete) }
            deck to null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            this.requests.checkSession(session)
            null to failure
        }
        DeckCloneResult(cloned.id, cloned.name, cloned.visibility, refreshError, cachedDeck)
    }

    private suspend fun ensureDeckCached(session: SessionTokens, accountId: String, deckId: String) {
        if (this.local.dao.hasDeck(accountId, deckId)) return

        val page = this.fetchDecks(session, limit = 50, offset = 0L, minimum = 0, deckId = deckId)
        this.requests.checkSession(session)
        this.local.saveDecks(accountId, page.items, page.offset, page.complete)
        check(page.items.any { it.id == deckId })
    }

    private suspend fun fetchDecks(
        session: SessionTokens,
        limit: Int,
        offset: Long,
        minimum: Int,
        deckId: String? = null
    ) = this.fetchPages(offset, minimum, Deck::id, deckId) { requestedOffset ->
        val response = this.api.listDecks(limit, requestedOffset, session)
        val decks = response.items.map {
            Deck(it.id, it.name, it.visibility, DeckCardCounts(it.cardCounts.total, it.cardCounts.new, it.cardCounts.due))
        }
        DecksRemotePage(decks, response.total, response.offset)
    }

    private suspend fun <T> fetchPages(
        offset: Long,
        minimum: Int,
        id: (T) -> String,
        stopAt: String? = null,
        fetch: suspend (Long) -> DecksRemotePage<T>
    ): DecksRemotePage<T> {
        val items = mutableListOf<T>()
        val ids = hashSetOf<String>()
        var page = fetch(offset)
        val total = page.total
        var coherent = true
        while (true) {
            val nextOffset = page.offset + page.items.size
            coherent = coherent && page.offset == offset + items.size && page.total == total
            items += page.items
            page.items.forEach { if (!ids.add(id(it))) coherent = false }
            val atEnd = page.items.isEmpty() || nextOffset >= page.total
            val covered = items.size >= minimum && (stopAt == null || stopAt in ids)
            if (atEnd || !coherent || covered) {
                val complete = offset == 0L && atEnd && coherent && items.size.toLong() == total
                return DecksRemotePage(items, page.total, offset, complete, coherent)
            }
            page = fetch(nextOffset)
        }
    }

    private suspend fun deleteIfPresent(action: suspend () -> Unit) {
        try {
            action()
        } catch (failure: HttpException) {
            if (failure.code() != HTTP_NOT_FOUND) throw failure
            failure.response()?.errorBody()?.close()
        }
    }

    private fun DeckCardDetailsResponse.toCardDetails() = DeckCardDetails(
        card = DeckCard(this.id, this.word, this.isNew, this.easeFactor, this.interval, this.repetitions, this.nextReviewAt, this.learnedAt),
        meanings = this.meanings.map { it.toWordMeaning() },
        note = this.note
    )

    private fun DeckCardMeaningResponse.toWordMeaning() = WordMeaning(
        definition = this.definition,
        dictionaryName = this.dictionaryName,
        examples = this.examples.map { WordExample(it.text, it.id) },
        id = this.id
    )
}
