package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.stats.ActivityCalendar
import com.slouka.app.stats.StatsSummary
import com.slouka.app.stats.StreakSnapshot
import com.slouka.app.ui.screens.activity.ActivityMetricRow
import com.slouka.app.ui.screens.activity.ActivityWeek
import com.slouka.app.ui.screens.activity.ActivityWeekdays
import com.slouka.app.ui.screens.activity.activityLocale
import com.slouka.app.ui.screens.activity.model.ActivityDayState
import com.slouka.app.ui.screens.home.model.HomeActivityViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.cards.wordCardAnchor
import com.slouka.app.ui.views.errors.ErrorPlaceholder

@Composable
internal fun HomeActivityCard(
    state: HomeActivityViewState,
    enabled: Boolean,
    onClick: () -> Unit,
    onRetry: () -> Unit,
    onAnchorChanged: (WordCardAnchor?) -> Unit = {}
) {
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(24.dp)
    Surface(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxSize().onGloballyPositioned {
            onAnchorChanged(it.wordCardAnchor(colors.surfaceContainerHigh, shape))
        },
        shape = shape,
        color = colors.surfaceContainerHigh
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.DateRange, contentDescription = null, tint = colors.primary)
                Text(stringResource(R.string.activity_title), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = colors.onSurfaceVariant)
            }
            state.summary?.let { summary ->
                ActivityMetricRow(
                    R.string.activity_current_streak, summary.streak.days,
                    R.string.activity_reviews_week, summary.reviewsThisWeek
                )
            }
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                when {
                    state.error != null -> ErrorPlaceholder(state.error, enabled, onRetry = onRetry, compact = true)
                    state.week.isEmpty() -> CircularProgressIndicator(Modifier.size(24.dp))
                    else -> Column {
                        ActivityWeekdays(activityLocale())
                        ActivityWeek(state.week)
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 380, heightDp = 268)
@Composable
private fun HomeActivityCardPreview() {
    val locale = activityLocale()
    val calendar = ActivityCalendar("2026-12-16", "Europe/Minsk", setOf("2026-12-15", "2026-12-16"))
    SloukaTheme {
        HomeActivityCard(
            state = HomeActivityViewState(
                summary = StatsSummary(StreakSnapshot(2, true, calendar.today, calendar.timezone), 9, 12, 40),
                week = ActivityDayState.week(ActivityDayState.weekStart(calendar.today, locale), calendar, locale)
            ),
            enabled = true,
            onClick = {},
            onRetry = {}
        )
    }
}
