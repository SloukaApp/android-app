package com.slouka.app.network.api

import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.slouka.app.account.session.SessionTokens
import com.slouka.app.words.toDetail
import com.slouka.app.words.toPage
import com.slouka.app.words.wordFixture
import java.util.UUID
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test
import retrofit2.Retrofit

class WordSearchApiTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun dictionaryAndTranslationUseDifferentPaginationAndSessionTaggedRoutes() = runBlocking {
        val requests = mutableListOf<Request>()
        val session = SessionTokens("access", "refresh")
        val fixtures = listOf("lookup", "detail", "lookup_empty", "translate", "translate")
        val contentType = "application/json".toMediaType()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val body = wordFixture(fixtures[requests.size])
            requests.add(request)
            Response.Builder()
                .request(request)
                .protocol(Protocol.HTTP_1_1)
                .code(200)
                .message("OK")
                .body(body.toResponseBody(contentType))
                .build()
        }.build()
        val api = Retrofit.Builder()
            .baseUrl("https://example.invalid/api/v1/")
            .client(client)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build().create(WordSearchApi::class.java)

        val result = api.words("каса́", 20, 0, session)
        val id = UUID.fromString(result.items[1].id)
        assertEquals(id, api.detail(id, session).toDetail().id)
        api.words("каса́", 20, 20, session)
        val translation = api.translate("коса", 1, session).toPage(1)
        api.translate("коса", 2, session)
        assertEquals("каса́", translation.results.single().preview)
        assertEquals(listOf(
            "/api/v1/words", "/api/v1/words/$id", "/api/v1/words", "/api/v1/translate", "/api/v1/translate"
        ), requests.map { it.url.encodedPath })
        assertEquals(listOf(
            "query=каса́&limit=20&offset=0", null, "query=каса́&limit=20&offset=20", "query=коса&page=1", "query=коса&page=2"
        ), requests.map { it.url.query })
        requests.forEach { assertSame(session, it.tag(SessionTokens::class.java)) }
    }
}
