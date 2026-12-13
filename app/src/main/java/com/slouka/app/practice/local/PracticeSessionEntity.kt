package com.slouka.app.practice.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import com.slouka.app.practice.PracticeFinishReason
import com.slouka.app.practice.PracticeMode

@Entity(
    tableName = "practice_sessions",
    primaryKeys = ["account_id", "id"],
    indices = [Index("account_id", "deck_id", "mode", "finished_at")]
)
internal data class PracticeSessionEntity(
    @ColumnInfo(name = "account_id")
    val accountId: String,
    val id: String,
    @ColumnInfo(name = "deck_id")
    val deckId: String?,
    val mode: PracticeMode,
    @ColumnInfo(name = "started_at")
    val startedAt: String,
    @ColumnInfo(name = "finished_at")
    val finishedAt: String?,
    @ColumnInfo(name = "finish_reason")
    val finishReason: PracticeFinishReason?,
    val answered: Int,
    val successful: Int
)
