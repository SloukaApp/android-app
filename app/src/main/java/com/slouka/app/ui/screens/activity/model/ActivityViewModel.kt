package com.slouka.app.ui.screens.activity.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.stats.ActivityMonth
import com.slouka.app.stats.StatsRepository
import com.slouka.app.ui.errors.errorState
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
internal class ActivityViewModel @Inject constructor(private val repository: StatsRepository) : ViewModel() {
    private val mState = MutableStateFlow(ActivityViewState())
    private var loadJob: Job? = null
    val state = this.mState.asStateFlow()

    fun onEvent(event: ActivityViewEvent) {
        if (this.state.value.error?.isWaiting == true) return
        when (event) {
            ActivityViewEvent.OPENED -> this.loadSummary()
            ActivityViewEvent.PREVIOUS_MONTH -> this.changeMonth(-1)
            ActivityViewEvent.NEXT_MONTH -> this.changeMonth(1)
            ActivityViewEvent.RETRY -> {
                val month = this.state.value.month
                if (month == null) this.loadSummary() else this.loadMonth(month)
            }
        }
    }

    private fun loadSummary() {
        this.loadJob?.cancel()
        val previous = this.state.value
        this.mState.value = ActivityViewState()
        this.loadJob = this.viewModelScope.launch {
            val summary = repository.getSummary().getOrElse { failure ->
                val error = failure.errorState(R.string.activity_summary_error)
                mState.update { it.copy(isLoading = false, error = error) }
                return@launch
            }
            val latest = ActivityMonth.fromDate(summary.streak.today)
            val month = previous.month
                ?.takeIf { previous.summary?.streak?.timezone == summary.streak.timezone }
                ?.coerceAtMost(latest) ?: latest
            mState.value = ActivityViewState(summary = summary).forMonth(month)
            fetchCalendar(month)
        }
    }

    private fun changeMonth(offset: Int) {
        val current = this.state.value
        val month = current.month?.shift(offset) ?: return
        val latest = current.latestMonth ?: return
        if (month <= latest) this.loadMonth(month)
    }

    private fun loadMonth(month: ActivityMonth) {
        this.loadJob?.cancel()
        this.mState.update { it.forMonth(month) }
        this.loadJob = this.viewModelScope.launch { fetchCalendar(month) }
    }

    private suspend fun fetchCalendar(month: ActivityMonth) {
        val result = this.repository.getCalendar(month)
        val calendar = result.getOrNull()
        val error = result.exceptionOrNull()?.errorState(R.string.activity_calendar_error)
        this.mState.update {
            if (it.month != month) it else it.copy(
                calendar = calendar,
                isLoading = false,
                error = error
            )
        }
        if (calendar == null) return

        val last = month.calendar().getActualMaximum(Calendar.DAY_OF_MONTH)
        val latest = ActivityMonth.fromDate(calendar.today)
        for (offset in listOf(-1, 1)) {
            val boundary = month.dateOf(if (offset < 0) 1 else last)
            val neighbor = month.shift(offset) ?: continue
            if (neighbor > latest || boundary !in calendar.activeDates) continue
            val adjacent = this.repository.getCalendar(neighbor).getOrNull() ?: continue
            if (adjacent.timezone != calendar.timezone || adjacent.activeDates.isEmpty()) continue
            this.mState.update {
                val current = it.calendar
                if (it.month != month || current == null) it
                else it.copy(calendar = current.copy(activeDates = current.activeDates + adjacent.activeDates))
            }
        }
    }
}
