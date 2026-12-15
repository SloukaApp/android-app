package com.slouka.app.stats.local

import androidx.room.withTransaction
import com.slouka.app.decks.local.DecksDatabase
import javax.inject.Inject

internal class StatsLocalDataSource @Inject constructor(private val database: DecksDatabase) {
    val dao = this.database.statsDao()

    suspend fun saveStats(stats: StatsEntity) = this.database.withTransaction {
        val previous = dao.stats(stats.accountId)
        if (previous != null && previous.timezone != stats.timezone) {
            dao.deleteMonths(stats.accountId)
        }
        dao.saveStats(stats)
    }
}
