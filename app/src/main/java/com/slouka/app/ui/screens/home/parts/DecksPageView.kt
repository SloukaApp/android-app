package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.ui.adaptive.DeckCreationPlacement
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.animations.rememberListItemInsertion
import com.slouka.app.ui.animations.visibleBoundsOnScreen
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.InlineHint
import com.slouka.app.ui.screens.home.model.DeckRefreshErrorDurationMillis
import com.slouka.app.ui.screens.home.model.DecksViewEvent
import com.slouka.app.ui.screens.home.model.DecksViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.buttons.CreationFabListBottomPadding
import com.slouka.app.ui.views.errors.ErrorBanner
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.ui.views.errors.ErrorRetryAction
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.fadeScrollEdges
import kotlinx.coroutines.flow.first

private const val DecksPrefetchDistance = 3
private val DeckAppearance = tween<Float>(220, easing = FastOutSlowInEasing)
private val DeckDisappearance = tween<Float>(180, easing = FastOutSlowInEasing)
private val DeckPlacement = tween<IntOffset>(300, easing = FastOutSlowInEasing)

@Composable
internal fun DecksPageView(
    state: DecksViewState,
    onEvent: (DecksViewEvent) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    createDeck: @Composable (Boolean) -> Unit = rememberCreateDeckAction(state.editor, listState, onEvent),
    departure: Modifier = Modifier,
    lift: State<Float>? = null,
    selectedDeckId: String? = null,
    gathering: Boolean = false,
    hintsEnabled: Boolean = true,
    openingDeckId: String? = null,
    returningDeckId: String? = null,
    onDeckClick: (Deck, DeckCardAnchor?, DeckCardAnchor?) -> Unit = { _, _, _ -> },
    onMenuOpen: (DeckCardAnchor) -> Unit = {},
    onAnchorChanged: (DeckCardAnchor) -> Unit = {},
    onReturnAnchorChanged: (DeckCardAnchor) -> Unit = {},
    arrivingDeckId: String? = null,
    onArrivalPositioned: (Rect) -> Unit = {}
) {
    val retry = { onEvent(DecksViewEvent.RetryLoading) }
    val refresh = { onEvent(DecksViewEvent.Refresh) }
    val refreshGesture = rememberPullToRefreshState()
    val seconds = rememberRetrySeconds(state.failure)
    val canRefresh = enabled && !gathering && state.canRefresh && seconds == 0
    val empty = state.decks.isEmpty()
    val placement = currentAppWindowInfo().deckCreation
    val canCreate = enabled && !gathering && !state.isRefreshing && !state.hasDeletion && state.insertedDeckId == null
    val inList = placement == DeckCreationPlacement.LIST
    val bottomPadding = if (placement == DeckCreationPlacement.FAB) CreationFabListBottomPadding else 16.dp
    var pageCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    var listCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }

    fun listIndex(id: String?): Int = placement.listIndex(state.decks.indexOfFirst { it.id == id })

    fun previousAnchor(target: DeckCardAnchor?): DeckCardAnchor? {
        if (selectedDeckId == null || target == null) return null
        val viewport = listCoordinates?.visibleBoundsOnScreen() ?: return null
        val layout = listState.layoutInfo
        val row = layout.visibleItemsInfo.firstOrNull { it.key == selectedDeckId }
        return deckGatherAnchor(
            selectedDeckId, viewport, target,
            rowTop = row?.let { it.offset - layout.viewportStartOffset },
            rowHeight = row?.size,
            above = listIndex(selectedDeckId) < listState.firstVisibleItemIndex
        )
    }

    val dispatch by rememberUpdatedState(onEvent)
    val positionArrival by rememberUpdatedState(onArrivalPositioned)
    val insertedId = state.insertedDeckId
    val departingId = state.departingDeckId
    val firstDeckId = state.decks.firstOrNull()?.id
    var previousFirstDeckId by remember(listState) { mutableStateOf(firstDeckId) }
    SideEffect {
        if (firstDeckId != previousFirstDeckId) {
            // Keep the start of the list visible when a refresh changes which deck comes first.
            if (insertedId == null && !listState.canScrollBackward) listState.requestScrollToItem(0)
            previousFirstDeckId = firstDeckId
        }
    }
    val insertedIndex = listIndex(insertedId)
    val arrivingIndex = listIndex(arrivingDeckId)
    var arrivalAnchor by remember(arrivingDeckId) { mutableStateOf<DeckCardAnchor?>(null) }
    LaunchedEffect(listState, arrivingDeckId, arrivingIndex) {
        if (arrivingIndex >= 0) {
            listState.scrollToItem(arrivingIndex)
            withFrameNanos { }
            val anchor = snapshotFlow { arrivalAnchor }.first { it != null }
            if (anchor != null) positionArrival(anchor.stack)
        }
    }
    val insertionReady = enabled && state.editor == null && state.menuDeckId == null && !state.hasDeletion &&
        !state.isLoading && insertedIndex >= 0
    val insertion = rememberListItemInsertion(listState, insertedId, insertedIndex, insertionReady) {
        dispatch(DecksViewEvent.InsertionFinished(it))
    }
    val canLoadMore = enabled && state.canLoadMore
    val prefetchIndex = placement.listIndex((state.decks.lastIndex - DecksPrefetchDistance).coerceAtLeast(0))
    LaunchedEffect(listState, canLoadMore, state.nextOffset, prefetchIndex) {
        if (canLoadMore) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                .first { it >= prefetchIndex }
            dispatch(DecksViewEvent.LoadMore)
        }
    }

    Box(
        modifier.fillMaxSize().onGloballyPositioned { pageCoordinates = it }.pullToRefresh(
            isRefreshing = state.isRefreshing,
            state = refreshGesture,
            enabled = canRefresh,
            onRefresh = refresh
        )
    ) {
        Column(Modifier.fillMaxSize().centeredWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            if (placement == DeckCreationPlacement.HEADER) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.shared_deck_my_decks),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    createDeck(canCreate)
                }
            }
            if (!empty) {
                AnimatedContent(
                    targetState = state.bannerError?.let { it to state.refreshErrorDeadlineMillis },
                    transitionSpec = {
                        val enter = slideInVertically(tween(260)) { -it / 2 } + fadeIn()
                        val exit = slideOutVertically(tween(240)) { it / 2 } + fadeOut(tween(220))
                        enter togetherWith exit
                    },
                    label = "deckRefreshError"
                ) { notice ->
                    if (notice != null) {
                        val (error, deadline) = notice
                        ErrorBanner(
                            error = error,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                            supportingText = if (error.retryAtMillis == null) stringResource(R.string.decks_cached) else null
                        ) {
                            ErrorRetryAction(seconds, canRefresh, retry, deadline, DeckRefreshErrorDurationMillis)
                        }
                    }
                }
            }
            InlineHint(
                FeatureHint.DECK_MENU,
                Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                enabled = hintsEnabled && canCreate && !empty && !listState.isScrollInProgress
            )
            LazyColumn(
                modifier = Modifier.fillMaxSize().clipToBounds().onGloballyPositioned { listCoordinates = it }
                    .fadeScrollEdges(listState, MaterialTheme.colorScheme.background),
                state = listState,
                userScrollEnabled = enabled && !gathering && insertedId == null && arrivingDeckId == null && !state.hasDeletion,
                contentPadding = if (empty && !inList) PaddingValues(0.dp) else
                    PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = bottomPadding),
                verticalArrangement = if (empty && !inList) Arrangement.Center else Arrangement.spacedBy(10.dp)
            ) {
                if (inList) item(key = "new_deck") { createDeck(canCreate) }
                if (empty) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val error = state.failure
                            when {
                                error != null -> ErrorPlaceholder(
                                    error, enabled, state.isLoading || state.isRefreshing, retry, seconds
                                )
                                state.nextOffset == null -> Text(
                                    text = stringResource(R.string.home_page_no_decks),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                !state.isRefreshing -> CircularProgressIndicator()
                            }
                        }
                    }
                }
                items(state.decks, key = { it.id }) { deck ->
                    val isInserted = deck.id == insertedId
                    val isDeparting = deck.id == departingId
                    val isArriving = deck.id == arrivingDeckId
                    val itemMotion = Modifier.animateItem(
                        fadeInSpec = DeckAppearance.takeUnless { isInserted },
                        placementSpec = DeckPlacement,
                        fadeOutSpec = DeckDisappearance.takeUnless { isDeparting }
                    )
                    val cardModifier = itemMotion.then(when {
                        isInserted -> insertion
                        isDeparting -> departure
                        else -> Modifier
                    })
                    val menuOpen = state.menuDeckId == deck.id
                    val editing = state.editor?.deckId == deck.id
                    val returnSpace = pageCoordinates.takeIf { deck.id == returningDeckId }
                    DeckStackCard(
                        deck = deck,
                        modifier = cardModifier.then(
                            if (deck.id == openingDeckId || isArriving) Modifier.drawWithContent {} else Modifier
                        ),
                        menuOpen = menuOpen,
                        selected = deck.id == selectedDeckId,
                        enabled = enabled && state.editor == null && state.menuDeckId == null &&
                            insertedId == null && !state.isRefreshing && !state.hasDeletion,
                        lift = lift.takeIf { editing },
                        onOpen = { anchor -> onDeckClick(deck, anchor, previousAnchor(anchor)) },
                        onMenuOpen = onMenuOpen,
                        onAnchorChanged = when {
                            isArriving -> { anchor -> arrivalAnchor = anchor }
                            returnSpace != null -> onReturnAnchorChanged
                            menuOpen || editing || state.deckDeletion?.id == deck.id -> onAnchorChanged
                            else -> null
                        },
                        onDismissMenu = { onEvent(DecksViewEvent.DismissMenu) },
                        onEdit = { onEvent(DecksViewEvent.EditSelectedDeck) },
                        onShare = { onEvent(DecksViewEvent.ShareSelectedDeck) },
                        onDelete = { onEvent(DecksViewEvent.RequestDeckDeletion) },
                        anchorSpace = returnSpace
                    )
                }
                val paginationError = state.pageError
                if (!empty && state.bannerError == null && !state.isRefreshing && (state.isLoading || paginationError != null)) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (paginationError != null) {
                                ErrorPlaceholder(paginationError, enabled, state.isLoading, retry, seconds, compact = true)
                            } else CircularProgressIndicator(Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
        PullToRefreshDefaults.Indicator(
            modifier = Modifier.align(Alignment.TopCenter),
            isRefreshing = state.isRefreshing,
            state = refreshGesture
        )
    }
}

@Preview(name = "Deck list", showBackground = true)
@Composable
private fun DecksPageViewPreview() {
    SloukaTheme {
        DecksPageView(
            state = DecksViewState(
                decks = listOf(
                    Deck("1", stringResource(R.string.preview_deck_basics), DeckVisibility.PRIVATE, DeckCardCounts(24, 4, 7)),
                    Deck("2", stringResource(R.string.preview_deck_travel), DeckVisibility.PRIVATE, DeckCardCounts(1, 0, 0))
                ),
                nextOffset = null
            ),
            onEvent = {}
        )
    }
}

@Preview(name = "Empty deck list", showBackground = true)
@Composable
private fun EmptyDecksPageViewPreview() {
    SloukaTheme { DecksPageView(state = DecksViewState(nextOffset = null), onEvent = {}) }
}
