package com.slouka.app.ui.screens.deckcards

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.os.ConfigurationCompat
import com.slouka.app.R
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.HintAnchor
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.screens.deckcards.model.CardLearningProgress
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.theme.tabular
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.time.Instant

@Composable
internal fun CardLearningProgressSection(
    progress: CardLearningProgress,
    expanded: Boolean,
    timezone: String?,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val visibility = remember { MutableTransitionState(expanded) }
    visibility.targetState = expanded
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, tween(220), label = "progress_arrow")
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(visibility.isIdle, expanded) {
        if (visibility.isIdle && expanded) requester.bringIntoView()
    }

    Column(Modifier.fillMaxWidth().bringIntoViewRequester(requester)) {
        HorizontalDivider(color = colors.outlineVariant)
        val hints = LocalHints.current
        Box {
            Row(
                modifier = Modifier.fillMaxWidth()
                    .clickable(
                        role = Role.Button,
                        onClickLabel = stringResource(if (expanded) R.string.deck_progress_hide else R.string.deck_progress_show),
                        onClick = {
                            hints?.discover(FeatureHint.CARD_PROGRESS)
                            onToggle()
                        }
                    )
                    .heightIn(min = 48.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Rounded.Insights, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.primary)
                Text(stringResource(R.string.deck_progress_title), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = null, modifier = Modifier.rotate(rotation))
            }
            if (!expanded && !progress.isNew) HintAnchor(FeatureHint.CARD_PROGRESS, above = true)
        }
        AnimatedVisibility(
            visibleState = visibility,
            enter = expandVertically(tween(220), expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(tween(180), shrinkTowards = Alignment.Top) + fadeOut()
        ) {
            if (progress.isNew) {
                Text(
                    stringResource(R.string.deck_progress_new),
                    color = colors.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LearningProgressRows(progress, timezone)
            }
        }
    }
}

@Composable
private fun LearningProgressRows(progress: CardLearningProgress, timezone: String?) {
    val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
    val format = remember(locale, timezone) {
        DateFormat.getDateInstance(DateFormat.MEDIUM, locale).apply {
            if (timezone != null) timeZone = TimeZone.getTimeZone(timezone)
        }
    }
    fun date(instant: Instant) = format.format(Date(instant.toEpochMilliseconds()))

    Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.padding(vertical = 4.dp)) {
        progress.consecutiveSuccesses?.let {
            ProgressRow(Icons.Rounded.LocalFireDepartment, R.string.deck_progress_successes, it.toString())
        }
        progress.nextReviewAt?.let {
            ProgressRow(Icons.Rounded.Event, R.string.deck_progress_next, date(it))
        }
        progress.intervalDays?.let {
            ProgressRow(Icons.Rounded.DateRange, R.string.deck_progress_interval, pluralStringResource(R.plurals.deck_progress_days, it, it))
        }
        ProgressRow(
            Icons.Rounded.School,
            R.string.deck_progress_first,
            progress.firstSuccessAt?.let(::date) ?: stringResource(R.string.deck_progress_not_yet)
        )
    }
}

@Composable
private fun ProgressRow(icon: ImageVector, @StringRes label: Int, value: String) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = colors.onSurfaceVariant)
        Text(
            stringResource(label), Modifier.weight(1f),
            style = MaterialTheme.typography.bodyMedium, color = colors.onSurfaceVariant
        )
        Text(value, Modifier.weight(0.86f), style = MaterialTheme.typography.titleSmall.tabular, textAlign = TextAlign.End)
    }
}

@Preview(showBackground = true, widthDp = 310)
@Composable
private fun CardLearningProgressPreview() {
    SloukaTheme {
        CardLearningProgressSection(
            progress = CardLearningProgress(
                isNew = false,
                consecutiveSuccesses = 2,
                nextReviewAt = Instant.parse("2026-12-22T12:00:00Z"),
                intervalDays = 6,
                firstSuccessAt = Instant.parse("2026-12-15T12:00:00Z")
            ),
            expanded = true,
            timezone = "Europe/Minsk",
            onToggle = {}
        )
    }
}
