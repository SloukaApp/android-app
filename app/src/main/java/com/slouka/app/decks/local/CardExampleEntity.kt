package com.slouka.app.decks.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "card_examples",
    primaryKeys = ["account_id", "id"],
    foreignKeys = [ForeignKey(
        entity = CardMeaningEntity::class,
        parentColumns = ["account_id", "id"],
        childColumns = ["account_id", "meaning_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("account_id", "meaning_id", "position")]
)
internal data class CardExampleEntity(
    @ColumnInfo(name = "account_id")
    val accountId: String,
    val id: String,
    @ColumnInfo(name = "meaning_id")
    val meaningId: String,
    val text: String,
    val position: Int
)
