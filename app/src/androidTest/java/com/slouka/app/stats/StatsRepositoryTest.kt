package com.slouka.app.stats

import android.content.Context
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.slouka.app.account.crypto.SecureAccountStorage
import com.slouka.app.account.crypto.StorageCryptoEngine
import com.slouka.app.account.session.AccountDataRequests
import com.slouka.app.account.session.SessionManager
import com.slouka.app.account.session.SessionTokens
import com.slouka.app.decks.local.DecksDatabase
import com.slouka.app.network.api.AccountApi
import com.slouka.app.network.api.StatsApi
import com.slouka.app.network.api.responses.ActivityCalendarResponse
import com.slouka.app.network.api.responses.CurrentStreakResponse
import com.slouka.app.network.api.responses.StatsSummaryResponse
import com.slouka.app.stats.local.StatsLocalDataSource
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import retrofit2.Retrofit

@RunWith(AndroidJUnit4::class)
internal class StatsRepositoryTest : StatsApi {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val name = "stats-test-${UUID.randomUUID()}"
    private val prefs = this.context.getSharedPreferences(this.name, Context.MODE_PRIVATE)
    private val storage = SecureAccountStorage(StorageCryptoEngine(), this.prefs)
    private val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())
    private val month = ActivityMonth.fromDate(this.today)
    private var active = false
    private var calls = 0

    @Test
    fun cachesAcrossRestartsAndInvalidatesOnlyTheAffectedAccount() = runBlocking<Unit> {
        try {
            val previous = checkNotNull(month.shift(-1))
            withDatabase { database ->
                val repository = repository(database, "first")
                repository.getSummary().getOrThrow()
                repository.getCalendar(month).getOrThrow()
                repository.getCalendar(previous).getOrThrow()
                assertEquals(3, calls)
            }
            withDatabase { database ->
                val repository = repository(database, "first")
                repository.getStreak().getOrThrow()
                repository.getSummary().getOrThrow()
                repository.getCalendar(month).getOrThrow()
                repository.getCalendar(previous).getOrThrow()
                assertEquals(3, calls)

                repository(database, "second").getSummary().getOrThrow()
                assertEquals(4, calls)
                active = true
                database.statsDao().invalidateAfterReview("first")
                assertTrue(repository.getStreak().getOrThrow().activeToday)
                assertEquals(1, repository.getSummary().getOrThrow().reviewsThisMonth)
                assertTrue(today in repository.getCalendar(month).getOrThrow().activeDates)
                repository.getCalendar(previous).getOrThrow()
                assertEquals(7, calls)

                database.statsDao().clear("first")
                repository(database, "second").getSummary().getOrThrow()
                assertEquals(7, calls)
                repository.getSummary().getOrThrow()
                repository.getCalendar(previous).getOrThrow()
                assertEquals(9, calls)
            }
        } finally {
            context.deleteDatabase(name)
            prefs.edit().clear().commit()
        }
    }

    private fun repository(database: DecksDatabase, accountId: String): StatsRepository {
        val session = SessionManager { storage }.apply {
            saveTokens("test-access", "test-refresh")
            rememberAccountId(checkNotNull(getTokens()), accountId)
        }
        val api = Retrofit.Builder().baseUrl("https://stats.test/").build().create(AccountApi::class.java)
        return StatsRepository(this, AccountDataRequests(api, session), StatsLocalDataSource(database))
    }

    private suspend fun withDatabase(block: suspend (DecksDatabase) -> Unit) {
        val database = Room.databaseBuilder(this.context, DecksDatabase::class.java, this.name).build()
        try {
            block(database)
        } finally {
            database.close()
        }
    }

    override suspend fun getStreak(session: SessionTokens): CurrentStreakResponse {
        this.calls++
        return CurrentStreakResponse(if (this.active) 1 else 0, this.active, this.today, "UTC")
    }

    override suspend fun getSummary(session: SessionTokens): StatsSummaryResponse {
        this.calls++
        val count = if (this.active) 1 else 0
        return StatsSummaryResponse(count, this.active, this.today, "UTC", count, count, count)
    }

    override suspend fun getCalendar(year: Int, month: Int, session: SessionTokens): ActivityCalendarResponse {
        this.calls++
        val dates = if (this.active && ActivityMonth(year, month) == this.month) listOf(this.today) else emptyList()
        return ActivityCalendarResponse(year, month, this.today, "UTC", dates)
    }
}
