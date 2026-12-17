package com.slouka.app.ui.screens.shareddeck

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.SharedDeck
import com.slouka.app.decks.SharedDeckCard
import com.slouka.app.ui.UiText
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.screens.home.parts.DeckCardAnchor
import com.slouka.app.ui.screens.home.parts.DeckStackArtwork
import com.slouka.app.ui.screens.home.parts.DeckStackMotion
import com.slouka.app.ui.screens.shareddeck.model.SharedDeckViewEvent
import com.slouka.app.ui.screens.shareddeck.model.SharedDeckViewModel
import com.slouka.app.ui.screens.shareddeck.model.SharedDeckViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel
import com.slouka.app.ui.views.cards.DeckCardDetailsDialog
import com.slouka.app.ui.views.cards.DeckWordAnchor
import com.slouka.app.ui.views.cards.DeckWordRow
import com.slouka.app.ui.views.errors.ErrorNotice
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.errors.retryLabel
import com.slouka.app.ui.views.fadeScrollEdges
import com.slouka.app.ui.views.settings.GroupedListDefaults
import kotlinx.coroutines.flow.first

@Composable
internal fun SharedDeckScreenRoot(
    onBack: () -> Unit,
    onMyDecks: () -> Unit,
    onCopyAssembled: (Deck, Rect) -> Unit,
    viewModel: SharedDeckViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    SharedDeckScreen(state, viewModel::onEvent, onBack, onMyDecks, onCopyAssembled)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SharedDeckScreen(
    state: SharedDeckViewState,
    onEvent: (SharedDeckViewEvent) -> Unit,
    onBack: () -> Unit,
    onMyDecks: () -> Unit,
    onCopyAssembled: (Deck, Rect) -> Unit
) {
    val copy = state.clonedDeck
    val copiedDeck = copy?.cachedDeck
    val list = rememberLazyListState()
    var stackAnchor by remember(copiedDeck) { mutableStateOf<DeckCardAnchor?>(null) }
    var gathering by remember(copiedDeck) { mutableStateOf<DeckStackMotion?>(null) }
    var delivered by remember(copiedDeck) { mutableStateOf(false) }
    val finishCopy by rememberUpdatedState(onCopyAssembled)
    BackHandler(enabled = copiedDeck != null) {}
    LaunchedEffect(copiedDeck) {
        if (copiedDeck != null) {
            val anchor = snapshotFlow { stackAnchor }.first { it != null } ?: return@LaunchedEffect
            val visibleRows = list.layoutInfo.visibleItemsInfo.filter { it.index in state.cards.indices }
            val rows = visibleRows.firstOrNull()?.let { it.index..visibleRows.last().index } ?: IntRange.EMPTY
            val motion = DeckStackMotion(copiedDeck, anchor, returningRows = rows)
            gathering = motion
            motion.gather()
            delivered = true
            finishCopy(copiedDeck, motion.anchor.stack)
        }
    }
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        state.deck?.name ?: stringResource(R.string.shared_deck_title),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, enabled = !state.isCopying && copiedDeck == null) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                    }
                }
            )
        },
        bottomBar = {
            if (state.deck != null || copy != null) {
                Box(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (copy == null || copiedDeck != null) {
                            Button(
                                onClick = { onEvent(SharedDeckViewEvent.OpenCopy) },
                                enabled = copy == null,
                                modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = if (copy == null) 1f else 0f }
                            ) {
                                PrimaryButtonLabel(stringResource(R.string.shared_deck_copy))
                            }
                        } else {
                            ErrorNotice(ErrorViewState(UiText.Resource(R.string.shared_deck_copied_refresh_error)))
                            Button(onClick = onMyDecks, modifier = Modifier.fillMaxWidth()) {
                                PrimaryButtonLabel(stringResource(R.string.shared_deck_my_decks))
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
            if (state.cards.isNotEmpty()) {
                SharedDeckCards(state, onEvent, list, gathering, Modifier.fillMaxSize())
            } else {
                Box(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).graphicsLayer { alpha = gathering?.cardsVisibility ?: 1f }) {
                    when {
                        state.loadError != null -> SharedDeckLoadError(state, onEvent)
                        state.isLoading -> CircularProgressIndicator()
                        state.deck != null -> Text(
                            stringResource(R.string.shared_deck_empty),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            if (copiedDeck != null && !delivered) {
                DeckStackArtwork(
                    deck = copiedDeck,
                    modifier = Modifier.padding(horizontal = 16.dp)
                        .graphicsLayer { alpha = gathering?.coverAlpha ?: 0f },
                    onAnchorChanged = { anchor ->
                        stackAnchor = anchor
                        gathering?.anchor = anchor
                    }
                )
            }
        }
    }
    state.copyName?.let { CopySharedDeckDialog(state, it, onEvent) }
}

@Composable
private fun SharedDeckCards(
    state: SharedDeckViewState,
    onEvent: (SharedDeckViewEvent) -> Unit,
    list: LazyListState,
    gathering: DeckStackMotion?,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(list, state.canLoadMore, state.nextOffset, state.cards.size) {
        if (state.canLoadMore) {
            snapshotFlow { list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
                .first { it >= (state.cards.lastIndex - 3).coerceAtLeast(0) }
            onEvent(SharedDeckViewEvent.LoadMore)
        }
    }

    val selected = state.openedCard
    var detailSource by remember(state.deck?.id) { mutableStateOf<DeckWordAnchor?>(null) }
    var dialogReady by remember(selected?.card?.id) { mutableStateOf(false) }
    val selectedSource = detailSource?.takeIf { it.cardId == selected?.card?.id }
    val showDetails: (DeckWordAnchor) -> Unit = { source ->
        detailSource = source
        onEvent(SharedDeckViewEvent.CardOpened(source.cardId))
    }
    LazyColumn(
        modifier = modifier.fadeScrollEdges(list, MaterialTheme.colorScheme.background),
        state = list,
        userScrollEnabled = state.listEnabled,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(GroupedListDefaults.itemGap)
    ) {
        itemsIndexed(state.cards, key = { _, card -> card.id }) { index, card ->
            DeckWordRow(
                cardId = card.id,
                word = card.word,
                shape = GroupedListDefaults.animatedItemShape(index, state.cards.size),
                index = index,
                opening = gathering,
                covered = dialogReady && selectedSource?.cardId == card.id,
                onOpen = showDetails.takeIf { state.listEnabled }
            )
        }
        if (state.isLoading || state.loadError != null) {
            item {
                Box(
                    Modifier.fillMaxWidth().padding(12.dp).graphicsLayer { alpha = gathering?.cardsVisibility ?: 1f },
                    contentAlignment = Alignment.Center
                ) {
                    if (state.isLoading) CircularProgressIndicator(Modifier.size(24.dp))
                    else SharedDeckLoadError(state, onEvent)
                }
            }
        }
    }
    if (selected != null) {
        DeckCardDetailsDialog(
            word = selected.card.word,
            meanings = selected.meanings,
            loadError = selected.loadError,
            isClosing = selected.isClosing,
            source = selectedSource,
            onReady = { dialogReady = true },
            onRetry = { onEvent(SharedDeckViewEvent.RetryCardDetails) },
            onDismiss = { onEvent(SharedDeckViewEvent.DismissCardDetails) },
            onClosed = { onEvent(SharedDeckViewEvent.CardDetailsClosed) }
        )
    }
}

@Composable
private fun SharedDeckLoadError(state: SharedDeckViewState, onEvent: (SharedDeckViewEvent) -> Unit) {
    val error = state.loadError ?: return
    ErrorPlaceholder(error, onRetry = { onEvent(SharedDeckViewEvent.Retry) }, compact = state.cards.isNotEmpty())
}

@Composable
private fun CopySharedDeckDialog(
    state: SharedDeckViewState,
    name: String,
    onEvent: (SharedDeckViewEvent) -> Unit
) {
    val dismiss = { onEvent(SharedDeckViewEvent.DismissCopy) }
    val seconds = rememberRetrySeconds(state.copyError)
    val submit = { if (seconds == 0) onEvent(SharedDeckViewEvent.ConfirmCopy) }
    AlertDialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(dismissOnBackPress = !state.isCopying, dismissOnClickOutside = !state.isCopying),
        icon = { Icon(Icons.Rounded.ContentCopy, contentDescription = null) },
        title = { Text(stringResource(R.string.shared_deck_copy)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.shared_deck_copy_description))
                OutlinedTextField(
                    value = name,
                    onValueChange = { onEvent(SharedDeckViewEvent.CopyNameChanged(it)) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.decks_name)) },
                    enabled = !state.isCopying,
                    singleLine = true,
                    isError = state.nameError != null,
                    supportingText = state.nameError?.let { { Text(it.resolve()) } },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { submit() })
                )
                state.copyError?.let { ErrorNotice(it) }
            }
        },
        confirmButton = {
            TextButton(onClick = submit, enabled = !state.isCopying && seconds == 0) {
                if (state.isCopying) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                else Text(retryLabel(R.string.shared_deck_copy, seconds))
            }
        },
        dismissButton = {
            TextButton(onClick = dismiss, enabled = !state.isCopying) {
                Text(stringResource(R.string.common_cancel))
            }
        }
    )
}

@Preview(showBackground = true)
@Composable
private fun SharedDeckScreenPreview() {
    SloukaTheme {
        SharedDeckScreen(
            state = SharedDeckViewState(
                deck = SharedDeck("deck", stringResource(R.string.preview_deck_everyday)),
                cards = listOf(SharedDeckCard("one", "яблык"), SharedDeckCard("two", "груша")),
                nextOffset = null
            ),
            onEvent = {},
            onBack = {},
            onMyDecks = {},
            onCopyAssembled = { _, _ -> }
        )
    }
}
