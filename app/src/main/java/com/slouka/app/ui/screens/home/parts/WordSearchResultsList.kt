package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.slouka.app.ui.screens.home.model.WordSearchViewState
import com.slouka.app.ui.theme.headword
import com.slouka.app.ui.views.settings.GroupedListDefaults
import com.slouka.app.words.WordSummary

@Composable
internal fun WordSearchResultsList(
    search: WordSearchViewState,
    indicatorPosition: State<Float>,
    onResultSelected: (Int) -> Unit,
    onLoadMore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()
    val colors = MaterialTheme.colorScheme
    val rowColor = lerp(GroupedListDefaults.containerColor(), colors.onSurface, 0.10f)
    val selectedColor = lerp(rowColor, colors.primary, 0.20f)
    val itemColors = GroupedListDefaults.itemColors()

    LaunchedEffect(search.selectedIndex) {
        val layout = listState.layoutInfo
        val visible = layout.visibleItemsInfo.any {
            it.index == search.selectedIndex && it.offset >= layout.viewportStartOffset &&
                it.offset + it.size <= layout.viewportEndOffset
        }
        if (!visible) listState.animateScrollToItem(search.selectedIndex)
    }

    Box(modifier.fillMaxWidth().padding(horizontal = 16.dp).clipToBounds()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(GroupedListDefaults.itemGap)
        ) {
            itemsIndexed(search.results) { index, result ->
                val selected = index == search.selectedIndex
                val background by animateColorAsState(
                    targetValue = if (selected) selectedColor else rowColor,
                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                    label = "search_result_background"
                )
                Surface(
                    color = background,
                    shape = GroupedListDefaults.animatedItemShape(index, search.results.size)
                ) {
                    ListItem(
                        modifier = Modifier.selectable(
                            selected = selected,
                            onClick = { onResultSelected(index) }
                        ),
                        headlineContent = {
                            Text(
                                result.title,
                                style = MaterialTheme.typography.bodyLarge.headword,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        supportingContent = {
                            Column {
                                if (result is WordSummary) {
                                    val reading = result.matches.firstOrNull { !it.isPlainLemma(result.word) }
                                    val hint = reading?.let { readingText(it) } ?: partOfSpeech(result.partOfSpeech)
                                    if (hint != null) Text(hint, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                result.preview?.let { Text(it, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                        },
                        trailingContent = { Spacer(Modifier.size(24.dp)) },
                        colors = itemColors
                    )
                }
            }
            if (search.nextRequest != null || search.error != null) {
                item { SearchResultsStatus(search, onLoadMore) }
            }
        }

        Icon(
            Icons.Rounded.Check,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.align(Alignment.TopEnd).padding(end = 16.dp).size(24.dp).graphicsLayer {
                val center = indicatorCenter(
                    listState.layoutInfo.visibleItemsInfo,
                    indicatorPosition.value,
                    search.results.lastIndex,
                    GroupedListDefaults.itemGap.toPx()
                )
                alpha = if (center == null) 0f else 1f
                translationY = (center ?: 0f) - size.height / 2
            }
        )
    }
}

private fun indicatorCenter(
    visibleRows: List<LazyListItemInfo>,
    position: Float,
    lastIndex: Int,
    itemGap: Float
): Float? {
    val index = position.toInt()
    val progress = position - index
    val row = visibleRows.firstOrNull { it.index == index }
    val nextRow = visibleRows.firstOrNull { it.index == index + 1 && it.index <= lastIndex }
    return when {
        row != null && nextRow != null -> row.centerY + (nextRow.centerY - row.centerY) * progress
        row != null -> row.centerY + (row.size + itemGap) * progress
        nextRow != null -> nextRow.centerY - (nextRow.size + itemGap) * (1f - progress)
        else -> null
    }
}

private val LazyListItemInfo.centerY: Float
    get() = offset + size / 2f
