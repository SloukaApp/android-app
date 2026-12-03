package com.slouka.app.network.api

import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.requests.PracticeAnswerRequest
import com.slouka.app.network.api.requests.StartPracticeSessionRequest
import com.slouka.app.network.api.responses.PracticeReviewResponse
import com.slouka.app.network.api.responses.PracticeSessionResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Tag

internal interface PracticeApi {
    @POST("practice/sessions/")
    suspend fun startSession(
        @Body request: StartPracticeSessionRequest,
        @Tag session: SessionTokens
    ): Response<PracticeSessionResponse>

    @GET("practice/sessions/{session_id}")
    suspend fun getSession(
        @Path("session_id") sessionId: String,
        @Tag session: SessionTokens
    ): PracticeSessionResponse

    @POST("practice/sessions/{session_id}/answers/")
    suspend fun acceptAnswer(
        @Path("session_id") sessionId: String,
        @Body request: PracticeAnswerRequest,
        @Tag session: SessionTokens
    ): PracticeReviewResponse

    @POST("practice/sessions/{session_id}/finish")
    suspend fun finishSession(
        @Path("session_id") sessionId: String,
        @Tag session: SessionTokens
    ): PracticeSessionResponse
}
