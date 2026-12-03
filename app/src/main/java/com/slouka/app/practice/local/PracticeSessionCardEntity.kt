package com.slouka.app.practice.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "practice_session_cards",
    primaryKeys = ["account_id", "session_id", "id"],
    foreignKeys = [ForeignKey(
        entity = PracticeSessionEntity::class,
        parentColumns = ["account_id", "id"],
        childColumns = ["account_id", "session_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("account_id", "session_id", "position")]
)
internal data class PracticeSessionCardEntity(
    @ColumnInfo(name = "account_id")
    val accountId: String,
    @ColumnInfo(name = "session_id")
    val sessionId: String,
    val id: String,
    @ColumnInfo(name = "original_card_id")
    val originalCardId: String,
    @ColumnInfo(name = "card_id")
    val cardId: String?,
    val position: Int,
    val grade: Int?,
    val word: String?,
    @ColumnInfo(name = "definitions_json")
    val definitionsJson: String?
)
