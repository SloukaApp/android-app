package com.slouka.app.network

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.slouka.app.BuildConfig
import com.slouka.app.diagnostics.RequestJournal
import com.slouka.app.network.api.AccountApi
import com.slouka.app.network.api.AuthenticationApi
import com.slouka.app.network.api.DecksApi
import com.slouka.app.network.api.PracticeApi
import com.slouka.app.network.api.StatsApi
import com.slouka.app.network.api.WordSearchApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton
import kotlinx.serialization.json.Json
import okhttp3.EventListener
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.Retrofit

internal const val SloukaApiBaseUrl = "https://api.slouka.csmmark.me/api/v1/"

@Module
@InstallIn(SingletonComponent::class)
class NetworkModule {
    companion object {
        private val mNetworkJson = Json { ignoreUnknownKeys = true }

        private val contentType = "application/json".toMediaType()
    }

    @Provides
    @Singleton
    internal fun provideRetrofit(
        journal: RequestJournal,
        authenticationInterceptor: AuthenticationInterceptor,
        tokenAuthenticator: TokenAuthenticator
    ): Retrofit {
        val client = OkHttpClient.Builder()
            .addInterceptor(journal)
            .addInterceptor(authenticationInterceptor)
            .authenticator(tokenAuthenticator)
        if (BuildConfig.AUTH_DIAGNOSTICS || BuildConfig.API_DIAGNOSTICS) {
            client.eventListenerFactory { call ->
                when {
                    BuildConfig.AUTH_DIAGNOSTICS && call.request().url.encodedPath.endsWith("/auth/logout") ->
                        AuthenticationDiagnostics()
                    BuildConfig.API_DIAGNOSTICS -> ApiRequestDiagnostics.forCall(call) ?: EventListener.NONE
                    else -> EventListener.NONE
                }
            }
        }
        return this.buildRetrofit(client.build())
    }

    @Provides
    @Singleton
    internal fun provideAuthenticationApi(journal: RequestJournal): AuthenticationApi {
        val client = OkHttpClient.Builder().addInterceptor(journal)
        if (BuildConfig.AUTH_DIAGNOSTICS) {
            client.eventListenerFactory { AuthenticationDiagnostics() }
        }
        return this.buildRetrofit(client.build()).create(AuthenticationApi::class.java)
    }

    @Provides
    @Singleton
    internal fun provideAccountApi(retrofit: Retrofit): AccountApi {
        return retrofit.create(AccountApi::class.java)
    }

    @Provides
    @Singleton
    internal fun provideDecksApi(retrofit: Retrofit): DecksApi {
        return retrofit.create(DecksApi::class.java)
    }

    @Provides
    @Singleton
    internal fun providePracticeApi(retrofit: Retrofit): PracticeApi {
        return retrofit.create(PracticeApi::class.java)
    }

    @Provides
    @Singleton
    internal fun provideStatsApi(retrofit: Retrofit): StatsApi {
        return retrofit.create(StatsApi::class.java)
    }

    @Provides
    @Singleton
    internal fun provideWordSearchApi(retrofit: Retrofit): WordSearchApi {
        return retrofit.create(WordSearchApi::class.java)
    }

    private fun buildRetrofit(client: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(SloukaApiBaseUrl)
            .client(client)
            .addConverterFactory(mNetworkJson.asConverterFactory(contentType))
            .build()
    }
}
