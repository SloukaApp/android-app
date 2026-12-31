package com.slouka.app.ui.screens.home.parts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.window.core.layout.WindowSizeClass
import com.slouka.app.R
import kotlin.math.roundToInt

internal val SearchContentMaxWidth = 1120.dp

@Composable
internal fun WordSearchPanes(
    total: Int?,
    results: @Composable () -> Unit,
    cardModifier: Modifier,
    card: @Composable BoxScope.(Dp) -> Unit
) {
    BoxWithConstraints(Modifier.fillMaxSize().imePadding()) {
        val split = maxWidth >= WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND.dp
        val cardHeight = if (split) maxHeight else maxHeight * 0.60f
        // Keep both panes composed when the window changes size so scroll and swipe state survive.
        Layout(
            modifier = Modifier.fillMaxSize(),
            content = {
                Box(cardModifier) { card(cardHeight) }
                Column(
                    modifier = Modifier.padding(top = if (split) 12.dp else 0.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchResultsHeading(total)
                    results()
                }
            }
        ) { (cardPane, listPane), constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val listWidth = if (split) (width * 0.4f).roundToInt() else width
            val cardWidth = if (split) width - listWidth else width
            // A taller neighbour must be visible even when the current card has only one line.
            val detail = cardPane.measure(
                if (split) Constraints.fixed(cardWidth, height)
                else Constraints.fixedWidth(cardWidth).copy(maxHeight = height)
            )
            val listTop = if (split) 0 else (detail.height + 8.dp.roundToPx()).coerceAtMost(height)
            val list = listPane.measure(Constraints.fixed(listWidth, height - listTop))

            layout(width, height) {
                detail.placeRelative(width - cardWidth, 0)
                list.placeRelative(0, listTop)
            }
        }
    }
}

@Composable
private fun SearchResultsHeading(total: Int?) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (total == null) stringResource(R.string.home_search_results_title)
            else stringResource(R.string.home_search_results_total, total),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        HorizontalDivider(Modifier.weight(1f))
    }
}
