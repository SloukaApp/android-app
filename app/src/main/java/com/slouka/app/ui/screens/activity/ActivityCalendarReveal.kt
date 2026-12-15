package com.slouka.app.ui.screens.activity

import kotlin.math.roundToInt

internal class ActivityCalendarReveal(private val days: Int) {
    val duration = FadeDuration + (this.days - 1).coerceAtLeast(0) * DayDelay

    fun opacity(index: Int, progress: Float): Float {
        val fraction = ((progress * this.duration - index * DayDelay) / FadeDuration).coerceIn(0f, 1f)
        return fraction * fraction * (3f - 2f * fraction)
    }

    fun count(progress: Float): Int {
        if (progress >= 1f) return this.days
        var visible = 0f
        for (index in 0 until this.days) visible += this.opacity(index, progress)
        return visible.roundToInt()
    }

    private companion object {
        const val FadeDuration = 260
        const val DayDelay = 38
    }
}
