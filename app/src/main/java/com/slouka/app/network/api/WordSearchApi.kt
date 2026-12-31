package com.slouka.app.network.api

import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.responses.WordDetailResponse
import com.slouka.app.network.api.responses.WordPageResponse
import com.slouka.app.network.api.responses.WordSearchResponse
import com.slouka.app.network.api.responses.WordTranslationEntryResponse
import java.util.UUID
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag

internal interface WordSearchApi {
    @GET("words")
    suspend fun words(
        @Query("query") query: String,
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
        @Tag session: SessionTokens
    ): WordPageResponse

    @GET("words/{word_id}")
    suspend fun detail(
        @Path("word_id") wordId: UUID,
        @Tag session: SessionTokens
    ): WordDetailResponse

    @GET("translate")
    suspend fun translate(
        @Query("query") query: String,
        @Query("page") page: Int,
        @Tag session: SessionTokens
    ): WordSearchResponse<WordTranslationEntryResponse>
}
