package com.slouka.app.practice

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import com.slouka.app.account.crypto.SecureAccountStorage
import com.slouka.app.account.crypto.StorageCryptoEngine
import com.slouka.app.account.session.AccountDataRequests
import com.slouka.app.account.session.SessionManager
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckCardDetails
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.decks.local.DecksDatabase
import com.slouka.app.decks.local.DecksLocalDataSource
import com.slouka.app.network.api.AccountApi
import com.slouka.app.network.api.DecksApi
import com.slouka.app.network.api.PracticeApi
import com.slouka.app.practice.local.PracticeLocalDataSource
import com.slouka.app.ui.screens.practice.model.PracticeViewEvent
import com.slouka.app.ui.screens.practice.model.PracticeViewModel
import com.slouka.app.words.WordMeaning
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Retrofit

@RunWith(AndroidJUnit4::class)
class PracticeRepositoryTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = this.instrumentation.targetContext

    @Test
    fun migratesCacheAndRetriesWithSameEventIdAfterReopeningRoom() = runBlocking<Unit> {
        val mock = PracticeMockInterceptor()
        val name = "practice-test-${UUID.randomUUID()}.db"
        val requests = makeRequests(mock)
        val details = DeckCardDetails(
            DeckCard(mock.cardId, "яблык", isNew = true),
            listOf(WordMeaning("Плод яблыні.", id = "test-meaning")),
            "Private note"
        )
        createVersionOne(name, mock)
        try {
            openDatabase(name).useDatabase { database ->
                val decks = DecksLocalDataSource(database)
                assertEquals(mock.deckId, decks.observeDecks(mock.accountId).first().single().id)
                decks.saveCardDetails(mock.accountId, mock.deckId, details)
                val repository = requests.first.practiceRepository(requests.second, database)
                val session = checkNotNull(repository.startSession(mock.deckId, PracticeMode.FORWARD).getOrThrow())
                assertEquals(PracticeMode.FORWARD, session.mode)
                mock.loseRequest = true
                assertTrue(repository.submitAnswer(session.id, mock.sessionCardId, ReviewGrade.GOOD).isFailure)
            }
            openDatabase(name).useDatabase { database ->
                val repository = requests.first.practiceRepository(requests.second, database)
                val active = checkNotNull(repository.observeActiveSession(mock.deckId, PracticeMode.FORWARD).first())
                assertEquals(ReviewGrade.GOOD, active.cards.single().pendingGrade)
                val answer = repository.submitAnswer(active.id, mock.sessionCardId, ReviewGrade.GOOD).getOrThrow()
                assertEquals(ReviewGrade.GOOD, answer.grade)
                assertEquals("2026-12-03T12:01:00Z", answer.acceptedAt.toString())
                assertEquals(2, mock.requests.size)
                assertEquals(mock.requests.first(), mock.requests.last())
                val completed = checkNotNull(repository.observeSession(active.id).first())
                assertEquals(1, completed.answered)
                assertEquals(1, completed.successful)
                assertEquals(PracticeFinishReason.COMPLETED, completed.finishReason)

                val cached = checkNotNull(DecksLocalDataSource(database).observeCardDetails(mock.accountId, mock.deckId, mock.cardId).first())
                assertEquals(1, cached.card.repetitions)
                assertEquals(details.note, cached.note)
                assertEquals(details.meanings, cached.meanings)
                assertEquals(PracticeFinishReason.COMPLETED, repository.finishSession(active.id).getOrThrow().finishReason)
                assertNull(repository.observeActiveSession(mock.deckId, PracticeMode.FORWARD).first())
                assertNull(repository.startSession(mock.deckId, PracticeMode.REVERSE).getOrThrow())
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun resumesReverseSessionAfterLostResponseWithoutPostingAgain() = runBlocking<Unit> {
        val mock = PracticeMockInterceptor()
        val requests = makeRequests(mock)
        val name = "practice-test-${UUID.randomUUID()}.db"
        createVersionOne(name, mock)
        try {
            openDatabase(name).useDatabase { database ->
                val decks = DecksLocalDataSource(database)
                decks.saveCards(mock.accountId, mock.deckId, listOf(DeckCard(mock.cardId, "яблык", isNew = true)), 0L, complete = true)
                val repository = requests.first.practiceRepository(requests.second, database)
                val session = checkNotNull(repository.startSession(mock.deckId, PracticeMode.REVERSE).getOrThrow())
                assertEquals(PracticeMode.REVERSE, session.mode)
                assertEquals(listOf("Плод яблыні."), session.cards.single().content?.definitions)
                mock.loseResponse = true
                assertTrue(repository.submitAnswer(session.id, mock.sessionCardId, ReviewGrade.EASY).isFailure)
            }
            openDatabase(name).useDatabase { database ->
                val repository = requests.first.practiceRepository(requests.second, database)
                val session = checkNotNull(repository.observeActiveSession(mock.deckId, PracticeMode.REVERSE).first())
                val restored = repository.resumeSession(session.id).getOrThrow()
                assertEquals(ReviewGrade.EASY, restored.cards.single().grade)
                assertNull(restored.cards.single().pendingGrade)
                val answer = repository.submitAnswer(session.id, mock.sessionCardId, ReviewGrade.EASY).getOrThrow()
                assertEquals(ReviewGrade.EASY, answer.grade)
                assertNull(answer.acceptedAt)
                assertEquals(1, mock.requests.size)
                val cached = DecksLocalDataSource(database).observeCards(mock.accountId, mock.deckId).first().single()
                assertEquals("2026-12-04T12:00:00Z", cached.nextReviewAt)
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun retriesPendingAnswerAfterInterruptedSession() = runBlocking<Unit> {
        val mock = PracticeMockInterceptor()
        val (retrofit, requests) = makeRequests(mock)
        Room.inMemoryDatabaseBuilder(context, DecksDatabase::class.java).build().useDatabase { database ->
            val repository = retrofit.practiceRepository(requests, database)
            val session = checkNotNull(repository.startSession(mock.deckId, PracticeMode.FORWARD).getOrThrow())
            mock.loseRequest = true
            assertTrue(repository.submitAnswer(session.id, mock.sessionCardId, ReviewGrade.HARD).isFailure)

            val interrupted = repository.finishSession(session.id).getOrThrow()
            assertEquals(PracticeFinishReason.INTERRUPTED, interrupted.finishReason)
            assertEquals(ReviewGrade.HARD, interrupted.cards.single().pendingGrade)
            assertEquals(ReviewGrade.HARD, repository.submitAnswer(session.id, mock.sessionCardId, ReviewGrade.HARD).getOrThrow().grade)
            assertEquals(2, mock.requests.size)
            assertEquals(mock.requests.first(), mock.requests.last())
            assertEquals(PracticeFinishReason.INTERRUPTED, repository.observeSession(session.id).first()?.finishReason)
        }
    }

    @Test
    fun pauseResumesAndEarlyFinishKeepsOnlyConfirmedRatingsAfterRetry() = runBlocking<Unit> {
        val mock = PracticeMockInterceptor().apply { includeSecondCard = true }
        val (retrofit, requests) = makeRequests(mock)
        val deck = Deck(mock.deckId, "Test", DeckVisibility.PRIVATE, DeckCardCounts(2, 2, 0))
        Room.inMemoryDatabaseBuilder(context, DecksDatabase::class.java).build().useDatabase { database ->
            val repository = retrofit.practiceRepository(requests, database)
            val model = PracticeViewModel(repository, SavedStateHandle())
            suspend fun send(vararg events: PracticeViewEvent) = withContext(Dispatchers.Main) {
                events.forEach(model::onEvent)
            }
            try {
                withTimeout(10_000) {
                    send(PracticeViewEvent.DeckSelected(deck), PracticeViewEvent.ModeSelected(PracticeMode.REVERSE), PracticeViewEvent.Start)
                    model.state.first { it.run?.canFinish == true }
                    send(PracticeViewEvent.RequestFinish, PracticeViewEvent.DismissFinish)
                    assertNull(model.state.value.run?.finishConfirmation)
                    assertEquals(0, mock.finishRequests)

                    send(PracticeViewEvent.Rated(ReviewGrade.GOOD))
                    model.state.first { it.run?.canAdvance == true }
                    send(PracticeViewEvent.Dismiss, PracticeViewEvent.Closed)
                    assertEquals(0, mock.finishRequests)
                    send(PracticeViewEvent.Start)
                    model.state.first { it.run?.cardId == "second" }

                    mock.loseFinishResponse = true
                    send(PracticeViewEvent.RequestFinish, PracticeViewEvent.ConfirmFinish, PracticeViewEvent.ConfirmFinish)
                    model.state.first { it.run?.finishConfirmation?.error != null }
                    assertEquals(1, mock.finishRequests)
                    assertEquals("second", model.state.value.run?.cardId)
                    send(PracticeViewEvent.ConfirmFinish)
                    val result = model.state.first {
                        it.run?.session?.finishReason == PracticeFinishReason.INTERRUPTED &&
                            it.run.finishConfirmation == null && !it.hasActiveSession
                    }
                    assertNull(result.run?.card)
                    val session = checkNotNull(result.run?.session)
                    assertEquals(1, session.answered)
                    assertEquals(1, session.successful)
                    assertEquals(ReviewGrade.GOOD, session.cards.first().grade)
                    assertNull(session.cards.last().grade)
                    assertEquals(2, mock.finishRequests)
                    assertNull(repository.observeActiveSession(deck.id, PracticeMode.REVERSE).first())
                }
            } finally {
                model.viewModelScope.cancel()
            }
        }
    }

    private fun makeRequests(mock: PracticeMockInterceptor): Pair<Retrofit, AccountDataRequests> {
        val retrofit = Retrofit.Builder()
            .baseUrl("https://practice.test/api/v1/")
            .client(OkHttpClient.Builder().addInterceptor(mock).build())
            .addConverterFactory(Json.asConverterFactory("application/json".toMediaType()))
            .build()
        val prefs = this.context.getSharedPreferences("practice-test-${UUID.randomUUID()}", Context.MODE_PRIVATE)
        val storage = SecureAccountStorage(StorageCryptoEngine(), prefs)
        val session = SessionManager { storage }.apply { saveTokens("test-access", "test-refresh") }
        return retrofit to AccountDataRequests(retrofit.create(AccountApi::class.java), session)
    }

    private fun Retrofit.practiceRepository(requests: AccountDataRequests, database: DecksDatabase) = PracticeRepository(
        this.create(PracticeApi::class.java), this.create(DecksApi::class.java), requests, PracticeLocalDataSource(database)
    )

    private fun createVersionOne(name: String, mock: PracticeMockInterceptor) {
        val schema = this.instrumentation.context.assets.open("com.slouka.app.decks.local.DecksDatabase/1.json")
            .bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        val file = this.context.getDatabasePath(name)
        file.parentFile?.mkdirs()
        SQLiteDatabase.openOrCreateDatabase(file, null).use { database ->
            val entities = schema.getJSONArray("entities")
            for (index in 0 until entities.length()) {
                val entity = entities.getJSONObject(index)
                val table = entity.getString("tableName")
                database.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                val indices = entity.optJSONArray("indices") ?: continue
                for (position in 0 until indices.length()) {
                    database.execSQL(indices.getJSONObject(position).getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setup = schema.getJSONArray("setupQueries")
            for (index in 0 until setup.length()) database.execSQL(setup.getString(index))
            database.execSQL(
                "INSERT INTO decks (account_id, id, name, visibility, total_cards, new_cards, due_cards) VALUES (?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any>(mock.accountId, mock.deckId, "Test deck", "PRIVATE", 1, 1, 0)
            )
            database.version = 1
        }
    }

    private fun openDatabase(name: String) = Room.databaseBuilder(this.context, DecksDatabase::class.java, name).build()

    private suspend fun DecksDatabase.useDatabase(test: suspend (DecksDatabase) -> Unit) {
        try {
            test(this)
        } finally {
            this.close()
        }
    }
}
