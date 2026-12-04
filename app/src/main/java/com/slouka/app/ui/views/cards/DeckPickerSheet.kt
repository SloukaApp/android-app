package com.slouka.app.ui.views.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.UiText
import com.slouka.app.ui.views.settings.GroupedListDefaults
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun <T> DeckPickerSheet(
    decks: List<T>,
    deckId: (T) -> String,
    deckName: (T) -> String,
    selectedId: String?,
    nextOffset: Long?,
    isLoading: Boolean,
    loadError: UiText?,
    emptyMessage: String,
    onSelect: (T) -> Unit,
    onDismiss: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val list = rememberLazyListState()
    val canLoadMore = nextOffset != null && !isLoading && loadError == null && decks.isNotEmpty()
    LaunchedEffect(list, nextOffset, canLoadMore) {
        if (canLoadMore) {
            snapshotFlow { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                .first { it >= decks.lastIndex - 2 }
            onLoadMore()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet
    ) {
        Text(
            stringResource(R.string.decks_choose),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
        )
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 480.dp).selectableGroup(),
            state = list,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(GroupedListDefaults.itemGap)
        ) {
            itemsIndexed(decks, key = { _, deck -> deckId(deck) }) { index, deck ->
                val selected = deckId(deck) == selectedId
                Surface(
                    color = GroupedListDefaults.containerColor(),
                    shape = GroupedListDefaults.animatedItemShape(index, decks.size)
                ) {
                    ListItem(
                        headlineContent = { Text(deckName(deck)) },
                        modifier = Modifier.selectable(selected = selected, role = Role.RadioButton) {
                            scope.launch {
                                sheet.hide()
                                onSelect(deck)
                            }
                        },
                        trailingContent = {
                            if (selected) {
                                Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            }
                        },
                        colors = GroupedListDefaults.itemColors()
                    )
                }
            }
            when {
                isLoading -> item {
                    Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(24.dp))
                    }
                }
                loadError != null -> item {
                    Column(Modifier.fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(loadError.resolve())
                        TextButton(onClick = onRetry) {
                            Text(stringResource(R.string.decks_retry))
                        }
                    }
                }
                decks.isEmpty() -> item {
                    Text(emptyMessage, Modifier.padding(24.dp))
                }
            }
        }
    }
}
