package com.slouka.app.stats.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import com.slouka.app.stats.StatsSummary
import com.slouka.app.stats.StreakSnapshot
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

@Entity(tableName = "stats", primaryKeys = ["account_id"])
internal data class StatsEntity(
    @ColumnInfo(name = "account_id")
    val accountId: String,
    val days: Int,
    @ColumnInfo(name = "active_today")
    val activeToday: Boolean,
    val today: String,
    val timezone: String,
    @ColumnInfo(name = "saved_at")
    val savedAt: Long,
    @ColumnInfo(name = "best_streak")
    val bestStreak: Int? = null,
    @ColumnInfo(name = "reviews_this_week")
    val reviewsThisWeek: Int? = null,
    @ColumnInfo(name = "reviews_this_month")
    val reviewsThisMonth: Int? = null
) {
    fun streak() = StreakSnapshot(this.days, this.activeToday, this.today, this.timezone)

    fun summary(): StatsSummary? = if (this.bestStreak != null && this.reviewsThisWeek != null && this.reviewsThisMonth != null) {
        StatsSummary(this.streak(), this.bestStreak, this.reviewsThisWeek, this.reviewsThisMonth)
    } else null

    fun isFresh(now: Instant): Boolean = isRecent(this.savedAt, now) && this.streak().isCurrentDay(now)

    companion object {
        fun isRecent(savedAt: Long, now: Instant): Boolean =
            now.toEpochMilliseconds() - savedAt in 0 until 30.minutes.inWholeMilliseconds
    }
}
