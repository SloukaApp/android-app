package com.slouka.app.decks

import com.slouka.app.account.session.SessionManager
import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.DecksApi
import com.slouka.app.network.api.requests.CreateDeckRequest
import com.slouka.app.network.api.requests.UpdateDeckRequest
import kotlinx.coroutines.CancellationException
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

    suspend fun createDeck(name: String): Result<Deck> = this.request { session ->
        val response = this.api.createDeck(CreateDeckRequest(name), session)
        Deck(response.id, response.name, response.visibility, DeckCardCounts(total = 0, new = 0, due = 0))
    }

    suspend fun renameDeck(deck: Deck, name: String): Result<Deck> = this.request { session ->
        val response = this.api.updateDeck(deck.id, UpdateDeckRequest(name), session)
        deck.copy(name = response.name, visibility = response.visibility)
    }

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
