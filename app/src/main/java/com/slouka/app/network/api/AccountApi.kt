package com.slouka.app.network.api

import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.requests.PasswordChangeRequest
import com.slouka.app.network.api.responses.AccountIdentityResponse
import com.slouka.app.network.api.responses.DevicesResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.Tag

internal interface AccountApi {
    @GET("users/me")
    suspend fun accountIdentity(@Tag session: SessionTokens): AccountIdentityResponse

    @GET("auth/devices")
    suspend fun devices(
        @Query("limit") limit: Int,
        @Query("offset") offset: Int,
        @Tag session: SessionTokens
    ): DevicesResponse

    @DELETE("auth/devices/{device_id}")
    suspend fun revokeDevice(@Path("device_id") deviceId: String, @Tag session: SessionTokens)

    @POST("auth/logout")
    suspend fun logout(@Tag session: SessionTokens)

    @POST("auth/logout-everywhere")
    suspend fun logoutEverywhere(@Tag session: SessionTokens)

    @POST("auth/password")
    suspend fun changePassword(@Body req: PasswordChangeRequest, @Tag session: SessionTokens)
}
