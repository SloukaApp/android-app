package com.slouka.app.ui.screens.activity

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.stats.ActivityCalendar
import com.slouka.app.stats.ActivityMonth
import com.slouka.app.stats.StatsSummary
import com.slouka.app.stats.StreakSnapshot
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.screens.activity.model.ActivityViewEvent
import com.slouka.app.ui.screens.activity.model.ActivityViewModel
import com.slouka.app.ui.screens.activity.model.ActivityViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.theme.emphasized
import com.slouka.app.ui.theme.tabular
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.dialogs.RevealingDialog
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import java.util.Locale

@Composable
internal fun ActivityDialog(
    anchor: WordCardAnchor?,
    onClosed: () -> Unit,
    viewModel: ActivityViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var closing by rememberSaveable { mutableStateOf(false) }
    val dismiss = { closing = true }
    var opened by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(viewModel) {
        if (!opened || state.summary == null) viewModel.onEvent(ActivityViewEvent.OPENED)
        opened = true
    }
    RevealingDialog(anchor, closing, onDismiss = dismiss, onClosed = onClosed) { appearance, enabled ->
        ActivityScreen(state, dismiss, modifier = appearance, enabled = enabled) { event ->
            if (enabled) viewModel.onEvent(event)
        }
    }
}

@Composable
internal fun activityLocale(): Locale =
    ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActivityScreen(
    state: ActivityViewState,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onEvent: (ActivityViewEvent) -> Unit
) {
    val locale = activityLocale()
    val window = currentAppWindowInfo()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.activity_title)) },
                navigationIcon = {
                    IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, stringResource(R.string.activity_close)) }
                }
            )
        }
    ) { padding ->
        // Keep the scroll viewport full-width so a swiped month can travel past the pane.
        Box(
            modifier = Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            val summary = state.summary.takeIf { window.wide }
            val content = Modifier.widthIn(max = if (summary != null) 976.dp else 560.dp).fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = if (window.compactHeight) 6.dp else 16.dp)
            if (summary != null) {
                Row(content, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Column(Modifier.weight(0.44f), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        ActivitySummary(summary)
                        ActivityTimezone(state)
                    }
                    Column(Modifier.weight(0.56f)) {
                        ActivityCalendarSheet(state, locale, onEvent, enabled)
                    }
                }
            } else {
                Column(content, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    state.summary?.let { ActivitySummary(it) }
                    if (state.month == null) {
                        ActivityStatus(state) { onEvent(ActivityViewEvent.RETRY) }
                    } else {
                        ActivityCalendarSheet(state, locale, onEvent, enabled)
                        ActivityTimezone(state)
                    }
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
            ErrorPlaceholder(state.error, onRetry = onRetry, compact = state.month != null)
        }
    }
}

@Composable
private fun ActivitySummary(summary: StatsSummary) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ActivityMetricRow(
            R.string.activity_current_streak, summary.streak.days,
            R.string.activity_best_streak, summary.bestStreak
        )
        ActivityMetricRow(
            R.string.activity_reviews_week, summary.reviewsThisWeek,
            R.string.activity_reviews_month, summary.reviewsThisMonth
        )
    }
}

@Composable
internal fun ActivityMetricRow(@StringRes firstLabel: Int, first: Int, @StringRes secondLabel: Int, second: Int) {
    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ActivityMetric(stringResource(firstLabel), first, Modifier.weight(1f))
        ActivityMetric(stringResource(secondLabel), second, Modifier.weight(1f))
    }
}

@Composable
private fun ActivityMetric(label: String, value: Int, modifier: Modifier) {
    Surface(modifier.fillMaxHeight(), shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer) {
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
@Preview(name = "Landscape", widthDp = 945, heightDp = 436, showBackground = true)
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
