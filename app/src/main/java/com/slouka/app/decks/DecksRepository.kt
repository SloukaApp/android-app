package com.slouka.app.decks

import com.slouka.app.account.session.SessionManager
import com.slouka.app.account.session.SessionTokens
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
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import javax.inject.Inject

class DecksRepository @Inject internal constructor(
    private val api: DecksApi,
    private val sessionManager: SessionManager
) {
    suspend fun listDecks(limit: Int = 10, offset: Long = 0L): Result<DeckPage> = this.request { session ->
        val response = this.api.listDecks(limit, offset, session)
        val decks = response.items.map { item ->
            Deck(
                id = item.id,
                name = item.name,
                visibility = item.visibility,
                cardCounts = DeckCardCounts(
                    total = item.cardCounts.total,
                    new = item.cardCounts.new,
                    due = item.cardCounts.due
                )
            )
        }
        DeckPage(decks = decks, total = response.total, limit = response.limit, offset = response.offset)
    }

    suspend fun listCards(deckId: String, limit: Int, offset: Long): Result<DeckCardsPage> = this.request { session ->
        val response = this.api.listCards(deckId, limit, offset, session)
        val cards = response.items.map { item -> DeckCard(id = item.id, word = item.word, isNew = item.isNew) }
        DeckCardsPage(cards = cards, total = response.total, limit = response.limit, offset = response.offset)
    }

    suspend fun getCard(deckId: String, cardId: String): Result<DeckCardDetails> = this.request { session ->
        this.api.getCard(deckId, cardId, session).toCardDetails()
    }

    suspend fun deleteCard(deckId: String, cardId: String): Result<Unit> =
        this.deleteIfPresent { session -> this.api.deleteCard(deckId, cardId, session) }

    suspend fun createCard(deckId: String, word: String, meanings: List<WordMeaning>): Result<DeckCardDetails> =
        this.request { session ->
            val request = CreateDeckCardRequest(word, meanings.map { meaning ->
                CreateDeckCardMeaningRequest(meaning.definition, meaning.dictionaryName, meaning.examples.map { it.text })
            })
            this.api.createCard(deckId, request, session).toCardDetails()
        }

    suspend fun updateCardMeaning(deckId: String, cardId: String, meaningId: String, definition: String): Result<WordMeaning> =
        this.request { session ->
            this.api.updateCardMeaning(deckId, cardId, meaningId, UpdateDeckCardMeaningRequest(definition), session).toWordMeaning()
        }

    suspend fun updateCardExample(
        deckId: String,
        cardId: String,
        meaningId: String,
        exampleId: String,
        text: String
    ): Result<WordExample> = this.request { session ->
        val example = this.api.updateCardExample(deckId, cardId, meaningId, exampleId, UpdateDeckCardExampleRequest(text), session)
        WordExample(example.text, example.id)
    }

    suspend fun deleteCardExample(deckId: String, cardId: String, meaningId: String, exampleId: String): Result<Unit> =
        this.request { session -> this.api.deleteCardExample(deckId, cardId, meaningId, exampleId, session) }

    suspend fun updateCardNote(deckId: String, cardId: String, note: String?): Result<String?> = this.request { session ->
        this.api.updateCardNote(deckId, cardId, UpdateDeckCardNoteRequest(note), session).note
    }

    suspend fun createDeck(name: String): Result<Deck> = this.request { session ->
        val response = this.api.createDeck(CreateDeckRequest(name), session)
        Deck(response.id, response.name, response.visibility, DeckCardCounts(total = 0, new = 0, due = 0))
    }

    suspend fun renameDeck(deck: Deck, name: String): Result<Deck> = this.request { session ->
        val response = this.api.updateDeck(deck.id, UpdateDeckRequest(name), session)
        deck.copy(name = response.name, visibility = response.visibility)
    }

    suspend fun deleteDeck(id: String): Result<Unit> =
        this.deleteIfPresent { session -> this.api.deleteDeck(id, session) }

    private suspend fun deleteIfPresent(action: suspend (SessionTokens) -> Unit): Result<Unit> = this.request { session ->
        try {
            action(session)
        } catch (failure: HttpException) {
            if (failure.code() != HTTP_NOT_FOUND) throw failure
            failure.response()?.errorBody()?.close()
        }
    }

    private fun DeckCardDetailsResponse.toCardDetails() = DeckCardDetails(
        card = DeckCard(this.id, this.word, this.isNew),
        meanings = this.meanings.map { it.toWordMeaning() },
        note = this.note
    )

    private fun DeckCardMeaningResponse.toWordMeaning() = WordMeaning(
        definition = this.definition,
        dictionaryName = this.dictionaryName,
        examples = this.examples.map { WordExample(it.text, it.id) },
        id = this.id
    )

    private suspend fun <T> request(action: suspend (SessionTokens) -> T): Result<T> {
        return try {
            Result.success(action(checkNotNull(this.sessionManager.getTokens())))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            Result.failure(failure)
        }
    }
}
