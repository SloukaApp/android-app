package com.slouka.app.decks

import com.slouka.app.account.session.SessionManager
import com.slouka.app.account.session.SessionTokens
import com.slouka.app.decks.local.DecksLocalDataSource
import com.slouka.app.network.api.AccountApi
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException

@Singleton
class DecksRepository @Inject internal constructor(
    private val api: DecksApi,
    private val accountApi: AccountApi,
    private val sessionManager: SessionManager,
    private val local: DecksLocalDataSource
) {
    private val requests = Mutex()
    internal val accountId = this.sessionManager.accountId

    fun observeDecks(): Flow<List<Deck>> = this.observe(emptyList(), this.local::observeDecks)

    fun observeCards(deckId: String): Flow<List<DeckCard>> =
        this.observe(emptyList()) { accountId -> this.local.observeCards(accountId, deckId) }

    fun observeCardDetails(deckId: String, cardId: String): Flow<DeckCardDetails?> =
        this.observe<DeckCardDetails?>(null) { accountId -> this.local.observeCardDetails(accountId, deckId, cardId) }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun <T> observe(empty: T, read: (String) -> Flow<T>): Flow<T> =
        this.sessionManager.accountId.flatMapLatest { accountId ->
            if (accountId == null) flowOf(empty) else read(accountId)
        }

    suspend fun listDecks(limit: Int = 10, offset: Long = 0L, refreshCached: Boolean = false): Result<DeckPage> =
        this.request { session, accountId ->
            val minimum = if (refreshCached && offset == 0L) this.local.dao.deckCount(accountId) else 0
            val page = this.fetchDecks(session, limit, offset, minimum)
            check(this.sessionManager.isCurrentSession(session))
            this.local.saveDecks(accountId, page.items, page.offset, page.complete)
            DeckPage(page.items, page.total, limit, page.offset)
        }

    suspend fun listCards(deckId: String, limit: Int, offset: Long, refreshCached: Boolean = false): Result<DeckCardsPage> =
        this.request { session, accountId ->
            this.ensureDeckCached(session, accountId, deckId)
            val minimum = if (refreshCached && offset == 0L) this.local.dao.cardCount(accountId, deckId) else 0
            val page = this.fetchPages(offset, minimum, DeckCard::id) { requestedOffset ->
                val response = this.api.listCards(deckId, limit, requestedOffset, session)
                val cards = response.items.map {
                    DeckCard(it.id, it.word, it.isNew, it.easeFactor, it.interval, it.repetitions, it.nextReviewAt, it.learnedAt)
                }
                DecksRemotePage(cards, response.total, response.offset)
            }
            check(this.sessionManager.isCurrentSession(session))
            this.local.saveCards(accountId, deckId, page.items, page.offset, page.complete)
            DeckCardsPage(page.items, page.total, limit, page.offset)
        }

    suspend fun refreshCardDetails(deckId: String, cardId: String): Result<Unit> = this.request { session, accountId ->
        this.ensureDeckCached(session, accountId, deckId)
        val details = this.api.getCard(deckId, cardId, session).toCardDetails()
        check(this.sessionManager.isCurrentSession(session))
        this.local.saveCardDetails(accountId, deckId, details)
    }

    suspend fun deleteCard(deckId: String, cardId: String): Result<Long?> = this.request { session, accountId ->
        this.deleteIfPresent { this.api.deleteCard(deckId, cardId, session) }
        this.save(session) { this.local.deleteCard(accountId, deckId, cardId) }
    }

    suspend fun createCard(deckId: String, word: String, meanings: List<WordMeaning>): Result<DeckCardDetails> =
        this.request { session, accountId ->
            this.ensureDeckCached(session, accountId, deckId)
            val request = CreateDeckCardRequest(word, meanings.map { meaning ->
                CreateDeckCardMeaningRequest(meaning.definition, meaning.dictionaryName, meaning.examples.map { it.text })
            })
            val details = this.api.createCard(deckId, request, session).toCardDetails()
            this.save(session) { this.local.saveCardDetails(accountId, deckId, details) }
            details
        }

    suspend fun updateCardMeaning(deckId: String, cardId: String, meaningId: String, definition: String): Result<WordMeaning> =
        this.request { session, accountId ->
            val meaning = this.api.updateCardMeaning(
                deckId, cardId, meaningId, UpdateDeckCardMeaningRequest(definition), session
            ).toWordMeaning()
            this.save(session) { this.local.dao.updateMeaning(accountId, cardId, meaningId, meaning.definition) }
            meaning
        }

    suspend fun updateCardExample(
        deckId: String,
        cardId: String,
        meaningId: String,
        exampleId: String,
        text: String
    ): Result<WordExample> = this.request { session, accountId ->
        val example = this.api.updateCardExample(deckId, cardId, meaningId, exampleId, UpdateDeckCardExampleRequest(text), session)
        this.save(session) { this.local.dao.updateExample(accountId, meaningId, exampleId, example.text) }
        WordExample(example.text, example.id)
    }

    suspend fun deleteCardExample(deckId: String, cardId: String, meaningId: String, exampleId: String): Result<Unit> =
        this.request { session, accountId ->
            this.deleteIfPresent { this.api.deleteCardExample(deckId, cardId, meaningId, exampleId, session) }
            this.save(session) { this.local.dao.deleteExample(accountId, meaningId, exampleId) }
        }

    suspend fun updateCardNote(deckId: String, cardId: String, note: String?): Result<String?> =
        this.request { session, accountId ->
            val saved = this.api.updateCardNote(deckId, cardId, UpdateDeckCardNoteRequest(note), session).note
            this.save(session) { this.local.dao.updateNote(accountId, deckId, cardId, saved) }
            saved
        }

    suspend fun createDeck(name: String): Result<Deck> = this.request { session, accountId ->
        val response = this.api.createDeck(CreateDeckRequest(name), session)
        val deck = Deck(response.id, response.name, response.visibility, DeckCardCounts(total = 0, new = 0, due = 0))
        this.save(session) { this.local.saveDecks(accountId, listOf(deck), offset = null) }
        deck
    }

    suspend fun renameDeck(deck: Deck, name: String): Result<Deck> = this.request { session, accountId ->
        val response = this.api.updateDeck(deck.id, UpdateDeckRequest(name), session)
        this.save(session) { this.local.dao.updateDeck(accountId, response.id, response.name, response.visibility) }
        deck.copy(name = response.name, visibility = response.visibility)
    }

    suspend fun deleteDeck(id: String): Result<Long?> = this.request { session, accountId ->
        this.deleteIfPresent { this.api.deleteDeck(id, session) }
        this.save(session) { this.local.deleteDeck(accountId, id) }
    }

    private suspend fun ensureDeckCached(session: SessionTokens, accountId: String, deckId: String) {
        if (this.local.dao.hasDeck(accountId, deckId)) return

        val page = this.fetchDecks(session, limit = 50, offset = 0L, minimum = Int.MAX_VALUE, deckId = deckId)
        check(this.sessionManager.isCurrentSession(session))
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
            if (atEnd || !coherent || items.size >= minimum || stopAt in ids) {
                val complete = offset == 0L && atEnd && coherent && items.size.toLong() == total
                return DecksRemotePage(items, page.total, offset, complete)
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

    private suspend fun <T> save(session: SessionTokens, action: suspend () -> T): T = withContext(NonCancellable) {
        check(sessionManager.isCurrentSession(session))
        action()
    }

    private suspend fun <T> request(action: suspend (SessionTokens, String) -> T): Result<T> {
        return try {
            this.requests.withLock {
                val session = withContext(Dispatchers.IO) { checkNotNull(sessionManager.getTokens()) }
                val accountId = this.sessionManager.accountId.value ?: this.accountApi.accountIdentity(session).id.also { id ->
                    check(id.isNotBlank())
                    withContext(Dispatchers.IO) { check(sessionManager.rememberAccountId(session, id)) }
                }
                check(this.sessionManager.isCurrentSession(session))
                Result.success(action(session, accountId))
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure)
        }
    }
}
