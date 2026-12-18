package com.slouka.app.ui.screens.deckcards

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.decks.DeckCard
import com.slouka.app.decks.DeckCardDetails
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.animations.rememberListItemInsertion
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewEvent
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewState
import com.slouka.app.ui.screens.home.parts.DeckStackMotion
import com.slouka.app.ui.screens.home.parts.visibleCardRows
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorSource
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.buttons.CreationFabListBottomPadding
import com.slouka.app.ui.views.cards.DeckCardDetailsDialog
import com.slouka.app.ui.views.cards.DeckWordAnchor
import com.slouka.app.ui.views.cards.DeckWordRow
import com.slouka.app.ui.views.cards.KeepDeckWordVisible
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.dialogs.DeleteConfirmationDialog
import com.slouka.app.ui.views.errors.ErrorNotice
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.ui.views.errors.RetryButton
import com.slouka.app.ui.views.errors.RetryErrorBanner
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.fadeScrollEdges
import com.slouka.app.ui.views.settings.GroupedListDefaults
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first

private const val DeckCardsPrefetchDistance = 3

@Composable
internal fun DeckCardsScreen(
    state: DeckCardsViewState,
    event: (DeckCardsViewEvent) -> Unit,
    modifier: Modifier = Modifier,
    timezone: String? = null,
    enabled: Boolean = true,
    insertionReady: Boolean = true,
    listState: LazyListState = rememberLazyListState(),
    departure: Modifier = Modifier,
    opening: DeckStackMotion? = null,
    paneTransition: SharedTransitionScope? = null,
    onOpeningFinished: (DeckStackMotion) -> Unit = {},
    onMenuAnchorChanged: (WordCardAnchor) -> Unit = {},
    onEditCard: (DeckCardDetails, WordCardAnchor?, WordCardEditorSource) -> Unit = { _, _, _ -> },
    hintsEnabled: Boolean = true,
    cardDetailsEditor: @Composable () -> Unit = {}
) {
    val dispatch by rememberUpdatedState(event)
    val cardsState by rememberUpdatedState(state)
    val finishOpening by rememberUpdatedState(onOpeningFinished)
    val openEditor by rememberUpdatedState(onEditCard)
    val selected = state.openedCard
    val editRequest = selected?.takeIf { it.opensEditor }
    val cancelEdit = { dispatch(DeckCardsViewEvent.CardDetailsClosed) }
    var detailSource by remember(state.deckId) { mutableStateOf<DeckWordAnchor?>(null) }
    var editSource by remember(state.deckId) { mutableStateOf<WordCardAnchor?>(null) }
    var dialogReady by remember(selected?.card?.id) { mutableStateOf(false) }
    val detailId = selected?.card?.id?.takeIf { editRequest == null }
    val selectedSource = detailSource?.takeIf { it.cardId == detailId }
    KeepDeckWordVisible(listState, detailId?.let { id -> state.cards.indexOfFirst { it.id == id } } ?: -1)
    val departingId = state.departingCardId
    val listEnabled = enabled && opening == null && selected == null && state.menuCardId == null &&
        state.cardDeletion == null && departingId == null
    val insertedId = state.insertedCardId
    val insertedIndex = state.cards.indexOfFirst { it.id == insertedId }
    val insertion = rememberListItemInsertion(
        listState, insertedId, insertedIndex, listEnabled && insertionReady && !state.isLoading && insertedIndex >= 0
    ) {
        dispatch(DeckCardsViewEvent.InsertionFinished(it))
    }
    val listInteractive = listEnabled && insertedId == null
    val showDetails: (DeckWordAnchor) -> Unit = { source ->
        detailSource = source
        dispatch(DeckCardsViewEvent.CardOpened(source.cardId))
    }
    val hints = LocalHints.current
    val openMenu: (String, WordCardAnchor) -> Unit = { id, source ->
        hints?.discover(FeatureHint.CARD_MENU)
        editSource = source
        onMenuAnchorChanged(source)
        dispatch(DeckCardsViewEvent.OpenCardMenu(id))
    }
    val dismissMenu = { dispatch(DeckCardsViewEvent.DismissCardMenu) }
    BackHandler(enabled = enabled && editRequest != null, onBack = cancelEdit)
    LaunchedEffect(enabled, editRequest?.details) {
        if (enabled && editRequest?.details != null) {
            openEditor(editRequest.details, editSource, WordCardEditorSource.CARD_LIST)
            cancelEdit()
        }
    }
    val prefetchIndex = (state.cards.lastIndex - DeckCardsPrefetchDistance).coerceAtLeast(0)
    val canLoadMore = listInteractive && state.canLoadMore
    LaunchedEffect(enabled) {
        if (!enabled && cardsState.openedCard != null) dispatch(DeckCardsViewEvent.CardDetailsClosed)
        if (!enabled && cardsState.menuCardId != null) dismissMenu()
    }
    LaunchedEffect(listState, canLoadMore, state.nextOffset, prefetchIndex) {
        if (canLoadMore) {
            snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                .first { it >= prefetchIndex }
            dispatch(DeckCardsViewEvent.LoadMore)
        }
    }

    val isReturning = opening?.isReturning == true
    LaunchedEffect(opening, isReturning, listState) {
        if (opening != null && !isReturning) {
            val rows = snapshotFlow {
                when {
                    cardsState.cards.isNotEmpty() -> listState.visibleCardRows(cardsState.cards.indices)
                        .takeUnless { it.isEmpty() }
                    cardsState.loadError != null || cardsState.nextOffset == null -> IntRange.EMPTY
                    else -> null
                }
            }.filterNotNull().first()
            opening.reveal(rows)
            finishOpening(opening)
        }
    }

    val retry = { if (enabled && opening == null) event(DeckCardsViewEvent.RetryLoading) }
    val loadError = state.loadError
    if (state.cards.isEmpty()) {
        DeckCardsPlaceholder(
            isLoading = state.isLoading || (state.nextOffset != null && loadError == null),
            loadError = loadError,
            emptyMessage = R.string.deck_cards_empty,
            onRetry = retry,
            modifier = modifier.graphicsLayer { alpha = opening?.cardsVisibility ?: 1f }
        )
    } else {
        Column(modifier.fillMaxSize().centeredWidth()) {
            if (loadError != null && state.nextOffset == 0L) {
                RetryErrorBanner(
                    loadError, retry, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp),
                    enabled = listInteractive, supportingText = stringResource(R.string.deck_cards_cached)
                )
            }
            LazyColumn(
                modifier = Modifier.fillMaxSize().clipToBounds()
                    .fadeScrollEdges(listState, MaterialTheme.colorScheme.background)
                    .then(if (opening == null) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() }),
                state = listState,
                userScrollEnabled = listInteractive,
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = CreationFabListBottomPadding),
                verticalArrangement = Arrangement.spacedBy(GroupedListDefaults.itemGap)
            ) {
                itemsIndexed(state.cards, key = { _, card -> card.id }) { index, card ->
                    val itemMotion = if (card.id == departingId) {
                        Modifier.animateItem(fadeInSpec = null, fadeOutSpec = null).then(departure)
                    } else {
                        Modifier.animateItem(fadeInSpec = null).then(if (card.id == insertedId) insertion else Modifier)
                    }
                    DeckWordRow(
                        cardId = card.id,
                        word = card.word,
                        isNew = card.isNew,
                        shape = GroupedListDefaults.animatedItemShape(index, state.cards.size),
                        index = index,
                        opening = opening,
                        covered = dialogReady && detailId == card.id,
                        onCoveredPositioned = { detailSource = it },
                        loadingEditor = editRequest?.let { it.card.id == card.id && it.loadError == null } == true,
                        onOpen = showDetails.takeIf { listInteractive },
                        onMenuOpen = openMenu,
                        showMenuHint = hintsEnabled && listInteractive && index == 0 && !listState.isScrollInProgress,
                        paneTransition = paneTransition,
                        modifier = itemMotion
                    ) {
                        DeckWordMenu(
                            expanded = enabled && state.menuCardId == card.id,
                            onDismiss = dismissMenu,
                            onEdit = { dispatch(DeckCardsViewEvent.CardOpened(card.id, opensEditor = true)) },
                            onDelete = { dispatch(DeckCardsViewEvent.RequestCardDeletion(card.id)) }
                        )
                    }
                }
                if (state.isLoading || (loadError != null && state.nextOffset != 0L)) {
                    item {
                        Box(
                            Modifier.fillMaxWidth().padding(12.dp).graphicsLayer { alpha = opening?.cardsVisibility ?: 1f },
                            contentAlignment = Alignment.Center
                        ) {
                            if (loadError != null) ErrorPlaceholder(loadError, listInteractive, onRetry = retry, compact = true)
                            else CircularProgressIndicator(Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
    }
    if (enabled && selected != null && editRequest == null) {
        DeckCardDetailsDialog(
            word = selected.card.word,
            meanings = selected.details?.meanings,
            loadError = selected.loadError,
            isClosing = selected.isClosing,
            source = selectedSource,
            onReady = { dialogReady = true },
            onRetry = { dispatch(DeckCardsViewEvent.RetryCardDetails) },
            onDismiss = { dispatch(DeckCardsViewEvent.DismissCardDetails) },
            onClosed = { dispatch(DeckCardsViewEvent.CardDetailsClosed) },
            isNew = selected.card.isNew,
            note = selected.details?.note,
            footer = selected.progress?.let { progress ->
                {
                    CardLearningProgressSection(progress, selected.isProgressExpanded, timezone) {
                        dispatch(DeckCardsViewEvent.ToggleLearningProgress)
                    }
                }
            },
            onEdit = selected.details?.let { details ->
                { anchor -> openEditor(details, anchor, WordCardEditorSource.CARD_DETAILS) }
            },
            editor = cardDetailsEditor
        )
    }
    val editError = editRequest?.loadError
    if (enabled && editError != null) {
        AlertDialog(
            onDismissRequest = cancelEdit,
            title = { Text(stringResource(R.string.word_card_editor_edit)) },
            text = { ErrorNotice(editError) },
            confirmButton = {
                RetryButton(rememberRetrySeconds(editError), enabled, loading = false) {
                    dispatch(DeckCardsViewEvent.RetryCardDetails)
                }
            },
            dismissButton = {
                TextButton(onClick = cancelEdit) { Text(stringResource(R.string.common_cancel)) }
            }
        )
    }
    val deletion = state.cardDeletion
    if (enabled && deletion != null) {
        DeleteConfirmationDialog(
            state = deletion,
            title = R.string.deck_card_delete_title,
            message = R.string.deck_card_delete_message,
            onDismiss = { dispatch(DeckCardsViewEvent.DismissCardDeletion) },
            onConfirm = { dispatch(DeckCardsViewEvent.ConfirmCardDeletion) }
        )
    }
}

@Composable
internal fun DeckCardsPlaceholder(
    isLoading: Boolean,
    loadError: ErrorViewState?,
    @StringRes emptyMessage: Int,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp), contentAlignment = Alignment.Center) {
        when {
            isLoading -> CircularProgressIndicator()
            loadError != null -> ErrorPlaceholder(loadError, onRetry = onRetry)
            else -> Text(
                text = stringResource(emptyMessage),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DeckCardsScreenPreview() {
    SloukaTheme {
        DeckCardsScreen(
            state = DeckCardsViewState(
                cards = listOf(DeckCard("1", stringResource(R.string.preview_search_apple), isNew = true)),
                nextOffset = null
            ),
            event = {}
        )
    }
}
