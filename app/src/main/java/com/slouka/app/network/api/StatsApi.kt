package com.slouka.app.network.api

import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.responses.ActivityCalendarResponse
import com.slouka.app.network.api.responses.CurrentStreakResponse
import com.slouka.app.network.api.responses.StatsSummaryResponse
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Tag

internal interface StatsApi {
    @GET("stats/streak")
    suspend fun getStreak(@Tag session: SessionTokens): CurrentStreakResponse

    @GET("stats/calendar")
    suspend fun getCalendar(
        @Query("year") year: Int,
        @Query("month") month: Int,
        @Tag session: SessionTokens
    ): ActivityCalendarResponse

    @GET("stats/summary")
    suspend fun getSummary(@Tag session: SessionTokens): StatsSummaryResponse
}
