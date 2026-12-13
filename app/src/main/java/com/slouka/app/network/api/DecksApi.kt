package com.slouka.app.network.api

import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.requests.CreateDeckCardRequest
import com.slouka.app.network.api.requests.CreateDeckRequest
import com.slouka.app.network.api.requests.UpdateDeckCardExampleRequest
import com.slouka.app.network.api.requests.UpdateDeckCardMeaningRequest
import com.slouka.app.network.api.requests.UpdateDeckCardNoteRequest
import com.slouka.app.network.api.requests.UpdateDeckRequest
import com.slouka.app.network.api.responses.DeckCardDetailsResponse
import com.slouka.app.network.api.responses.DeckCardExampleResponse
import com.slouka.app.network.api.responses.DeckCardMeaningResponse
import com.slouka.app.network.api.responses.DeckCardNoteResponse
import com.slouka.app.network.api.responses.DeckCardsResponse
import com.slouka.app.network.api.responses.DeckResponse
import com.slouka.app.network.api.responses.DecksResponse
import com.slouka.app.network.api.responses.SharedDeckCardResponse
import com.slouka.app.network.api.responses.SharedDeckCardsResponse
import com.slouka.app.network.api.responses.SharedDeckResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag

internal interface DecksApi {
    @GET("decks/")
    suspend fun listDecks(
        @Query("limit") limit: Int,
        @Query("offset") offset: Long,
        @Tag session: SessionTokens
    ): DecksResponse

    @GET("decks/{deck_id}/cards/")
    suspend fun listCards(
        @Path("deck_id") deckId: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Long,
        @Tag session: SessionTokens
    ): DeckCardsResponse

    @GET("decks/{deck_id}/cards/{card_id}")
    suspend fun getCard(
        @Path("deck_id") deckId: String,
        @Path("card_id") cardId: String,
        @Tag session: SessionTokens
    ): DeckCardDetailsResponse

    @DELETE("decks/{deck_id}/cards/{card_id}")
    suspend fun deleteCard(
        @Path("deck_id") deckId: String,
        @Path("card_id") cardId: String,
        @Tag session: SessionTokens
    )

    @POST("decks/{deck_id}/cards/")
    suspend fun createCard(
        @Path("deck_id") deckId: String,
        @Body request: CreateDeckCardRequest,
        @Tag session: SessionTokens
    ): DeckCardDetailsResponse

    @PATCH("decks/{deck_id}/cards/{card_id}/meanings/{meaning_id}")
    suspend fun updateCardMeaning(
        @Path("deck_id") deckId: String,
        @Path("card_id") cardId: String,
        @Path("meaning_id") meaningId: String,
        @Body request: UpdateDeckCardMeaningRequest,
        @Tag session: SessionTokens
    ): DeckCardMeaningResponse

    @PATCH("decks/{deck_id}/cards/{card_id}/meanings/{meaning_id}/examples/{example_id}")
    suspend fun updateCardExample(
        @Path("deck_id") deckId: String,
        @Path("card_id") cardId: String,
        @Path("meaning_id") meaningId: String,
        @Path("example_id") exampleId: String,
        @Body request: UpdateDeckCardExampleRequest,
        @Tag session: SessionTokens
    ): DeckCardExampleResponse

    @DELETE("decks/{deck_id}/cards/{card_id}/meanings/{meaning_id}/examples/{example_id}")
    suspend fun deleteCardExample(
        @Path("deck_id") deckId: String,
        @Path("card_id") cardId: String,
        @Path("meaning_id") meaningId: String,
        @Path("example_id") exampleId: String,
        @Tag session: SessionTokens
    )

    @PATCH("decks/{deck_id}/cards/{card_id}/note")
    suspend fun updateCardNote(
        @Path("deck_id") deckId: String,
        @Path("card_id") cardId: String,
        @Body request: UpdateDeckCardNoteRequest,
        @Tag session: SessionTokens
    ): DeckCardNoteResponse

    @POST("decks/")
    suspend fun createDeck(@Body request: CreateDeckRequest, @Tag session: SessionTokens): DeckResponse

    @PATCH("decks/{deck_id}")
    suspend fun updateDeck(
        @Path("deck_id") id: String,
        @Body request: UpdateDeckRequest,
        @Tag session: SessionTokens
    ): DeckResponse

    @DELETE("decks/{deck_id}")
    suspend fun deleteDeck(@Path("deck_id") id: String, @Tag session: SessionTokens)

    @GET("decks/{deck_id}/shared")
    suspend fun getSharedDeck(
        @Path("deck_id") deckId: String,
        @Tag session: SessionTokens
    ): SharedDeckResponse

    @GET("decks/{deck_id}/shared/cards/")
    suspend fun listSharedCards(
        @Path("deck_id") deckId: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Long,
        @Tag session: SessionTokens
    ): SharedDeckCardsResponse

    @GET("decks/{deck_id}/shared/cards/{card_id}")
    suspend fun getSharedCard(
        @Path("deck_id") deckId: String,
        @Path("card_id") cardId: String,
        @Tag session: SessionTokens
    ): SharedDeckCardResponse

    @POST("decks/{deck_id}/clone")
    suspend fun cloneDeck(
        @Path("deck_id") deckId: String,
        @Body request: CreateDeckRequest,
        @Tag session: SessionTokens
    ): DeckResponse
}
