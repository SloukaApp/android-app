package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.CallMade
import androidx.compose.material.icons.automirrored.rounded.CompareArrows
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.slouka.app.R
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.InlineHint
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.onboarding.OnboardingOverlay
import com.slouka.app.ui.onboarding.OnboardingStep
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.OnboardingViewEvent
import com.slouka.app.ui.onboarding.onboardingTarget
import com.slouka.app.ui.onboarding.trackOnboardingInput
import com.slouka.app.ui.screens.home.model.WordSearchViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.theme.selectionLabel
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.errors.ErrorNotice
import com.slouka.app.ui.views.errors.ErrorPlaceholder
import com.slouka.app.words.WordMeaning
import com.slouka.app.words.WordSearchMode
import com.slouka.app.words.WordSearchResult
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private val SearchBarMotion = tween<Float>(420, easing = FastOutSlowInEasing)
private const val SearchKeyboardHandoffMillis = 250L

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberHomeWordSearch(
    search: WordSearchViewState,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (String) -> Unit,
    onModeSelected: (WordSearchMode) -> Unit,
    onResultSelected: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onAdd: (WordSearchResult, WordCardAnchor?) -> Unit,
    enabled: Boolean,
    onVisibilityChanged: (Boolean) -> Unit = {},
    editorOpen: Boolean = false,
    editor: @Composable () -> Unit = {}
): @Composable (Modifier) -> Unit {
    val tour = LocalOnboarding.current
    val closeSearchPending = tour?.state?.value?.closeSearchPending == true
    val initialValue = remember { if (editorOpen) SearchBarValue.Expanded else SearchBarValue.Collapsed }
    val searchBarState = rememberSearchBarState(
        initialValue = initialValue,
        animationSpecForExpand = SearchBarMotion,
        animationSpecForCollapse = SearchBarMotion
    )
    val textFieldState = rememberTextFieldState(initialText = search.query)
    var keyboardVisible by rememberSaveable { mutableStateOf(true) }
    var restoringResults by remember { mutableStateOf(searchBarState.progress > 0f && !keyboardVisible) }
    val completion = search.completion?.takeIf {
        textFieldState.text.toString() == search.query && textFieldState.selection.collapsed &&
            textFieldState.selection.end == search.query.length
    }
    val acceptSuggestion: (String) -> Unit = { suggestion ->
        if (textFieldState.text.toString() == search.query) {
            textFieldState.setTextAndPlaceCursorAtEnd(suggestion)
            onSearchSubmit(suggestion)
        }
    }
    val dispatchQuery by rememberUpdatedState(onQueryChange)
    val visibilityChanged by rememberUpdatedState(onVisibilityChanged)
    val scope = rememberCoroutineScope()
    val searchLabel = stringResource(
        when (search.mode) {
            WordSearchMode.DICTIONARY -> R.string.home_search_hint
            WordSearchMode.TRANSLATION -> R.string.home_search_translate_hint
            WordSearchMode.SYNONYMS -> R.string.home_search_synonyms_hint
        }
    )

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }.collect { dispatchQuery(it) }
    }
    LaunchedEffect(searchBarState) {
        snapshotFlow { searchBarState.progress > 0f }.collect { visibilityChanged(it) }
    }
    LaunchedEffect(closeSearchPending, editorOpen) {
        if (closeSearchPending && !editorOpen) {
            if (searchBarState.progress > 0f) searchBarState.animateToCollapsed()
            tour.dispatch(OnboardingViewEvent.SearchClosed)
        }
    }
    LaunchedEffect(editorOpen) {
        if (editorOpen && searchBarState.targetValue == SearchBarValue.Collapsed) searchBarState.animateToExpanded()
    }

    ExpandedFullScreenSearchBar(
        state = searchBarState,
        inputField = {
            WordSearchInput(
                searchBarState,
                textFieldState,
                enabled && !editorOpen,
                searchLabel,
                modifier = if (restoringResults) Modifier.focusProperties { canFocus = false } else Modifier,
                completion = completion,
                onAccept = acceptSuggestion,
                onSearchSubmit = onSearchSubmit,
                onBack = { scope.launch { searchBarState.animateToCollapsed() } }
            )
        },
        modifier = Modifier.semantics { paneTitle = searchLabel },
        properties = DialogProperties(dismissOnBackPress = !editorOpen)
    ) {
        val focus = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        val density = LocalDensity.current
        val ime = WindowInsets.ime
        val searchScope = rememberCoroutineScope()
        val addWord by rememberUpdatedState(onAdd)
        var handingOff by remember { mutableStateOf(false) }
        var positioned by remember { mutableStateOf(false) }
        // Material requests focus when recreating the search dialog, including after rotation.
        LaunchedEffect(ime, density) {
            restoringResults = false
            snapshotFlow { ime.getBottom(density) > 0 }.collect { keyboardVisible = it }
        }
        Box(Modifier.fillMaxSize().trackOnboardingInput().onGloballyPositioned { positioned = true }) {
            WordSearchResults(
                search = search,
                completion = completion,
                onSuggestionSelected = {
                    acceptSuggestion(it)
                    keyboard?.hide()
                },
                onModeSelected = onModeSelected,
                onResultSelected = { index ->
                    keyboard?.hide()
                    onResultSelected(index)
                },
                onLoadMore = onLoadMore,
                onAdd = { result, anchor ->
                    if (!handingOff && !editorOpen) {
                        val bottom = ime.getBottom(density)
                        focus.clearFocus(force = true)
                        keyboard?.hide()
                        if (bottom == 0) {
                            addWord(result, anchor)
                        } else {
                            handingOff = true
                            searchScope.launch {
                                // Let Android start hiding the search window's keyboard before transferring focus.
                                withTimeoutOrNull(SearchKeyboardHandoffMillis.milliseconds) {
                                    snapshotFlow { ime.getBottom(density) }.first { it < bottom }
                                }
                                addWord(result, anchor)
                                handingOff = false
                            }
                        }
                    }
                }
            )
            if (tour?.step == OnboardingStep.SEARCH && searchBarState.progress == 1f &&
                !editorOpen && search.results.isNotEmpty() && !search.isLoading
            ) {
                OnboardingOverlay(OnboardingTarget.ADD)
            }
            if (positioned && editorOpen) editor()
        }
    }

    // The dialog and its state stay here when the collapsed bar moves between slots.
    return { modifier ->
        SearchBar(
            state = searchBarState,
            inputField = { WordSearchInput(searchBarState, textFieldState, enabled, searchLabel) },
            modifier = modifier.fillMaxWidth().onboardingTarget(OnboardingTarget.SEARCH)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WordSearchInput(
    searchBarState: SearchBarState,
    textFieldState: TextFieldState,
    enabled: Boolean,
    placeholder: String,
    modifier: Modifier = Modifier,
    completion: String? = null,
    onAccept: (String) -> Unit = {},
    onSearchSubmit: ((String) -> Unit)? = null,
    onBack: (() -> Unit)? = null
) {
    val hints = LocalHints.current
    val keyboard = LocalSoftwareKeyboardController.current
    val query = textFieldState.text.toString()
    val suggestion = completion?.let { query + it.drop(query.length) }
    SearchBarDefaults.InputField(
        textFieldState = textFieldState,
        searchBarState = searchBarState,
        onSearch = { query ->
            onSearchSubmit?.invoke(query)
            keyboard?.hide()
        },
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        readOnly = onBack == null,
        outputTransformation = suggestion?.let { rememberGhostText(query, it) },
        placeholder = { Text(placeholder, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = {
            if (onBack == null) {
                Icon(Icons.Rounded.Search, contentDescription = null)
            } else {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.common_back))
                }
            }
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                Row {
                    if (suggestion != null) {
                        IconButton(enabled = enabled, onClick = {
                            hints?.discover(FeatureHint.SEARCH_COMPLETION)
                            onAccept(suggestion)
                            keyboard?.hide()
                        }) {
                            Icon(
                                Icons.AutoMirrored.Rounded.CallMade,
                                contentDescription = stringResource(R.string.home_search_accept_suggestion, suggestion),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    IconButton(enabled = enabled, onClick = { textFieldState.clearText() }) {
                        Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.home_search_clear))
                    }
                }
            }
        }
    )
}

@Composable
private fun rememberGhostText(query: String, suggestion: String): OutputTransformation {
    val color = MaterialTheme.colorScheme.onSurfaceVariant
    val alpha = remember(query, suggestion) { Animatable(0f) }
    LaunchedEffect(alpha) { alpha.animateTo(0.4f, tween(160)) }
    return remember(alpha, color) {
        OutputTransformation {
            if (originalText.toString() == query) {
                append(suggestion, query.length, suggestion.length)
                addStyle(SpanStyle(color = color.copy(alpha = alpha.value)), query.length, length)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WordSearchResults(
    search: WordSearchViewState,
    completion: String?,
    onSuggestionSelected: (String) -> Unit,
    onModeSelected: (WordSearchMode) -> Unit,
    onResultSelected: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onAdd: (WordSearchResult, WordCardAnchor?) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val showIcons = maxWidth >= 330.dp * LocalDensity.current.fontScale.coerceAtLeast(1f)
            SecondaryTabRow(selectedTabIndex = search.mode.ordinal, containerColor = Color.Transparent) {
                WordSearchMode.entries.forEach { mode ->
                    val (icon, label) = when (mode) {
                        WordSearchMode.DICTIONARY -> Icons.AutoMirrored.Rounded.MenuBook to R.string.home_search_dictionary
                        WordSearchMode.TRANSLATION -> Icons.Rounded.Translate to R.string.home_search_translation
                        WordSearchMode.SYNONYMS -> Icons.AutoMirrored.Rounded.CompareArrows to R.string.home_search_synonyms
                    }
                    Tab(selected = mode == search.mode, onClick = { onModeSelected(mode) }) {
                        Row(
                            modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (showIcons) Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                            Text(
                                stringResource(label),
                                style = MaterialTheme.typography.labelLarge.selectionLabel(mode == search.mode),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
        val hintModifier = Modifier.centeredWidth(SearchContentMaxWidth).padding(horizontal = 16.dp)
        if (completion != null) InlineHint(FeatureHint.SEARCH_COMPLETION, hintModifier)
        if (search.results.size > 1 && !search.isLoading) InlineHint(FeatureHint.SEARCH_SWIPE, hintModifier)
        if (LocalOnboarding.current?.step == OnboardingStep.SEARCH && search.query.isBlank()) {
            val example = stringResource(R.string.tour_example)
            SuggestionChip(
                onClick = { onSuggestionSelected(example) },
                label = { Text(stringResource(R.string.tour_try, example)) },
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp)
            )
        }
        AnimatedContent(
            targetState = search,
            contentKey = { it.mode },
            modifier = Modifier.fillMaxSize().clipToBounds(),
            transitionSpec = { homeTabTransition(initialState.mode.ordinal, targetState.mode.ordinal).using(null) },
            label = "word_search_tab"
        ) { page ->
            Column(Modifier.centeredWidth(SearchContentMaxWidth)) {
                val suggestions = page.suggestions.filterNot { it == completion }
                if (suggestions.isNotEmpty()) {
                    key(page.query) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(suggestions, key = { it }) { suggestion ->
                                SuggestionChip(
                                    onClick = { if (page.mode == search.mode) onSuggestionSelected(suggestion) },
                                    label = { Text(suggestion, maxLines = 1) }
                                )
                            }
                        }
                    }
                }
                WordSearchContent(
                    search = page,
                    onResultSelected = { if (page.mode == search.mode) onResultSelected(it) },
                    onLoadMore = { if (page.mode == search.mode) onLoadMore() },
                    onAdd = { result, anchor -> if (page.mode == search.mode) onAdd(result, anchor) }
                )
            }
        }
    }
}

@Composable
private fun WordSearchContent(
    search: WordSearchViewState,
    onResultSelected: (Int) -> Unit,
    onLoadMore: () -> Unit,
    onAdd: (WordSearchResult, WordCardAnchor?) -> Unit
) {
    if (search.results.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()),
            contentAlignment = if (search.error == null) Alignment.TopCenter else Alignment.Center
        ) {
            if (search.query.isNotBlank()) SearchResultsStatus(search, onLoadMore)
        }
        return
    }

    key(search.query) {
        WordSearchSelection(search, onResultSelected, onAdd) { indicatorPosition ->
            WordSearchResultsList(
                search = search,
                indicatorPosition = indicatorPosition,
                onResultSelected = onResultSelected,
                onLoadMore = onLoadMore
            )
        }
    }
}

@Composable
internal fun SearchResultsStatus(search: WordSearchViewState, onLoadMore: () -> Unit) {
    val error = search.error
    val hint = search.hint
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
        when {
            search.isLoading -> CircularProgressIndicator()
            error != null && search.nextPage == null -> ErrorNotice(error)
            error != null -> ErrorPlaceholder(error, onRetry = onLoadMore, compact = true)
            search.nextPage != null -> TextButton(onClick = onLoadMore) {
                Text(stringResource(R.string.home_search_load_more))
            }
            hint != null -> Text(hint.resolve(), color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> Text(
                stringResource(R.string.home_search_no_results, search.query.trim()),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Preview(name = "Landscape", widthDp = 860, heightDp = 380)
@Preview(name = "Tablet", widthDp = 1200, heightDp = 800)
@Composable
private fun WordSearchResultsPreview() {
    SloukaTheme {
        val apple = WordSearchResult(
            word = stringResource(R.string.preview_search_apple),
            homonym = null,
            forms = stringResource(R.string.preview_search_apple_forms),
            meanings = listOf(WordMeaning(stringResource(R.string.preview_search_apple_meaning))),
            dictionaryId = "tsblm2022",
            dictionaryName = stringResource(R.string.preview_search_dictionary),
            articleId = "яблык"
        )
        val results = listOf(
            apple,
            apple.copy(
                word = stringResource(R.string.preview_search_red_sided),
                forms = stringResource(R.string.preview_search_red_sided_forms),
                meanings = listOf(WordMeaning(stringResource(R.string.preview_search_red_sided_meaning))),
                articleId = "чырванабокі"
            )
        )
        Surface {
            WordSearchResults(
                search = WordSearchViewState(
                    query = apple.articleId,
                    results = results,
                    suggestions = listOf(results.last().word)
                ),
                completion = null,
                onSuggestionSelected = {},
                onModeSelected = {},
                onResultSelected = {},
                onLoadMore = {},
                onAdd = { _, _ -> }
            )
        }
    }
}
