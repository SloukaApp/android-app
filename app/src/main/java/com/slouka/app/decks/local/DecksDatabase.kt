package com.slouka.app.decks.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.slouka.app.practice.local.PracticeAnswerEntity
import com.slouka.app.practice.local.PracticeDao
import com.slouka.app.practice.local.PracticeSessionCardEntity
import com.slouka.app.practice.local.PracticeSessionEntity
import com.slouka.app.stats.local.ActivityMonthEntity
import com.slouka.app.stats.local.StatsDao
import com.slouka.app.stats.local.StatsEntity

@Database(
    entities = [
        DeckEntity::class, CardEntity::class, CardMeaningEntity::class, CardExampleEntity::class,
        PracticeSessionEntity::class, PracticeSessionCardEntity::class, PracticeAnswerEntity::class,
        StatsEntity::class, ActivityMonthEntity::class
    ],
    version = 3,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 2, to = 3)],
    exportSchema = true
)
internal abstract class DecksDatabase : RoomDatabase() {
    abstract fun decksDao(): DecksDao
    abstract fun statsDao(): StatsDao
    abstract fun practiceDao(): PracticeDao
}
