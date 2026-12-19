package com.slouka.app.ui.screens.wordcard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.slouka.app.R
import com.slouka.app.ui.adaptive.AdaptiveActionBar
import com.slouka.app.ui.adaptive.AdaptiveDialogContent
import com.slouka.app.ui.adaptive.FormMaxWidth
import com.slouka.app.ui.adaptive.actionSpace
import com.slouka.app.ui.adaptive.actionViewport
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.adaptive.compactInputMode
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.animations.PredictiveBackAnimation
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.onboarding.OnboardingOverlay
import com.slouka.app.ui.onboarding.OnboardingStep
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.onboardingTarget
import com.slouka.app.ui.onboarding.trackOnboardingInput
import com.slouka.app.ui.screens.wordcard.model.WordCardDeck
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewEvent
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewState
import com.slouka.app.ui.screens.wordcard.model.WordCardField
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.buttons.EditorCloseButton
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel
import com.slouka.app.ui.views.buttons.creationReveal
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.decos.ExpansionArrow
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.errors.retryLabel
import com.slouka.app.ui.views.snackbars.SlidingSnackbarHost
import com.slouka.app.ui.views.snackbars.rememberErrorSnackbar
import com.slouka.app.words.WordMeaning
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.first

private const val WordEditorOpenMillis = 400
private const val WordEditorCloseMillis = 320

@Composable
internal fun WordCardEditorDialog(
    state: WordCardEditorViewState,
    anchor: WordCardAnchor?,
    creationMotion: Animatable<Float, AnimationVector1D>?,
    onEvent: (WordCardEditorViewEvent) -> Unit
) {
    val dispatch by rememberUpdatedState(onEvent)
    val dismiss = { dispatch(WordCardEditorViewEvent.Dismiss) }
    Dialog(
        onDismissRequest = dismiss,
        properties = DialogProperties(
            dismissOnBackPress = !state.isSaving && !state.isClosing,
            dismissOnClickOutside = false,
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        val window = (LocalView.current.parent as DialogWindowProvider).window
        SideEffect {
            window.setDimAmount(0f)
            window.setWindowAnimations(0)
        }
        val colors = MaterialTheme.colorScheme
        val focus = LocalFocusManager.current
        val keyboard = LocalSoftwareKeyboardController.current
        val density = LocalDensity.current
        val ime = WindowInsets.ime
        var origin by remember { mutableStateOf(Offset.Unspecified) }
        var imeReady by rememberSaveable { mutableStateOf(false) }
        val motion = creationMotion ?: remember { Animatable(if (anchor == null && !state.isClosing) 1f else 0f) }
        val positioned = origin.isSpecified
        val fullyOpen by remember { derivedStateOf { motion.value == 1f } }
        val canInteract = fullyOpen && imeReady && !state.isClosing
        LaunchedEffect(fullyOpen) {
            if (fullyOpen && !imeReady) {
                snapshotFlow { ime.getBottom(density) }.first { it == 0 }
                imeReady = true
            }
        }

        PredictiveBackAnimation(
            enabled = positioned && !state.isSaving && !state.isClosing && !state.isDeckPickerOpen,
            progress = motion,
            onDismiss = dismiss
        )
        LaunchedEffect(positioned, state.isClosing) {
            if (positioned) {
                val target = if (state.isClosing) 0f else 1f
                val duration = if (state.isClosing) {
                    focus.clearFocus(force = true)
                    keyboard?.hide()
                    (WordEditorCloseMillis * motion.value).roundToInt()
                } else WordEditorOpenMillis
                motion.animateTo(target, tween(duration, easing = FastOutSlowInEasing))
                if (state.isClosing) dispatch(WordCardEditorViewEvent.Closed)
            }
        }

        AdaptiveDialogContent(
            maxWidth = 640.dp,
            maxHeight = 800.dp,
            modifier = Modifier.onGloballyPositioned { origin = it.localToScreen(Offset.Zero) },
            progress = { motion.value },
            imeReady = imeReady,
            anchor = anchor?.let { source ->
                {
                    if (origin.isSpecified) {
                        val bounds = if (state.isClosing) source.currentBounds() ?: source.bounds else source.bounds
                        bounds.translate(-origin)
                    } else null
                }
            },
            shape = anchor?.shape ?: RoundedCornerShape(0.dp),
            container = if (creationMotion != null) colors.background else anchor?.color ?: colors.background,
            containerAlpha = { if (creationMotion != null) creationReveal(it) else (it * 6f).coerceAtMost(1f) }
        ) {
            Box(
                Modifier.fillMaxSize().trackOnboardingInput()
                    .then(if (canInteract) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() })
                    .graphicsLayer {
                        val progress = motion.value
                        alpha = ((progress - 0.18f) / 0.62f).coerceIn(0f, 1f)
                        translationY = 16.dp.toPx() * (1f - progress)
                    }
            ) {
                WordCardEditor(state, onEvent, imeReady = imeReady)
                if (LocalOnboarding.current?.step == OnboardingStep.SEARCH && canInteract && !state.isEditing &&
                    !state.isSaving && !state.isDeckPickerOpen && state.error == null && state.fieldErrors.isEmpty()
                ) {
                    OnboardingOverlay(if (state.deck == null) OnboardingTarget.PICK else OnboardingTarget.SAVE_CARD)
                }
            }
            if (!canInteract) {
                Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures {} })
            }
        }
        if (positioned && state.isDeckPickerOpen) WordCardDeckPicker(state, onEvent)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WordCardEditor(
    state: WordCardEditorViewState,
    onEvent: (WordCardEditorViewEvent) -> Unit,
    imeReady: Boolean = true
) {
    val snackbar = rememberErrorSnackbar(state.error)
    val typing = compactInputMode()
    val floating = currentAppWindowInfo().useFloatingEditorActions
    val keyboard = if (imeReady) Modifier.imePadding() else Modifier
    Scaffold(
        modifier = Modifier.fillMaxSize().then(if (floating) Modifier else keyboard),
        snackbarHost = { SlidingSnackbarHost(snackbar) },
        topBar = {
            if (!typing) TopAppBar(
                title = {
                    Text(stringResource(if (state.isEditing) R.string.word_card_editor_edit else R.string.word_card_editor_add))
                },
                navigationIcon = {
                    EditorCloseButton(R.string.word_card_editor_close, enabled = !state.isSaving) {
                        onEvent(WordCardEditorViewEvent.Dismiss)
                    }
                }
            )
        },
        bottomBar = {
            AnimatedVisibility(
                visible = !typing,
                enter = slideInVertically(tween(220)) { it } + fadeIn(),
                exit = slideOutVertically(tween(160)) { it } + fadeOut()
            ) {
                WordCardEditorActions(state, onEvent, floating)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().actionViewport(padding, floating)
                .then(if (floating) keyboard else Modifier)
                .centeredWidth(640.dp)
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.actionSpace(floating))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WordCardTextField(
                state = state,
                field = WordCardField.Word,
                value = state.word,
                onValueChange = { onEvent(WordCardEditorViewEvent.WordChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.word_card_editor_word)) },
                readOnly = state.isEditing,
                enabled = !state.isSaving,
                singleLine = true
            )
            state.meanings.forEachIndexed { index, meaning ->
                WordCardMeaningFields(
                    state = state,
                    meaning = meaning,
                    index = index,
                    canRemove = !state.isEditing && state.meanings.size > 1,
                    enabled = !state.isSaving,
                    onEvent = onEvent
                )
            }
            if (!state.isEditing) {
                TextButton(onClick = { onEvent(WordCardEditorViewEvent.AddMeaning) }, enabled = !state.isSaving) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Text(stringResource(R.string.word_card_editor_add_meaning), Modifier.padding(start = 8.dp))
                }
            }
            WordCardTextField(
                state = state,
                field = WordCardField.Note,
                value = state.note,
                onValueChange = { onEvent(WordCardEditorViewEvent.NoteChanged(it)) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.word_card_editor_note)) },
                minLines = 2,
                enabled = !state.isSaving
            )
        }
    }
}

@Composable
private fun WordCardEditorActions(
    state: WordCardEditorViewState,
    onEvent: (WordCardEditorViewEvent) -> Unit,
    floating: Boolean
) {
    val focusManager = LocalFocusManager.current
    val chooseDeck: @Composable () -> Unit = {
        val label = state.deck?.name
            ?: stringResource(if (state.isLoadingDecks) R.string.word_card_editor_deck else R.string.decks_choose)
        val deckRow: @Composable () -> Unit = {
            ListItem(
                headlineContent = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                overlineContent = if (floating || state.deck == null && state.isLoadingDecks) null
                else { { Text(stringResource(R.string.word_card_editor_deck)) } },
                leadingContent = { Icon(painterResource(R.drawable.ic_nav_decks_rounded_outline), contentDescription = null) },
                trailingContent = {
                    if (state.isLoadingDecks && state.deck == null) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                    } else if (!state.isEditing) {
                        ExpansionArrow(state.isDeckPickerOpen)
                    }
                },
                colors = ListItemDefaults.colors(containerColor = Color.Transparent)
            )
        }
        val shape = MaterialTheme.shapes.large
        val color = if (floating) Color.Transparent else MaterialTheme.colorScheme.surfaceContainerHigh
        if (state.isEditing) {
            Surface(shape = shape, color = color, content = deckRow)
        } else {
            Surface(
                onClick = {
                    focusManager.clearFocus()
                    onEvent(WordCardEditorViewEvent.OpenDeckPicker)
                },
                enabled = !state.isSaving,
                modifier = Modifier.onboardingTarget(OnboardingTarget.PICK),
                shape = shape,
                color = color,
                content = deckRow
            )
        }
    }
    val save: @Composable (Modifier) -> Unit = { modifier ->
        val seconds = rememberRetrySeconds(state.error)
        Button(
            onClick = {
                focusManager.clearFocus()
                onEvent(WordCardEditorViewEvent.Save)
            },
            modifier = modifier.onboardingTarget(OnboardingTarget.SAVE_CARD),
            enabled = state.deck != null && !state.isSaving && seconds == 0
        ) {
            if (state.isSaving) {
                CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
            } else {
                val action = if (state.isEditing) R.string.decks_save else R.string.word_card_editor_save
                PrimaryButtonLabel(retryLabel(action, seconds))
            }
        }
    }
    AdaptiveActionBar(
        floating = floating,
        maxWidth = FormMaxWidth,
        panelPadding = PaddingValues(start = 4.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        compactColor = MaterialTheme.colorScheme.surfaceContainer
    ) { buttonModifier ->
        if (floating) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { chooseDeck() }
                save(buttonModifier)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                chooseDeck()
                save(buttonModifier.fillMaxWidth())
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(name = "Landscape", widthDp = 860, heightDp = 380)
@Composable
private fun WordCardEditorPreview() {
    SloukaTheme {
        WordCardEditor(
            state = WordCardEditorViewState(
                word = stringResource(R.string.preview_search_apple),
                meanings = listOf(WordMeaning(stringResource(R.string.preview_search_apple_meaning))),
                deck = WordCardDeck("preview", stringResource(R.string.home_page_decks))
            ),
            onEvent = {}
        )
    }
}
