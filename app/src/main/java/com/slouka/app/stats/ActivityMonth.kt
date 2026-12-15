package com.slouka.app.stats

import java.util.Calendar
import java.util.Date
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

internal data class ActivityMonth(val year: Int, val month: Int) : Comparable<ActivityMonth> {
    init {
        require(year in 1..9999 && month in 1..12)
    }

    private val index: Int get() = (this.year - 1) * 12 + this.month - 1

    override fun compareTo(other: ActivityMonth): Int = this.index.compareTo(other.index)

    fun shift(months: Int): ActivityMonth? {
        val index = this.index + months
        return if (index in 0 until 9999 * 12) ActivityMonth(index / 12 + 1, index % 12 + 1) else null
    }

    fun calendar(): Calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"), Locale.ROOT).apply {
        gregorianChange = Date(Long.MIN_VALUE)
        clear()
        set(this@ActivityMonth.year, this@ActivityMonth.month - 1, 1)
    }

    fun dateOf(day: Int): String = String.format(Locale.ROOT, "%04d-%02d-%02d", this.year, this.month, day)

    companion object {
        fun fromDate(date: String): ActivityMonth = ActivityMonth(
            year = date.substring(0, 4).toInt(),
            month = date.substring(5, 7).toInt()
        )
    }
}
