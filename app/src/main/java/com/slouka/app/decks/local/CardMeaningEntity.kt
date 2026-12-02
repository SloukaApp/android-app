package com.slouka.app.decks.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "card_meanings",
    primaryKeys = ["account_id", "id"],
    foreignKeys = [ForeignKey(
        entity = CardEntity::class,
        parentColumns = ["account_id", "id"],
        childColumns = ["account_id", "card_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("account_id", "card_id", "position")]
)
internal data class CardMeaningEntity(
    @ColumnInfo(name = "account_id")
    val accountId: String,
    val id: String,
    @ColumnInfo(name = "card_id")
    val cardId: String,
    val definition: String,
    @ColumnInfo(name = "dictionary_name")
    val dictionaryName: String?,
    val position: Int
)
