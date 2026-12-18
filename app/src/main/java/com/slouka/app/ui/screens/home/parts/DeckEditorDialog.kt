package com.slouka.app.ui.screens.home.parts

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Label
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.decks.DeckCardCounts
import com.slouka.app.decks.DeckLinkVisibility
import com.slouka.app.decks.DeckVisibility
import com.slouka.app.ui.adaptive.AdaptiveActionBar
import com.slouka.app.ui.adaptive.AdaptiveDialogContent
import com.slouka.app.ui.adaptive.DeckCreationPlacement
import com.slouka.app.ui.adaptive.actionSpace
import com.slouka.app.ui.adaptive.actionViewport
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.adaptive.compactInputMode
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.animations.PredictiveBackAnimation
import com.slouka.app.ui.animations.rememberInvalidInputFeedback
import com.slouka.app.ui.hints.FeatureHint
import com.slouka.app.ui.hints.HintAnchor
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.onboarding.OnboardingOverlay
import com.slouka.app.ui.onboarding.OnboardingStep
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.onboardingTarget
import com.slouka.app.ui.onboarding.trackOnboardingInput
import com.slouka.app.ui.screens.home.model.DeckEditorViewState
import com.slouka.app.ui.screens.home.model.DecksViewEvent
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.theme.selectionLabel
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.errors.retryLabel
import com.slouka.app.ui.views.snackbars.SlidingSnackbarHost
import com.slouka.app.ui.views.snackbars.rememberErrorSnackbar

private val DeckEditorMotion = tween<Float>(420, easing = FastOutSlowInEasing)
private val DeckCoverLiftMotion = tween<Float>(220, easing = FastOutSlowInEasing)
private val DeckCardLiftMotion = tween<Float>(110, easing = FastOutSlowInEasing)
internal val DeckCardLift = 6.dp

@Composable
internal fun DeckEditorDialog(
    draft: DeckEditorViewState,
    anchor: Rect?,
    anchorShape: RoundedCornerShape,
    onEvent: (DecksViewEvent) -> Unit,
    cardLift: Animatable<Float, AnimationVector1D>? = null,
    creationMotion: Animatable<Float, AnimationVector1D>? = null
) {
    val startingBounds = remember { anchor }
    val outlined = !draft.isEditing && currentAppWindowInfo().deckCreation == DeckCreationPlacement.LIST
    val motion = creationMotion ?: remember { Animatable(if (startingBounds == null) 1f else 0f) }
    val coverLift = remember { Animatable(0f) }
    val dispatch by rememberUpdatedState(onEvent)
    val onDismiss = { if (draft.canEdit) dispatch(DecksViewEvent.DismissEditor) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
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
        val liftDistance = with(LocalDensity.current) { DeckCardLift.toPx() }
        var origin by remember { mutableStateOf(Offset.Unspecified) }
        val positioned = origin.isSpecified
        val fullyOpen by remember(motion) { derivedStateOf { motion.value == 1f } }
        val bounds = anchor ?: startingBounds
        PredictiveBackAnimation(draft.canEdit && positioned, motion, onDismiss)

        LaunchedEffect(positioned, draft.isClosing) {
            if (positioned) {
                if (!draft.isClosing) cardLift?.animateTo(1f, DeckCardLiftMotion)
                if (draft.isSaved && !draft.isEditing) coverLift.animateTo(1f, DeckCoverLiftMotion)
                motion.animateTo(if (draft.isClosing) 0f else 1f, DeckEditorMotion)
                if (draft.isClosing) {
                    cardLift?.animateTo(0f, DeckCardLiftMotion)
                    dispatch(DecksViewEvent.EditorClosed)
                }
            }
        }

        AdaptiveDialogContent(
            maxWidth = 560.dp,
            maxHeight = if (draft.isEditing) 560.dp else 440.dp,
            modifier = Modifier.onGloballyPositioned { origin = it.localToScreen(Offset.Zero) },
            progress = { motion.value },
            anchor = bounds?.let { source ->
                {
                    if (origin.isSpecified) source.translate(-origin - Offset(0f, liftDistance * (cardLift?.value ?: 0f)))
                    else null
                }
            },
            shape = anchorShape,
            container = if (draft.isEditing || outlined) colors.surfaceContainerHighest else colors.primaryContainer,
            containerAlpha = { if (outlined) (it * 6f).coerceAtMost(1f) else 1f }
        ) {
            Box(Modifier.fillMaxSize().trackOnboardingInput().graphicsLayer {
                alpha = editorContentProgress(motion.value, draft.isEditing)
            }) {
                DeckEditorForm(
                    draft,
                    enabled = fullyOpen && draft.canEdit,
                    onEvent = dispatch,
                    coverModifier = Modifier.graphicsLayer {
                        val entrance = if (draft.isSaved) 1f else editorContentProgress(motion.value, draft.isEditing)
                        val distance = if (draft.isEditing) 16.dp.toPx() else size.height * 0.75f + 24.dp.toPx()
                        translationY = distance * (1f - entrance) - 12.dp.toPx() * coverLift.value
                    }
                )
                if (LocalOnboarding.current?.step == OnboardingStep.CREATE && !draft.isEditing &&
                    fullyOpen && draft.canEdit && draft.requestError == null && draft.nameError == null
                ) {
                    OnboardingOverlay(if (draft.name.isBlank()) OnboardingTarget.NAME else OnboardingTarget.SAVE_DECK)
                }
            }
        }
    }
}

private fun editorContentProgress(progress: Float, editing: Boolean): Float {
    val start = if (editing) 0.15f else 0.5f
    return ((progress - start) / (1f - start)).coerceIn(0f, 1f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun DeckEditorForm(
    draft: DeckEditorViewState,
    enabled: Boolean,
    onEvent: (DecksViewEvent) -> Unit,
    coverModifier: Modifier = Modifier
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val title = stringResource(if (draft.isEditing) R.string.decks_edit else R.string.decks_add)
    val seconds = rememberRetrySeconds(draft.requestError)
    val typing = compactInputMode()
    val floating = currentAppWindowInfo().useFloatingEditorActions
    val snackbar = rememberErrorSnackbar(draft.requestError)
    val submit = {
        if (enabled && seconds == 0) {
            focus.clearFocus()
            keyboard?.hide()
            onEvent(DecksViewEvent.Save)
        }
    }
    Scaffold(
        modifier = Modifier.fillMaxSize().semantics { paneTitle = title },
        topBar = {
            if (!typing) TopAppBar(
                title = { Text(title) },
                navigationIcon = {
                    IconButton(
                        enabled = enabled,
                        onClick = {
                            focus.clearFocus()
                            keyboard?.hide()
                            onEvent(DecksViewEvent.DismissEditor)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                    }
                }
            )
        },
        snackbarHost = { SlidingSnackbarHost(snackbar) },
        bottomBar = {
            if (!typing) AdaptiveActionBar(floating, modifier = Modifier.imePadding()) { buttonModifier ->
                Button(
                    onClick = submit,
                    enabled = enabled && seconds == 0,
                    modifier = buttonModifier.centeredWidth(440.dp).onboardingTarget(OnboardingTarget.SAVE_DECK)
                ) {
                    if (draft.isSubmitting) {
                        CircularProgressIndicator(Modifier.size(ButtonDefaults.IconSize), strokeWidth = 2.dp)
                        Spacer(Modifier.width(ButtonDefaults.IconSpacing))
                    }
                    val action = if (draft.isEditing) R.string.decks_save else R.string.decks_create
                    PrimaryButtonLabel(retryLabel(action, seconds))
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().actionViewport(padding, floating).consumeWindowInsets(padding).imePadding()
                .verticalScroll(rememberScrollState()).padding(bottom = padding.actionSpace(floating)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 440.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(
                        if (draft.isEditing) R.string.decks_edit_description else R.string.decks_create_description
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                DeckEditorCover(
                    draft = draft,
                    enabled = enabled,
                    onNameChange = { onEvent(DecksViewEvent.NameChanged(it)) },
                    onVisibilityChange = { onEvent(DecksViewEvent.VisibilityChanged(it)) },
                    onDone = submit,
                    modifier = coverModifier
                )
            }
        }
    }
}

@Composable
private fun DeckEditorCover(
    draft: DeckEditorViewState,
    enabled: Boolean,
    onNameChange: (String) -> Unit,
    onVisibilityChange: (DeckLinkVisibility) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val spineColor = colors.primary.copy(alpha = 0.45f)
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surfaceContainerHighest,
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(
            modifier = Modifier
                .drawBehind {
                    val spineWidth = 6.dp.toPx()
                    val start = if (layoutDirection == LayoutDirection.Ltr) 0f else size.width - spineWidth
                    drawRect(spineColor, topLeft = Offset(start, 0f), size = Size(spineWidth, size.height))
                }
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_nav_decks_rounded_outline),
                contentDescription = null,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(48.dp)
                    .background(colors.secondaryContainer, RoundedCornerShape(14.dp))
                    .padding(12.dp)
            )
            OutlinedTextField(
                value = draft.name,
                onValueChange = onNameChange,
                modifier = Modifier.fillMaxWidth().onboardingTarget(OnboardingTarget.NAME).rememberInvalidInputFeedback(draft.invalidAttempt),
                label = { Text(stringResource(R.string.decks_name)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Rounded.Label, contentDescription = null) },
                enabled = enabled,
                singleLine = true,
                isError = draft.nameError != null,
                supportingText = draft.nameError?.let { error -> { Text(error.resolve()) } },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onDone() })
            )
            if (draft.isEditing) {
                DeckVisibilitySelector(draft.visibility, enabled, onVisibilityChange)
            }
        }
    }
}

@Composable
private fun DeckVisibilitySelector(
    visibility: DeckVisibility,
    enabled: Boolean,
    onVisibilityChange: (DeckLinkVisibility) -> Unit
) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(R.string.decks_visibility), style = MaterialTheme.typography.labelLarge)
        val hints = LocalHints.current
        Box {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                DeckLinkVisibility.entries.forEachIndexed { index, option ->
                    SegmentedButton(
                        selected = option.deckVisibility == visibility,
                        onClick = {
                            if (option == DeckLinkVisibility.BY_LINK) hints?.discover(FeatureHint.DECK_LINK)
                            onVisibilityChange(option)
                        },
                        enabled = enabled,
                        shape = SegmentedButtonDefaults.itemShape(index, DeckLinkVisibility.entries.size),
                        icon = {
                            val icon = when (option) {
                                DeckLinkVisibility.PRIVATE -> Icons.Rounded.Lock
                                DeckLinkVisibility.BY_LINK -> Icons.Rounded.Link
                            }
                            Icon(icon, contentDescription = null, modifier = Modifier.size(SegmentedButtonDefaults.IconSize))
                        },
                        label = {
                            val label = when (option) {
                                DeckLinkVisibility.PRIVATE -> R.string.decks_visibility_private
                                DeckLinkVisibility.BY_LINK -> R.string.decks_visibility_by_link
                            }
                            Text(
                                stringResource(label),
                                style = MaterialTheme.typography.labelLarge.selectionLabel(option.deckVisibility == visibility)
                            )
                        }
                    )
                }
            }
            if (enabled && visibility == DeckVisibility.PRIVATE) HintAnchor(FeatureHint.DECK_LINK)
        }
        val description = when (visibility) {
            DeckVisibility.PRIVATE -> R.string.decks_visibility_private_description
            DeckVisibility.BY_LINK -> R.string.decks_visibility_by_link_description
            DeckVisibility.PUBLIC -> R.string.decks_visibility_public_description
        }
        Text(
            stringResource(description),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Preview(showBackground = true)
@Preview(name = "Landscape", widthDp = 860, heightDp = 380)
@Composable
private fun DeckEditorFormPreview() {
    SloukaTheme { DeckEditorForm(DeckEditorViewState(), enabled = true, onEvent = {}) }
}

@Preview(showBackground = true)
@Composable
private fun DeckEditorVisibilityPreview() {
    val deck = Deck("preview", stringResource(R.string.preview_deck_everyday), DeckVisibility.BY_LINK, DeckCardCounts(10, 4, 3))
    SloukaTheme { DeckEditorForm(DeckEditorViewState(original = deck), enabled = true, onEvent = {}) }
}
