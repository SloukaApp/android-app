package com.slouka.app.ui.screens.account.timezone

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TabletAndroid
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.ui.adaptive.AdaptiveActionBar
import com.slouka.app.ui.adaptive.actionSpace
import com.slouka.app.ui.adaptive.actionViewport
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.adaptive.compactInputMode
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.screens.account.AccountNavigationGuard
import com.slouka.app.ui.screens.account.timezone.model.TimezoneOption
import com.slouka.app.ui.screens.account.timezone.model.TimezoneSort
import com.slouka.app.ui.screens.account.timezone.model.TimezoneViewEvent
import com.slouka.app.ui.screens.account.timezone.model.TimezoneViewModel
import com.slouka.app.ui.screens.account.timezone.model.TimezoneViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel
import com.slouka.app.ui.views.errors.ErrorNotice
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.errors.retryLabel
import com.slouka.app.ui.views.fadeScrollEdges
import com.slouka.app.ui.views.settings.GroupedListDefaults
import com.slouka.app.ui.views.settings.GroupedListTitle

private const val TimezoneHeaderType = "timezone_header"
private val TimezonePlacement = tween<IntOffset>(360)
private val TimezoneAppearance = tween<Float>(240)
private val TimezoneDisappearance = tween<Float>(180)

@Composable
internal fun TimezoneScreenRoot(
    onBack: (() -> Unit)?,
    onNavigationBlocked: (Boolean) -> Unit = {},
    viewModel: TimezoneViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(state.saved) {
        if (state.saved) {
            if (onBack != null) onBack() else viewModel.onEvent(TimezoneViewEvent.SaveAcknowledged)
        }
    }
    AccountNavigationGuard(state.isSaving, onNavigationBlocked)
    TimezoneScreen(state, onBack, viewModel::onEvent)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimezoneScreen(state: TimezoneViewState, onBack: (() -> Unit)?, onEvent: (TimezoneViewEvent) -> Unit) {
    val seconds = rememberRetrySeconds(state.error)
    val typing = compactInputMode()
    val floating = currentAppWindowInfo().useFloatingActions
    val list = rememberLazyListState()
    var previousRows by remember { mutableStateOf(emptySet<Any>()) }
    val entrance = remember(state.sort) { Animatable(if (previousRows.isEmpty()) 0f else 1f) }
    LaunchedEffect(entrance) {
        if (entrance.value > 0f) {
            entrance.animateTo(0f, tween(340))
            previousRows = emptySet()
        }
    }
    Scaffold(
        topBar = {
            if (!typing) TopAppBar(
                title = { TimezoneTitle(state) },
                navigationIcon = {
                    if (onBack != null) IconButton(onClick = onBack, enabled = !state.isSaving && !state.saved) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                    }
                },
                actions = {
                    if (state.savedTimezone != null) {
                        TimezoneSortMenu(state.sort, enabled = !state.isSaving && !state.saved) { sort ->
                            previousRows = list.layoutInfo.visibleItemsInfo.mapTo(mutableSetOf()) { it.key }
                            // Keep the viewport fixed instead of following the first visible zone to its new index.
                            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
                            onEvent(TimezoneViewEvent.SortChanged(sort))
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (state.savedTimezone != null && !typing) {
                AdaptiveActionBar(
                    floating = floating,
                    modifier = Modifier.imePadding(),
                    compactColor = MaterialTheme.colorScheme.surfaceContainer,
                    compactPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) { buttonModifier ->
                    Button(
                        onClick = { onEvent(TimezoneViewEvent.Save) },
                        enabled = state.canSave && seconds == 0,
                        modifier = buttonModifier.fillMaxWidth()
                    ) {
                        val action = if (state.isSaving) R.string.timezone_saving else R.string.decks_save
                        PrimaryButtonLabel(retryLabel(action, seconds))
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().actionViewport(padding, floating).consumeWindowInsets(padding).imePadding()
                .centeredWidth().padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.savedTimezone == null) {
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                    if (state.isLoading) CircularProgressIndicator()
                    state.error?.let { ErrorPlaceholder(it, onRetry = { onEvent(TimezoneViewEvent.Retry) }) }
                }
            } else {
                if (!typing) state.error?.let { ErrorNotice(it) }
                OutlinedTextField(
                    value = state.query,
                    onValueChange = {
                        list.requestScrollToItem(0)
                        onEvent(TimezoneViewEvent.QueryChanged(it))
                    },
                    label = { Text(stringResource(R.string.timezone_search)) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    singleLine = true,
                    enabled = !state.isSaving && !state.saved,
                    modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
                )
                if (state.timezoneGroups.isEmpty()) Text(stringResource(R.string.timezone_no_results))
                LazyColumn(
                    modifier = Modifier.weight(1f).selectableGroup().fadeScrollEdges(
                        list, MaterialTheme.colorScheme.background, stickyHeaderType = TimezoneHeaderType
                    ),
                    state = list,
                    verticalArrangement = Arrangement.spacedBy(GroupedListDefaults.itemGap),
                    contentPadding = PaddingValues(bottom = 12.dp + padding.actionSpace(floating))
                ) {
                    state.timezoneGroups.forEach { (title, zones) ->
                        if (title != null) {
                            stickyHeader(key = "header_$title", contentType = TimezoneHeaderType) { index ->
                                Surface(
                                    modifier = timezoneMotion(sticky = true).fillMaxWidth(),
                                    color = MaterialTheme.colorScheme.background
                                ) {
                                    val top = if (index == 0) 0.dp else 12.dp
                                    GroupedListTitle(title, modifier = Modifier.padding(top = top))
                                }
                            }
                        }
                        itemsIndexed(zones, key = { _, timezone -> timezone.id }) { index, timezone ->
                            val motion = if (timezone.isDevice) Modifier.zIndex(1f) else timezoneMotion()
                            // Distant rows have no previous placement for animateItem to interpolate.
                            val arrival = if (previousRows.isNotEmpty() && timezone.id !in previousRows && !timezone.isDevice) {
                                Modifier.graphicsLayer { translationY = 20.dp.toPx() * entrance.value }
                            } else Modifier
                            Surface(
                                modifier = motion.then(arrival),
                                shape = GroupedListDefaults.animatedItemShape(index, zones.size),
                                color = GroupedListDefaults.containerColor()
                            ) {
                                TimezoneRow(
                                    timezone = timezone,
                                    showOffset = timezone.isDevice || state.sort == TimezoneSort.NAME,
                                    selected = timezone.id == state.selection,
                                    enabled = !state.isSaving && !state.saved,
                                    onSelect = { onEvent(TimezoneViewEvent.Selected(timezone.id)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun LazyItemScope.timezoneMotion(sticky: Boolean = false): Modifier = Modifier.animateItem(
    fadeInSpec = TimezoneAppearance,
    placementSpec = TimezonePlacement.takeUnless { sticky },
    fadeOutSpec = TimezoneDisappearance
)

@Composable
private fun TimezoneTitle(state: TimezoneViewState) {
    val colors = MaterialTheme.colorScheme
    val color by animateColorAsState(
        if (state.hasChanges) colors.primary else colors.onSurfaceVariant,
        animationSpec = tween(200),
        label = "timezone_selection_color"
    )
    Column {
        Text(stringResource(R.string.timezone_title), maxLines = 1, overflow = TextOverflow.Ellipsis)
        val subtitle = state.selectedTimezone?.let {
            stringResource(R.string.timezone_selected, it.name, it.utcOffset)
        } ?: state.selection
        if (subtitle != null) {
            AnimatedContent(
                targetState = subtitle,
                transitionSpec = {
                    (slideInVertically(tween(220)) { it } + fadeIn(tween(180))) togetherWith
                        (slideOutVertically(tween(180)) { -it } + fadeOut(tween(140)))
                },
                modifier = Modifier.fillMaxWidth(),
                label = "timezone_selection"
            ) { text ->
                Text(
                    text = text,
                    color = color,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.MiddleEllipsis
                )
            }
        }
    }
}

@Composable
private fun TimezoneSortMenu(sort: TimezoneSort, enabled: Boolean, onSelect: (TimezoneSort) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }, enabled = enabled) {
            Icon(Icons.AutoMirrored.Rounded.Sort, stringResource(R.string.timezone_sort))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            TimezoneSort.entries.forEach { option ->
                val label = when (option) {
                    TimezoneSort.UTC_OFFSET -> R.string.timezone_sort_offset
                    TimezoneSort.NAME -> R.string.timezone_sort_name
                }
                DropdownMenuItem(
                    modifier = Modifier.semantics { selected = option == sort },
                    text = { Text(stringResource(label)) },
                    leadingIcon = { RadioButton(selected = option == sort, onClick = null) },
                    onClick = {
                        expanded = false
                        if (option != sort) onSelect(option)
                    }
                )
            }
        }
    }
}

@Composable
private fun TimezoneRow(
    timezone: TimezoneOption,
    showOffset: Boolean,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    ListItem(
        modifier = Modifier.selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onSelect),
        headlineContent = { Text(timezone.name) },
        leadingContent = if (timezone.isDevice) {
            {
                val tablet = LocalConfiguration.current.smallestScreenWidthDp >= 600
                Icon(
                    if (tablet) Icons.Rounded.TabletAndroid else Icons.Rounded.PhoneAndroid,
                    contentDescription = null,
                    tint = colors.primary
                )
            }
        } else null,
        supportingContent = if (timezone.isDevice) {
            { Text(stringResource(R.string.timezone_device), color = colors.primary) }
        } else null,
        trailingContent = {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (showOffset) {
                    Text(timezone.utcOffset, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
                }
                RadioButton(selected, onClick = null, enabled = enabled)
            }
        },
        colors = GroupedListDefaults.itemColors()
    )
}

@Preview(showBackground = true)
@Preview(name = "Narrow", widthDp = 320, heightDp = 600, showBackground = true)
@Composable
private fun TimezoneScreenPreview() {
    SloukaTheme {
        TimezoneScreen(
            state = TimezoneViewState(
                savedTimezone = "UTC",
                selection = "Europe/Minsk",
                timezones = listOf(
                    TimezoneOption("Europe/Minsk", 180, isDevice = true),
                    TimezoneOption("America/New_York", -300),
                    TimezoneOption("UTC", 0),
                    TimezoneOption("Asia/Kathmandu", 345)
                ),
                isLoading = false
            ),
            onBack = {},
            onEvent = {}
        )
    }
}
