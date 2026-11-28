package com.slouka.app.network.api

import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.responses.WordSearchResponse
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Tag

internal interface WordSearchApi {
    @GET("search")
    suspend fun search(
        @Query("query") query: String,
        @Query("page") page: Int,
        @Tag session: SessionTokens
    ): WordSearchResponse
}
