package com.slouka.app.network.api

import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.requests.CreateDeckRequest
import com.slouka.app.network.api.requests.UpdateDeckRequest
import com.slouka.app.network.api.responses.DeckResponse
import com.slouka.app.network.api.responses.DecksResponse
import retrofit2.http.Body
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

    @POST("decks/")
    suspend fun createDeck(@Body request: CreateDeckRequest, @Tag session: SessionTokens): DeckResponse

    @PATCH("decks/{deck_id}")
    suspend fun updateDeck(
        @Path("deck_id") id: String,
        @Body request: UpdateDeckRequest,
        @Tag session: SessionTokens
    ): DeckResponse
}
