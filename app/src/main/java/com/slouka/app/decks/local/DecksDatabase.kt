package com.slouka.app.decks.local

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RoomDatabase
import com.slouka.app.practice.local.PracticeAnswerEntity
import com.slouka.app.practice.local.PracticeDao
import com.slouka.app.practice.local.PracticeSessionCardEntity
import com.slouka.app.practice.local.PracticeSessionEntity

@Database(
    entities = [
        DeckEntity::class, CardEntity::class, CardMeaningEntity::class, CardExampleEntity::class,
        PracticeSessionEntity::class, PracticeSessionCardEntity::class, PracticeAnswerEntity::class
    ],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true
)
internal abstract class DecksDatabase : RoomDatabase() {
    abstract fun decksDao(): DecksDao
    abstract fun practiceDao(): PracticeDao
}
