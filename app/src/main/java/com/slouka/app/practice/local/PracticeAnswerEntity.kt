package com.slouka.app.practice.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "practice_answers",
    primaryKeys = ["account_id", "session_id", "session_card_id"],
    foreignKeys = [ForeignKey(
        entity = PracticeSessionEntity::class,
        parentColumns = ["account_id", "id"],
        childColumns = ["account_id", "session_id"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index("account_id", "event_id", unique = true)]
)
internal data class PracticeAnswerEntity(
    @ColumnInfo(name = "account_id")
    val accountId: String,
    @ColumnInfo(name = "session_id")
    val sessionId: String,
    @ColumnInfo(name = "session_card_id")
    val sessionCardId: String,
    @ColumnInfo(name = "event_id")
    val eventId: String,
    val grade: Int,
    @ColumnInfo(name = "is_confirmed")
    val isConfirmed: Boolean = false,
    @ColumnInfo(name = "accepted_at")
    val acceptedAt: String? = null
)
