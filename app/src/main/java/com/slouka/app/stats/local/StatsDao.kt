package com.slouka.app.stats.local

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert

@Dao
internal interface StatsDao {
    @Query("SELECT * FROM stats WHERE account_id = :accountId")
    suspend fun stats(accountId: String): StatsEntity?

    @Query("SELECT * FROM activity_months WHERE account_id = :accountId AND year = :year AND month = :month")
    suspend fun month(accountId: String, year: Int, month: Int): ActivityMonthEntity?

    @Upsert
    suspend fun saveStats(stats: StatsEntity)

    @Upsert
    suspend fun saveMonth(month: ActivityMonthEntity)

    @Query("""
        UPDATE stats SET best_streak = NULL, reviews_this_week = NULL, reviews_this_month = NULL,
            saved_at = CASE WHEN active_today THEN saved_at ELSE 0 END
        WHERE account_id = :accountId
    """)
    suspend fun invalidateSummary(accountId: String)

    @Query("""
        DELETE FROM activity_months WHERE account_id = :accountId
        AND printf('%04d-%02d', year, month) = (SELECT substr(today, 1, 7) FROM stats WHERE account_id = :accountId)
    """)
    suspend fun deleteCurrentMonth(accountId: String)

    @Transaction
    suspend fun invalidateAfterReview(accountId: String) {
        this.invalidateSummary(accountId)
        this.deleteCurrentMonth(accountId)
    }

    @Query("DELETE FROM stats WHERE account_id = :accountId")
    suspend fun deleteStats(accountId: String)

    @Query("DELETE FROM activity_months WHERE account_id = :accountId")
    suspend fun deleteMonths(accountId: String)

    @Transaction
    suspend fun clear(accountId: String) {
        this.deleteStats(accountId)
        this.deleteMonths(accountId)
    }
}
