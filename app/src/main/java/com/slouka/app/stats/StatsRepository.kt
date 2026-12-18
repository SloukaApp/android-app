package com.slouka.app.stats

import com.slouka.app.account.session.AccountDataRequests
import com.slouka.app.account.session.SessionTokens
import com.slouka.app.network.api.StatsApi
import com.slouka.app.stats.local.ActivityMonthEntity
import com.slouka.app.stats.local.StatsEntity
import com.slouka.app.stats.local.StatsLocalDataSource
import java.io.IOException
import javax.inject.Inject
import kotlin.time.Clock
import kotlinx.serialization.json.Json

class StatsRepository @Inject internal constructor(
    private val api: StatsApi,
    private val requests: AccountDataRequests,
    private val local: StatsLocalDataSource
) {
    internal suspend fun getStreak(refresh: Boolean = false): Result<StreakSnapshot> =
        this.getStats(summary = false, refresh = refresh).map { it.streak() }

    internal suspend fun getSummary(): Result<StatsSummary> = this.getStats(summary = true).mapCatching { checkNotNull(it.summary()) }

    private suspend fun getStats(summary: Boolean, refresh: Boolean = false): Result<StatsEntity> = this.requests.request { session, accountId ->
        val cached = this.local.dao.stats(accountId)?.takeIf { !summary || it.summary() != null }
        val now = Clock.System.now()
        if (!refresh && cached != null && cached.isFresh(now)) return@request cached

        val updated = try {
            this.fetchStats(session, accountId, summary)
        } catch (failure: IOException) {
            this.requests.checkSession(session)
            return@request cached?.takeIf { it.savedAt > 0 && it.streak().isCurrentDay(now) } ?: throw failure
        }
        this.requests.save(session) { this.local.saveStats(updated) }
        updated
    }

    private suspend fun fetchStats(session: SessionTokens, accountId: String, summary: Boolean): StatsEntity {
        if (summary) {
            val response = this.api.getSummary(session)
            return StatsEntity(
                accountId, response.days, response.activeToday, response.today, response.timezone,
                Clock.System.now().toEpochMilliseconds(), response.bestStreak, response.reviewsThisWeek, response.reviewsThisMonth
            )
        }
        val response = this.api.getStreak(session)
        return StatsEntity(
            accountId, response.days, response.activeToday, response.today, response.timezone, Clock.System.now().toEpochMilliseconds()
        )
    }

    internal suspend fun getCalendar(month: ActivityMonth): Result<ActivityCalendar> = this.requests.request { session, accountId ->
        val stats = this.local.dao.stats(accountId)
        val cached = this.local.dao.month(accountId, month.year, month.month)?.takeIf { it.timezone == stats?.timezone }
        if (cached != null && stats != null) {
            val calendar = cached.calendar(stats.today)
            if (month < ActivityMonth.fromDate(stats.today) ||
                (StatsEntity.isRecent(cached.savedAt, Clock.System.now()) && stats.activeToday == (stats.today in calendar.activeDates))
            ) return@request calendar
        }

        val response = try {
            this.api.getCalendar(month.year, month.month, session)
        } catch (failure: IOException) {
            this.requests.checkSession(session)
            if (cached != null && stats != null) return@request cached.calendar(stats.today)
            throw failure
        }
        check(response.year == month.year && response.month == month.month)
        val saved = ActivityMonthEntity(
            accountId, month.year, month.month, response.timezone,
            Json.encodeToString(response.activeDates), Clock.System.now().toEpochMilliseconds()
        )
        this.requests.save(session) { this.local.dao.saveMonth(saved) }
        ActivityCalendar(response.today, response.timezone, response.activeDates.toSet())
    }
}
