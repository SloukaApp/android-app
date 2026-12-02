package com.slouka.app.decks.local

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal class DecksStorageModule {
    @Provides
    @Singleton
    fun provideDecksDatabase(@ApplicationContext context: Context): DecksDatabase =
        Room.databaseBuilder(context, DecksDatabase::class.java, "decks.db").build()
}
