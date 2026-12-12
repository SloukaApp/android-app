package com.slouka.app.decks

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.slouka.app.account.crypto.SecureAccountStorage
import com.slouka.app.account.crypto.StorageCryptoEngine
import com.slouka.app.account.session.AccountDataRequests
import com.slouka.app.account.session.SessionManager
import com.slouka.app.decks.local.DecksDatabase
import com.slouka.app.decks.local.DecksLocalDataSource
import com.slouka.app.network.AuthenticationInterceptor
import com.slouka.app.network.api.AccountApi
import com.slouka.app.network.api.DecksApi
import com.slouka.app.words.WordExample
import com.slouka.app.words.WordMeaning
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.HttpException
import retrofit2.Retrofit

@RunWith(AndroidJUnit4::class)
class DecksSharingRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val contentType = "application/json".toMediaType()

    @Test
    fun updatesOwnedDeckAndReadsSharedContentWithoutCachingItAsOwned() = runBlocking<Unit> {
        withRepository(respond = { request, path ->
            when (request.method to path) {
                "GET" to "decks/" -> request.reply(200, deckPage(request, listOf("owned")))
                "PATCH" to "decks/owned" -> {
                    when (request.bodyJson()) {
                        Json.parseToJsonElement("""{"visibility":"by_link"}""") ->
                            request.reply(200, """{"id":"owned","name":"owned","visibility":"by_link"}""")
                        Json.parseToJsonElement("""{"name":"Renamed"}""") ->
                            request.reply(200, """{"id":"owned","name":"Renamed","visibility":"by_link"}""")
                        Json.parseToJsonElement("""{"name":"Private deck","visibility":"private"}""") ->
                            request.reply(200, """{"id":"owned","name":"Private deck","visibility":"private"}""")
                        else -> error("Unexpected deck patch")
                    }
                }
                "GET" to "decks/source/shared" -> request.reply(200, """{"id":"source","name":"Shared deck"}""")
                "GET" to "decks/source/shared/cards/" -> {
                    assertEquals("1", request.url.queryParameter("limit"))
                    assertEquals("2", request.url.queryParameter("offset"))
                    request.reply(200, """{"items":[{"id":"card","word":"слова"}],"total":3,"limit":1,"offset":2}""")
                }
                "GET" to "decks/source/shared/cards/card" -> request.reply(
                    200, """
                    {"id":"card","word":"слова","meanings":[{"id":"meaning","definition":"Значэнне",
                    "dictionary_name":null,"examples":[{"id":"example","text":"Прыклад"}]}]}
                    """.trimIndent()
                )
                else -> error("Unexpected request ${request.method} $path")
            }
        }) { repository ->
            val original = repository.listDecks().getOrThrow().decks.single()
            val linked = repository.changeDeckVisibility(original, DeckLinkVisibility.BY_LINK).getOrThrow()
            val renamed = repository.renameDeck(linked, "Renamed").getOrThrow()
            assertEquals(original.copy(name = "Renamed", visibility = DeckVisibility.BY_LINK), renamed)
            val edited = repository.updateDeck(renamed, "Private deck", DeckLinkVisibility.PRIVATE).getOrThrow()
            assertEquals(original.copy(name = "Private deck"), edited)
            assertEquals(SharedDeck("source", "Shared deck"), repository.getSharedDeck("source").getOrThrow())

            val card = SharedDeckCard("card", "слова")
            assertEquals(SharedDeckCardsPage(listOf(card), 3, 1, 2), repository.listSharedCards("source", 1, 2).getOrThrow())
            val detail = repository.getSharedCard("source", "card").getOrThrow()
            assertEquals(SharedDeckCardDetails(
                card, listOf(WordMeaning("Значэнне", examples = listOf(WordExample("Прыклад", "example")), id = "meaning"))
            ), detail)
            assertEquals(listOf(edited), repository.observeDecks().first())
        }
    }

    @Test
    fun cloneRefreshesTheCachedPagesWithServerCounts() = runBlocking<Unit> {
        val oldIds = (1..53).map { "owned-$it" }
        val refreshOffsets = mutableListOf<Long>()
        var copied = false
        withRepository(respond = { request, path ->
            when (request.method to path) {
                "GET" to "decks/" -> {
                    if (copied) refreshOffsets += checkNotNull(request.url.queryParameter("offset")).toLong()
                    val ids = if (copied) listOf("copy") + oldIds else oldIds
                    request.reply(200, deckPage(request, ids))
                }
                "POST" to "decks/source/clone" -> {
                    assertEquals(Json.parseToJsonElement("""{"name":"Copied"}"""), request.bodyJson())
                    check(!copied)
                    copied = true
                    request.reply(201, """{"id":"copy","name":"Copied","visibility":"private"}""")
                }
                else -> error("Unexpected request ${request.method} $path")
            }
        }) { repository ->
            repository.listDecks(limit = 50).getOrThrow()
            repository.listDecks(limit = 50, offset = 50).getOrThrow()
            val clone = repository.cloneDeck("source", "Copied").getOrThrow()
            val decks = repository.observeDecks().first()

            val expected = Deck("copy", "Copied", DeckVisibility.PRIVATE, DeckCardCounts(7, 7, 0))
            assertEquals(DeckCloneResult("copy", "Copied", DeckVisibility.PRIVATE, cachedDeck = expected), clone)
            assertEquals(listOf(0L, 50L), refreshOffsets)
            assertEquals(listOf("copy") + oldIds, decks.map(Deck::id))
            assertEquals(expected, decks.first())
        }
    }

    @Test
    fun aFailedRefreshRetainsCloneSuccessAndCanBeRetriedAsARead() = runBlocking<Unit> {
        var copies = 0
        var failRefresh = true
        withRepository(respond = { request, path ->
            when (request.method to path) {
                "POST" to "decks/source/clone" -> {
                    copies++
                    request.reply(201, """{"id":"copy","name":"Copied","visibility":"private"}""")
                }
                "GET" to "decks/" -> {
                    if (copies == 0) request.reply(200, deckPage(request, listOf("owned")))
                    else if (failRefresh) request.reply(503, """{"detail":"Unavailable"}""")
                    else request.reply(200, deckPage(request, listOf("copy", "owned")))
                }
                else -> error("Unexpected request ${request.method} $path")
            }
        }) { repository ->
            val original = repository.listDecks().getOrThrow().decks
            val clone = repository.cloneDeck("source", "Copied").getOrThrow()

            assertEquals("copy", clone.id)
            assertEquals(503, (clone.refreshError as? HttpException)?.code())
            assertNull(clone.cachedDeck)
            assertEquals(original, repository.observeDecks().first())
            failRefresh = false
            repository.listDecks(refreshCached = true).getOrThrow()
            assertEquals(listOf("copy", "owned"), repository.observeDecks().first().map(Deck::id))
            assertEquals(1, copies)
        }
    }

    private suspend fun withRepository(
        respond: (Request, String) -> Response,
        test: suspend (DecksRepository) -> Unit
    ) {
        val prefs = this.context.getSharedPreferences("deck-sharing-test-${UUID.randomUUID()}", Context.MODE_PRIVATE)
        val storage = SecureAccountStorage(StorageCryptoEngine(), prefs)
        val sessions = SessionManager { storage }.apply { saveTokens("test-access", "test-refresh") }
        val client = OkHttpClient.Builder()
            .addInterceptor(AuthenticationInterceptor(sessions))
            .addInterceptor { chain ->
                val request = chain.request()
                assertEquals("Bearer test-access", request.header("Authorization"))
                val path = request.url.encodedPath.removePrefix("/api/v1/")
                if (path == "users/me") request.reply(200, """{"id":"account"}""")
                else respond(request, path)
            }
            .build()
        val retrofit = Retrofit.Builder().baseUrl("https://decks.test/api/v1/").client(client)
            .addConverterFactory(Json.asConverterFactory(this.contentType)).build()
        val database = Room.inMemoryDatabaseBuilder(this.context, DecksDatabase::class.java).build()
        try {
            val requests = AccountDataRequests(retrofit.create(AccountApi::class.java), sessions)
            test(DecksRepository(retrofit.create(DecksApi::class.java), requests, DecksLocalDataSource(database)))
        } finally {
            database.close()
            prefs.edit().clear().apply()
        }
    }

    private fun deckPage(request: Request, ids: List<String>): String {
        val limit = checkNotNull(request.url.queryParameter("limit")).toInt()
        val offset = checkNotNull(request.url.queryParameter("offset")).toInt()
        val items = ids.drop(offset).take(limit).joinToString(",") { id ->
            val name = if (id == "copy") "Copied" else id
            """{"id":"$id","name":"$name","visibility":"private","card_counts":{"total":7,"new":7,"due":0}}"""
        }
        return """{"items":[$items],"total":${ids.size},"limit":$limit,"offset":$offset}"""
    }

    private fun Request.bodyJson() = Buffer().let {
        checkNotNull(this.body).writeTo(it)
        Json.parseToJsonElement(it.readUtf8())
    }

    private fun Request.reply(status: Int, json: String): Response = Response.Builder()
        .request(this).protocol(Protocol.HTTP_1_1).code(status).message("Mock")
        .body(json.toResponseBody(contentType)).build()
}
