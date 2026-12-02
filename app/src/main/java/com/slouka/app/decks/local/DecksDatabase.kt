package com.slouka.app.decks.local

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [DeckEntity::class, CardEntity::class, CardMeaningEntity::class, CardExampleEntity::class],
    version = 1,
    exportSchema = true
)
internal abstract class DecksDatabase : RoomDatabase() {
    abstract fun decksDao(): DecksDao
}
