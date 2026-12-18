package com.slouka.app.ui.screens.account.timezone.model

internal sealed interface TimezoneViewEvent {
    data class QueryChanged(val query: String) : TimezoneViewEvent
    data class SortChanged(val sort: TimezoneSort) : TimezoneViewEvent
    data class Selected(val timezone: String) : TimezoneViewEvent
    data object Retry : TimezoneViewEvent
    data object Save : TimezoneViewEvent
    data object SaveAcknowledged : TimezoneViewEvent
}
