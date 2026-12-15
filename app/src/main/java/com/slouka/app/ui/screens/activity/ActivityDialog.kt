package com.slouka.app.ui.screens.activity

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.os.ConfigurationCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.stats.ActivityCalendar
import com.slouka.app.stats.ActivityMonth
import com.slouka.app.stats.StatsSummary
import com.slouka.app.stats.StreakSnapshot
import com.slouka.app.ui.screens.activity.model.ActivityViewEvent
import com.slouka.app.ui.screens.activity.model.ActivityViewModel
import com.slouka.app.ui.screens.activity.model.ActivityViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.theme.emphasized
import com.slouka.app.ui.theme.tabular
import java.util.Locale

@Composable
internal fun ActivityDialog(onDismiss: () -> Unit, viewModel: ActivityViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.onEvent(ActivityViewEvent.OPENED) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        ActivityScreen(state, onDismiss, viewModel::onEvent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityScreen(state: ActivityViewState, onDismiss: () -> Unit, onEvent: (ActivityViewEvent) -> Unit) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.activity_title)) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.activity_close)) }
                }
            )
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.TopCenter) {
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                state.summary?.let { ActivitySummary(it) }
                if (state.month == null) {
                    ActivityStatus(state) { onEvent(ActivityViewEvent.RETRY) }
                } else {
                    ActivityCalendarSheet(state, locale, onEvent)
                }
            }
        }
    }
}

@Composable
internal fun ActivityStatus(state: ActivityViewState, modifier: Modifier = Modifier, onRetry: () -> Unit) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (state.isLoading) {
            CircularProgressIndicator()
        } else if (state.error != null) {
            Text(state.error.resolve(), color = MaterialTheme.colorScheme.error)
            TextButton(onClick = onRetry) { Text(stringResource(R.string.decks_retry)) }
        }
    }
}

@Composable
private fun ActivitySummary(summary: StatsSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityMetric(stringResource(R.string.activity_current_streak), summary.streak.days, Modifier.weight(1f))
            ActivityMetric(stringResource(R.string.activity_best_streak), summary.bestStreak, Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityMetric(stringResource(R.string.activity_reviews_week), summary.reviewsThisWeek, Modifier.weight(1f))
            ActivityMetric(stringResource(R.string.activity_reviews_month), summary.reviewsThisMonth, Modifier.weight(1f))
        }
    }
}

@Composable
private fun ActivityMetric(label: String, value: Int, modifier: Modifier) {
    Surface(modifier, shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                value.toString(),
                style = MaterialTheme.typography.headlineMedium.tabular.emphasized,
                color = MaterialTheme.colorScheme.primary
            )
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ActivityScreenPreview() {
    SloukaTheme {
        ActivityScreen(
            state = ActivityViewState(
                summary = StatsSummary(StreakSnapshot(3, true, "2026-12-14", "Europe/Minsk"), 9, 12, 40),
                month = ActivityMonth(2026, 12),
                calendar = ActivityCalendar("2026-12-14", "Europe/Minsk", setOf("2026-12-12", "2026-12-13", "2026-12-14")),
                isLoading = false
            ),
            onDismiss = {},
            onEvent = {}
        )
    }
}
