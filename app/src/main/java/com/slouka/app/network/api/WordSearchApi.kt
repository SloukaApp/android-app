package com.slouka.app.network.api

import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.responses.WordSearchEntryResponse
import com.slouka.app.network.api.responses.WordSearchResponse
import com.slouka.app.network.api.responses.WordSynonymsEntryResponse
import com.slouka.app.network.api.responses.WordTranslationEntryResponse
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Tag

internal interface WordSearchApi {
    @GET("search")
    suspend fun search(
        @Query("query") query: String,
        @Query("page") page: Int,
        @Tag session: SessionTokens
    ): WordSearchResponse<WordSearchEntryResponse>

    @GET("translate")
    suspend fun translate(
        @Query("query") query: String,
        @Query("page") page: Int,
        @Tag session: SessionTokens
    ): WordSearchResponse<WordTranslationEntryResponse>

    @GET("synonyms")
    suspend fun synonyms(
        @Query("query") query: String,
        @Query("page") page: Int,
        @Tag session: SessionTokens
    ): WordSearchResponse<WordSynonymsEntryResponse>
}
