package com.slouka.app.stats.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import com.slouka.app.stats.ActivityCalendar
import kotlinx.serialization.json.Json

@Entity(tableName = "activity_months", primaryKeys = ["account_id", "year", "month"])
internal data class ActivityMonthEntity(
    @ColumnInfo(name = "account_id")
    val accountId: String,
    val year: Int,
    val month: Int,
    val timezone: String,
    @ColumnInfo(name = "active_dates_json")
    val activeDatesJson: String,
    @ColumnInfo(name = "saved_at")
    val savedAt: Long
) {
    fun calendar(today: String) = ActivityCalendar(today, this.timezone, Json.decodeFromString<Set<String>>(this.activeDatesJson))
}
