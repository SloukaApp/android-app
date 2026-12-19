package com.slouka.app.ui.screens.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.Crossfade
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.decks.Deck
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.animations.PredictiveBackAnimation
import com.slouka.app.ui.animations.rememberListItemDeparture
import com.slouka.app.ui.onboarding.HomeOnboarding
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.onboarding.OnboardingStep
import com.slouka.app.ui.onboarding.OnboardingTarget
import com.slouka.app.ui.onboarding.OnboardingViewEvent
import com.slouka.app.ui.onboarding.onboardingTarget
import com.slouka.app.ui.screens.activity.ActivityDialog
import com.slouka.app.ui.screens.activity.activityLocale
import com.slouka.app.ui.screens.deckcards.CreateCardAction
import com.slouka.app.ui.screens.deckcards.DeckCardsPlaceholder
import com.slouka.app.ui.screens.deckcards.DeckCardsScreen
import com.slouka.app.ui.screens.deckcards.DeckWordMenuOverlay
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewEffect
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewEvent
import com.slouka.app.ui.screens.deckcards.model.DeckCardsViewModel
import com.slouka.app.ui.screens.home.model.ActivitySource
import com.slouka.app.ui.screens.home.model.DecksViewEffect
import com.slouka.app.ui.screens.home.model.DecksViewEvent
import com.slouka.app.ui.screens.home.model.DecksViewModel
import com.slouka.app.ui.screens.home.model.DecksViewState
import com.slouka.app.ui.screens.home.model.HomePage
import com.slouka.app.ui.screens.home.model.HomeViewEvent
import com.slouka.app.ui.screens.home.model.HomeViewModel
import com.slouka.app.ui.screens.home.model.HomeViewState
import com.slouka.app.ui.screens.home.model.StreakViewState
import com.slouka.app.ui.screens.home.parts.AccountQuickMenu
import com.slouka.app.ui.screens.home.parts.DeckCardAnchor
import com.slouka.app.ui.screens.home.parts.DeckManagementOverlay
import com.slouka.app.ui.screens.home.parts.DeckMotionCover
import com.slouka.app.ui.screens.home.parts.DeckPaneSwitch
import com.slouka.app.ui.screens.home.parts.DeckPanes
import com.slouka.app.ui.screens.home.parts.DeckReturnMotionMillis
import com.slouka.app.ui.screens.home.parts.DeckStackMotion
import com.slouka.app.ui.screens.home.parts.DecksPageView
import com.slouka.app.ui.screens.home.parts.HomeActivityCard
import com.slouka.app.ui.screens.home.parts.HomeNavigationItem
import com.slouka.app.ui.screens.home.parts.HomePageView
import com.slouka.app.ui.screens.home.parts.HomeScaffold
import com.slouka.app.ui.screens.home.parts.HomeTabMotionMillis
import com.slouka.app.ui.screens.home.parts.StreakCelebration
import com.slouka.app.ui.screens.home.parts.StreakCelebrationMotion
import com.slouka.app.ui.screens.home.parts.StreakIndicator
import com.slouka.app.ui.screens.home.parts.centerOnScreen
import com.slouka.app.ui.screens.home.parts.deckShareIntent
import com.slouka.app.ui.screens.home.parts.homeTabTransition
import com.slouka.app.ui.screens.home.parts.rememberCreateDeckAction
import com.slouka.app.ui.screens.home.parts.rememberHomeWordSearch
import com.slouka.app.ui.screens.home.parts.visibleCardRows
import com.slouka.app.ui.screens.practice.PracticeDialog
import com.slouka.app.ui.screens.practice.PracticeHomeCard
import com.slouka.app.ui.screens.practice.model.PracticeViewEffect
import com.slouka.app.ui.screens.practice.model.PracticeViewEvent
import com.slouka.app.ui.screens.practice.model.PracticeViewModel
import com.slouka.app.ui.screens.wordcard.WordCardEditorDialog
import com.slouka.app.ui.screens.wordcard.model.WordCardDeck
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorSource
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewEvent
import com.slouka.app.ui.screens.wordcard.model.WordCardEditorViewModel
import com.slouka.app.ui.theme.LocalDynamicAnimations
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.buttons.rememberCreationMotion
import com.slouka.app.ui.views.cards.DeckPickerSheet
import com.slouka.app.ui.views.cards.WordCardAnchor
import com.slouka.app.ui.views.cards.wordCardAnchor
import com.slouka.app.ui.views.decos.FlameMode
import com.slouka.app.ui.views.decos.MemberAvatar
import com.slouka.app.words.WordSearchResult
import kotlin.math.roundToInt

private val HomeNavigationPages = HomeNavigationItem.entries.map { it.page }

private fun AnimatedContentTransitionScope<HomePage>.homePageTransition(
    isOpeningDeck: Boolean,
    isReturningDeck: Boolean,
    isReturningPage: Boolean,
    titleTravel: Int? = null
): ContentTransform = homeTabTransition(
    from = HomeNavigationPages.indexOf(initialState).coerceAtLeast(0),
    to = HomeNavigationPages.indexOf(targetState).coerceAtLeast(0),
    openingDeck = isOpeningDeck && initialState == HomePage.DECKS && targetState == HomePage.CARDS,
    returningDeck = isReturningDeck && initialState == HomePage.CARDS && targetState == HomePage.DECKS,
    isReturningPage = isReturningPage,
    titleTravel = titleTravel
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScreen(
    state: HomeViewState,
    event: (HomeViewEvent) -> Unit,
    avatarModifier: Modifier = Modifier,
    showPageContent: Boolean = true,
    isInteractive: Boolean = true,
    finishingLogout: Boolean = false,
    finishingPasswordChange: Boolean = false,
    animateOnEnter: Boolean = false,
    keepAvatarInPlace: Boolean = false,
    cardsDeckTitle: String? = null,
    hasDecks: Boolean = false,
    isOpeningDeck: Boolean = false,
    isReturningDeck: Boolean = false,
    isReturningPage: Boolean = false,
    canCelebrateStreak: Boolean = true,
    onStreakAnchorChanged: (WordCardAnchor?) -> Unit = {},
    pageTransition: Transition<HomePage> = updateTransition(state.page, label = "home_page"),
    onPageBack: () -> Unit = {},
    onAddWord: (WordSearchResult, WordCardAnchor?) -> Unit = { _, _ -> },
    searchEditorOpen: Boolean = false,
    searchEditor: @Composable () -> Unit = {},
    onSearchVisibilityChanged: (Boolean) -> Unit = {},
    predictivePageBack: @Composable (Boolean) -> Unit = {},
    practiceContent: @Composable (Boolean) -> Unit = {},
    activityContent: @Composable (Boolean) -> Unit = {},
    decksAction: @Composable (Boolean) -> Unit = {},
    cardsAction: @Composable (Boolean) -> Unit = {},
    decksOverlay: @Composable () -> Unit = {},
    cardsOverlay: @Composable () -> Unit = {},
    deckOpeningOverlay: @Composable BoxScope.() -> Unit = {},
    cardsContent: @Composable (Modifier, SharedTransitionScope?) -> Unit = { _, _ -> },
    decksContent: @Composable (Modifier, Offset) -> Unit = { modifier, _ ->
        DecksPageView(state = DecksViewState(nextOffset = null), onEvent = {}, modifier = modifier)
    }
) {
    val pageAppearance = remember { Animatable(if (animateOnEnter || !showPageContent) 0f else 1f) }
    val contentVisible by remember { derivedStateOf { pageAppearance.value > 0f } }
    val appearance = pageAppearance.asState()
    val ready by remember { derivedStateOf { pageAppearance.value == 1f } }
    val showAccountMenu = isInteractive || finishingLogout
    val accountMenuMotion = remember { Animatable(if (state.accountMenu.isOpen) 1f else 0f) }
    var accountAvatarOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var pageOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var pageWidth by remember { mutableIntStateOf(0) }
    val showsStreak = state.page != HomePage.CARDS || state.cardsReturnDeckId == null
    var rootOrigin by remember { mutableStateOf(Offset.Unspecified) }
    var streakOrigin by remember(showsStreak) { mutableStateOf(Offset.Unspecified) }
    var streakLabelCenter by remember(showsStreak) { mutableStateOf(Offset.Unspecified) }
    val animated = LocalDynamicAnimations.current
    val previousStreak = state.streak.previousDays.takeIf { animated }
    if (!animated && state.streak.previousDays != null) {
        LaunchedEffect(state.streak.days) {
            event(HomeViewEvent.StreakCelebrationFinished(state.streak.days))
        }
    }
    val celebrating = previousStreak != null && canCelebrateStreak && ready && isInteractive &&
        !isReturningPage && !state.accountMenu.isOpen && showsStreak && rootOrigin.isSpecified &&
        streakOrigin.isSpecified && streakLabelCenter.isSpecified
    val streakMotion = if (celebrating) remember(state.streak.days) { StreakCelebrationMotion() } else null
    val streakLayer = rememberGraphicsLayer()
    val streakIgnited = streakMotion?.ignited == true
    val streakBurning = streakIgnited || (previousStreak == null && state.streak.activeToday)
    val streakDays = if (streakIgnited) state.streak.days else previousStreak ?: state.streak.days
    val focusManager = LocalFocusManager.current
    val controlsEnabled = ready && isInteractive && !isReturningPage

    LaunchedEffect(showPageContent) {
        val target = if (showPageContent) 1f else 0f
        if (pageAppearance.value != target) pageAppearance.animateTo(target, tween(320))
    }

    val backEnabled = state.page != HomePage.HOME && contentVisible && isInteractive && !celebrating
    BackHandler(enabled = backEnabled, onBack = onPageBack)
    predictivePageBack(backEnabled)
    BackHandler(enabled = celebrating) {}

    val window = currentAppWindowInfo()
    val split = window.useDeckPanes && hasDecks
    val topReveal = Modifier.revealHomeContent(appearance, contentVisible, startOffset = (-32).dp)
    val search = rememberHomeWordSearch(
        search = state.search,
        onQueryChange = { event(HomeViewEvent.QueryChanged(it)) },
        onSearchSubmit = { event(HomeViewEvent.SearchSubmitted(it)) },
        onModeSelected = { event(HomeViewEvent.SearchModeSelected(it)) },
        onResultSelected = { event(HomeViewEvent.SearchResultSelected(it)) },
        onLoadMore = { event(HomeViewEvent.LoadMoreSearchResults) },
        onAdd = onAddWord,
        enabled = controlsEnabled,
        onVisibilityChanged = onSearchVisibilityChanged,
        editorOpen = searchEditorOpen,
        editor = searchEditor
    )

    Box(Modifier.fillMaxSize().onGloballyPositioned { rootOrigin = it.localToScreen(Offset.Zero) }) {
        HomeScaffold(
            window = window,
            page = state.page,
            navigationEnabled = controlsEnabled && !celebrating,
            onPageSelected = { event(HomeViewEvent.PageSelected(it)) },
            modifier = if (celebrating) Modifier.clearAndSetSemantics { hideFromAccessibility() } else Modifier,
            topReveal = topReveal,
            navigationReveal = Modifier.revealHomeContent(appearance, contentVisible, startOffset = 32.dp),
            search = search,
            title = {
                pageTransition.AnimatedContent(
                    modifier = Modifier.fillMaxWidth().clipToBounds(),
                    contentAlignment = if (window.useNavigationRail) Alignment.CenterStart else Alignment.Center,
                    transitionSpec = {
                        homePageTransition(isOpeningDeck, isReturningDeck, isReturningPage, titleTravel = pageWidth)
                    }
                ) { page ->
                    val title = when (page) {
                        HomePage.DECKS -> cardsDeckTitle?.takeIf { split } ?: stringResource(R.string.home_page_decks)
                        HomePage.CARDS -> cardsDeckTitle ?: stringResource(R.string.home_page_cards)
                        HomePage.HOME, HomePage.DICTIONARY, HomePage.ACCOUNT -> stringResource(R.string.home_page_dashboard)
                    }
                    Crossfade(title, animationSpec = tween(180), label = "home_title") { label ->
                        Text(
                            label,
                            modifier = Modifier.fillMaxWidth().then(
                                if (page == state.page) Modifier
                                else Modifier.clearAndSetSemantics { hideFromAccessibility() }
                            ),
                            textAlign = if (window.useNavigationRail) TextAlign.Start else TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            },
            leading = {
                if (!showsStreak) {
                    IconButton(
                        onClick = onPageBack,
                        modifier = topReveal,
                        enabled = controlsEnabled
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                    }
                } else {
                    val mode = when {
                        !streakBurning -> FlameMode.REST
                        animated && state.dynamicFlameEnabled -> FlameMode.BURNING
                        else -> FlameMode.BURNING_STATIC
                    }
                    val streakColor = MaterialTheme.colorScheme.surface
                    StreakIndicator(
                        days = streakDays,
                        mode = mode,
                        animateStateChanges = animated && state.animateFlameChanges,
                        ignite = streakIgnited,
                        onClick = if (controlsEnabled && canCelebrateStreak && !celebrating &&
                            !state.accountMenu.isOpen && !state.isActivityOpen
                        ) { { event(HomeViewEvent.OpenActivity(ActivitySource.STREAK)) } } else null,
                        modifier = topReveal.padding(start = 12.dp).onboardingTarget(OnboardingTarget.STREAK)
                            .onGloballyPositioned {
                                streakOrigin = it.localToScreen(Offset.Zero)
                                onStreakAnchorChanged(it.wordCardAnchor(streakColor, RoundedCornerShape(50)))
                            }
                            .drawWithContent {
                                if (celebrating) {
                                    streakLayer.record { this@drawWithContent.drawContent() }
                                } else drawContent()
                            },
                        labelModifier = Modifier.onGloballyPositioned {
                            streakLabelCenter = it.centerOnScreen()
                        }
                    )
                }
            },
            avatar = {
                // Keep the landing point fixed while the rest of the bar slides in.
                IconButton(
                    modifier = if (keepAvatarInPlace) Modifier else topReveal,
                    enabled = controlsEnabled && !state.accountMenu.isLoggingOut,
                    onClick = {
                        focusManager.clearFocus()
                        event(HomeViewEvent.OpenAccountMenu)
                    }
                ) {
                    MemberAvatar(
                        contentDescription = stringResource(R.string.account_menu_open),
                        modifier = avatarModifier
                            .onGloballyPositioned { accountAvatarOrigin = it.centerOnScreen() }
                            .graphicsLayer {
                                alpha = if (showAccountMenu && accountMenuMotion.value > 0f) 0f else 1f
                            }
                    )
                }
            },
            floatingActionButton = {
                if (!window.useDeckPanes && (state.page == HomePage.DECKS || state.page == HomePage.CARDS)) {
                    Box(Modifier.revealHomeContent(appearance, contentVisible, startOffset = 32.dp)) {
                        if (state.page == HomePage.DECKS) decksAction(controlsEnabled)
                        else cardsAction(controlsEnabled)
                    }
                }
            }
        ) { innerPadding ->
            val pageModifier = Modifier
                .padding(innerPadding)
                .revealHomeContent(appearance, contentVisible, startOffset = 8.dp)
            Box(pageModifier.fillMaxSize().clipToBounds().onSizeChanged { pageWidth = it.width }) {
                pageTransition.AnimatedContent(
                    modifier = Modifier.fillMaxSize().onGloballyPositioned { pageOrigin = it.localToScreen(Offset.Zero) },
                    transitionSpec = { homePageTransition(isOpeningDeck, isReturningDeck, isReturningPage) }
                ) { page ->
                    when (page) {
                        HomePage.HOME, HomePage.DICTIONARY, HomePage.ACCOUNT -> HomePageView(
                            practice = practiceContent,
                            activity = activityContent,
                            enabled = contentVisible && !isReturningPage,
                            modifier = Modifier.fillMaxSize()
                        )
                        HomePage.DECKS -> if (split) {
                            DeckPanes(
                                decks = { decksContent(it, pageOrigin) },
                                cards = cardsContent,
                                cardsAction = { cardsAction(controlsEnabled && state.page == page) }
                            )
                        } else decksContent(Modifier.fillMaxSize(), pageOrigin)
                        HomePage.CARDS -> cardsContent(Modifier.fillMaxSize(), null)
                    }
                }
                deckOpeningOverlay()
            }
        }

        if (isInteractive && state.page == HomePage.DECKS) decksOverlay()
        if (isInteractive && (state.page == HomePage.CARDS || split && state.page == HomePage.DECKS)) cardsOverlay()

        if (showAccountMenu) {
            AccountQuickMenu(
                state = state.accountMenu,
                accountEmail = state.accountEmail,
                avatarOrigin = accountAvatarOrigin,
                motion = accountMenuMotion,
                hideCard = finishingPasswordChange,
                onEvent = event
            )
        }
        HomeOnboarding(
            page = state.page,
            hasDecks = hasDecks,
            enabled = controlsEnabled && canCelebrateStreak && !celebrating && !state.accountMenu.isOpen &&
                !finishingPasswordChange && !finishingLogout,
            onEvent = event
        )
        if (finishingPasswordChange) {
            Box(Modifier.matchParentSize().background(MaterialTheme.colorScheme.background))
        }
        if (streakMotion != null) {
            StreakCelebration(
                motion = streakMotion,
                indicatorLayer = streakLayer,
                days = streakDays,
                indicatorOrigin = streakOrigin - rootOrigin,
                labelCenter = streakLabelCenter - rootOrigin,
                animateFlame = state.animateFlameChanges,
                onFinished = { event(HomeViewEvent.StreakCelebrationFinished(state.streak.days)) },
                modifier = Modifier.matchParentSize()
            )
        }
    }
}

private fun Modifier.revealHomeContent(
    appearance: State<Float>,
    visible: Boolean,
    startOffset: Dp
): Modifier =
    this
        .then(if (visible) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() })
        .graphicsLayer {
            alpha = appearance.value
            translationY = startOffset.toPx() * (1f - alpha)
        }

@Composable
fun HomeScreenRoot(
    viewModel: HomeViewModel = hiltViewModel(),
    pendingPractice: Boolean = false,
    onPracticeOpened: () -> Unit = {},
    avatarModifier: Modifier = Modifier,
    showPageContent: Boolean = true,
    isInteractive: Boolean = true,
    finishingLogout: Boolean = false,
    finishingPasswordChange: Boolean = false,
    animateOnEnter: Boolean = false,
    keepAvatarInPlace: Boolean = false,
    arrivingDeckId: String? = null,
    onDeckArrivalPositioned: (Rect) -> Unit = {}
) {
    val context = LocalContext.current
    val tour = LocalOnboarding.current
    val homeState by viewModel.state.collectAsStateWithLifecycle()
    val split = currentAppWindowInfo().useDeckPanes
    val state = if (arrivingDeckId != null || split && homeState.page == HomePage.CARDS) {
        homeState.copy(page = HomePage.DECKS, cardsReturnDeckId = null)
    } else homeState
    val decksViewModel: DecksViewModel = hiltViewModel()
    val decksState by decksViewModel.state.collectAsStateWithLifecycle()
    val practiceViewModel: PracticeViewModel = hiltViewModel()
    val practiceState by practiceViewModel.state.collectAsStateWithLifecycle()
    var streakAnchor by remember { mutableStateOf<WordCardAnchor?>(null) }
    var activityCardAnchor by remember { mutableStateOf<WordCardAnchor?>(null) }
    var practiceAnchor by remember { mutableStateOf<WordCardAnchor?>(null) }
    var practicePickerOpen by rememberSaveable { mutableStateOf(false) }
    val deckCardsViewModel: DeckCardsViewModel = hiltViewModel()
    val deckCardsState by deckCardsViewModel.state.collectAsStateWithLifecycle()
    val cardEditorViewModel: WordCardEditorViewModel = hiltViewModel()
    val cardEditorState by cardEditorViewModel.state.collectAsStateWithLifecycle()
    var cardEditorAnchor by remember { mutableStateOf<WordCardAnchor?>(null) }
    val cardCreationMotion = rememberCreationMotion(
        active = cardEditorState?.let { it.source == WordCardEditorSource.CARD_LIST && !it.isEditing } == true,
        hasAnchor = cardEditorAnchor != null
    )
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var cardMenuAnchor by remember(deckCardsState.deckId) { mutableStateOf<WordCardAnchor?>(null) }
    val decksListState = rememberLazyListState()
    val deckCardsListState = key(deckCardsState.deckId) { rememberLazyListState() }
    val pagePlayback = remember(split) { SeekableTransitionState(state.page) }
    val pageTransition = rememberTransition(pagePlayback, label = "home_page")
    val deckLift = remember { Animatable(0f) }
    val deckLiftProgress = deckLift.asState()
    val pageReturnProgress = remember(split) { Animatable(1f) }
    var deckMenuAnchor by remember { mutableStateOf<DeckCardAnchor?>(null) }
    var deckOpening by remember(split) { mutableStateOf<DeckStackMotion?>(null) }
    var pageReturnTarget by remember(split) { mutableStateOf<HomePage?>(null) }
    var pageReturnCommitted by remember(split) { mutableStateOf(false) }
    var cardsSourceAnchor by remember(split) { mutableStateOf<DeckCardAnchor?>(null) }
    val returningTo = pageReturnTarget
    val returningDeck = deckOpening?.takeIf { !split && it.isReturning }
    val pageEnabled = showPageContent && isInteractive
    val decksEnabled = pageEnabled && state.page == HomePage.DECKS
    val cardsEnabled = (pageEnabled && state.page == HomePage.CARDS) || (split && decksEnabled)
    var paneSwitch by remember(split, decksEnabled, deckCardsState.deckId, returningTo) {
        mutableStateOf<DeckPaneSwitch?>(null)
    }
    val deckDeparture = rememberListItemDeparture(
        decksListState, decksState.departingDeckId, decksEnabled && returningTo == null
    ) { id ->
        decksViewModel.onEvent(DecksViewEvent.DeletionFinished(id))
    }
    val cardDeparture = rememberListItemDeparture(
        deckCardsListState, deckCardsState.departingCardId, cardsEnabled && returningTo == null
    ) { id ->
        deckCardsViewModel.onEvent(DeckCardsViewEvent.DeletionFinished(id))
    }
    val homeEnabled = pageEnabled && state.page == HomePage.HOME
    val shouldLoadDecks = homeEnabled || decksEnabled || (cardsEnabled && deckCardsState.deckId == null)
    val backDestination = when (state.page) {
        HomePage.HOME -> null
        HomePage.CARDS -> HomePage.DECKS
        else -> HomePage.HOME
    }
    val returnAnchor = cardsSourceAnchor?.takeIf { it.id == state.cardsReturnDeckId && it.id == deckCardsState.deckId }
    val returnDeck = returnAnchor?.let { anchor -> decksState.decks.firstOrNull { it.id == anchor.id } }
    val currentCardsDeck = deckCardsState.deckId?.let { WordCardDeck(it, deckCardsState.deckName) }
    val hasDeckModal = decksState.editor != null || decksState.menuDeckId != null || decksState.hasDeletion
    val hasCardModal = deckCardsState.openedCard != null || deckCardsState.menuCardId != null || deckCardsState.cardDeletion != null
    val hasPageModal = (decksEnabled && hasDeckModal) || (cardsEnabled && hasCardModal) ||
        (homeEnabled && (practicePickerOpen || practiceState.run != null))
    val listHintsEnabled = !hasPageModal && !state.accountMenu.isOpen && !searchVisible && cardEditorState == null &&
        paneSwitch == null && deckOpening == null && arrivingDeckId == null && !state.isActivityOpen
    // Remember which pane owns the dialog if the window becomes compact while it is open.
    fun focusPane(page: HomePage) {
        if (split && homeState.page != page) viewModel.onEvent(HomeViewEvent.PageSelected(page))
    }

    val editorFor: @Composable (WordCardEditorSource) -> Unit = { source ->
        val editor = cardEditorState
        if (pageEnabled && editor?.source == source) {
            WordCardEditorDialog(editor, cardEditorAnchor, cardCreationMotion) { event ->
                if (event == WordCardEditorViewEvent.Closed) cardEditorAnchor = null
                cardEditorViewModel.onEvent(event)
            }
        }
    }

    LaunchedEffect(practiceViewModel, decksState.decks, decksState.nextOffset) {
        practiceViewModel.onEvent(PracticeViewEvent.DecksChanged(decksState.decks, decksState.nextOffset != null))
    }
    val weekLocale = if (homeEnabled && practiceState.run == null) activityLocale() else null
    LifecycleResumeEffect(viewModel, weekLocale) {
        viewModel.loadStats(weekLocale)
        onPauseOrDispose { viewModel.hideActivityWeek() }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.onResume()
    }
    LaunchedEffect(pendingPractice, pageEnabled) {
        if (pendingPractice && pageEnabled) viewModel.returnToDashboard()
    }
    LaunchedEffect(pendingPractice, homeEnabled, practiceState.deck, decksState.failure, decksState.nextOffset) {
        if (pendingPractice && homeEnabled) {
            if (practiceState.deck != null) {
                practiceViewModel.onEvent(PracticeViewEvent.Start)
                onPracticeOpened()
            } else if (decksState.failure != null || decksState.nextOffset == null) {
                onPracticeOpened()
            }
        }
    }
    LaunchedEffect(practiceViewModel, decksViewModel, viewModel) {
        practiceViewModel.effects.collect { effect ->
            when (effect) {
                PracticeViewEffect.RefreshDeckCounts -> decksViewModel.onEvent(DecksViewEvent.RefreshCardCounts)
                PracticeViewEffect.Started -> viewModel.loadStreak()
                is PracticeViewEffect.ReviewConfirmed -> viewModel.onReviewConfirmed(effect.acceptedAt)
            }
        }
    }
    LaunchedEffect(cardEditorViewModel, deckCardsViewModel, decksViewModel) {
        cardEditorViewModel.effects.collect { saved ->
            deckCardsViewModel.onEvent(DeckCardsViewEvent.CardSaved(saved.deckId, saved.details, saved.isNewCard))
            if (saved.isNewCard) {
                tour?.dispatch(OnboardingViewEvent.CardSaved)
                decksViewModel.onEvent(DecksViewEvent.RefreshCardCounts)
            }
        }
    }
    LaunchedEffect(deckCardsViewModel, decksViewModel) {
        deckCardsViewModel.effects.collect { effect ->
            when (effect) {
                DeckCardsViewEffect.CARD_DELETED -> decksViewModel.onEvent(DecksViewEvent.RefreshCardCounts)
            }
        }
    }
    LaunchedEffect(decksViewModel, deckCardsViewModel, context) {
        decksViewModel.effects.collect { effect ->
            when (effect) {
                is DecksViewEffect.DeckDeleted -> deckCardsViewModel.onEvent(DeckCardsViewEvent.DeckDeleted(effect.id))
                is DecksViewEffect.ShareDeck -> context.startActivity(deckShareIntent(effect.id, effect.name))
            }
        }
    }

    fun openDeck(deck: Deck, anchor: DeckCardAnchor?) {
        cardsSourceAnchor = anchor.takeUnless { split }
        deckOpening = anchor?.let { DeckStackMotion(deck, it) }
        deckCardsViewModel.onEvent(DeckCardsViewEvent.DeckSelected(deck.id, deck.name))
        viewModel.onEvent(HomeViewEvent.DeckOpened(deck.id))
    }

    fun selectDeck(deck: Deck, anchor: DeckCardAnchor?, previous: DeckCardAnchor?) {
        if (!decksEnabled || pageReturnTarget != null) return
        if (!split) {
            if (deckOpening == null) openDeck(deck, anchor)
            return
        }

        val switching = paneSwitch
        if (switching != null) {
            if (anchor != null) switching.destination = anchor
            return
        }
        if (deck.id == deckCardsState.deckId) return
        val current = decksState.decks.firstOrNull { it.id == previous?.id }
        val rows = deckCardsListState.visibleCardRows(deckCardsState.cards.indices)
        if (anchor == null || previous == null || current == null || rows.isEmpty()) {
            openDeck(deck, anchor)
            return
        }

        val motion = deckOpening?.takeIf { it.deck.id == current.id }
            ?: DeckStackMotion(current, previous, returningRows = rows)
        motion.anchor = previous
        paneSwitch = DeckPaneSwitch(motion, anchor)
    }

    LaunchedEffect(paneSwitch) {
        val switching = paneSwitch ?: return@LaunchedEffect
        switching.gathering.gather()
        val target = switching.destination
        val deck = decksViewModel.state.value.decks.firstOrNull { it.id == target.id }
        if (deck != null) openDeck(deck, target)
        // Keep the old rows hidden until the selected deck reaches the UI.
        if (deck == null || deck.id == switching.gathering.deck.id) {
            paneSwitch = null
            if (deck == null) deckOpening = null
        }
    }

    fun startPageReturn(target: HomePage, fromGesture: Boolean = false) {
        if (pageReturnTarget != null) return
        pageReturnTarget = target
        if (returnAnchor == null || returnDeck == null) return
        val motion = deckOpening?.takeIf { it.deck.id == returnDeck.id } ?: run {
            val rows = deckCardsListState.visibleCardRows(deckCardsState.cards.indices)
            DeckStackMotion(returnDeck, returnAnchor, returningRows = rows)
        }
        motion.startReturn(pageReturnProgress.asState(), fromGesture)
        deckOpening = motion
    }

    fun goBackFromPage() {
        val target = backDestination ?: return
        if (!pageEnabled || pageReturnCommitted) return
        if (pageReturnTarget != null || returnDeck != null) {
            startPageReturn(target)
            pageReturnCommitted = true
        } else {
            deckOpening = null
            cardsSourceAnchor = null
            viewModel.onEvent(HomeViewEvent.PageSelected(target))
        }
    }

    LaunchedEffect(decksViewModel, shouldLoadDecks) {
        if (shouldLoadDecks) decksViewModel.onEvent(DecksViewEvent.Opened)
    }
    val decksComplete = decksState.nextOffset == null && decksState.failure == null
    LaunchedEffect(cardsEnabled, decksState.decks, decksComplete, decksState.departingDeckId, deckCardsState.deckId) {
        if (cardsEnabled && decksState.departingDeckId == null) {
            deckCardsViewModel.onEvent(DeckCardsViewEvent.Opened(decksState.decks, decksComplete))
            if (split && deckOpening?.deck?.id != deckCardsViewModel.state.value.deckId) deckOpening = null
        }
    }
    LaunchedEffect(pagePlayback, state.page, returningTo, arrivingDeckId) {
        when {
            arrivingDeckId != null && state.page == HomePage.DECKS -> pagePlayback.snapTo(state.page)
            returningTo != null && state.page != returningTo -> {
                snapshotFlow { 1f - pageReturnProgress.value }.collect { fraction ->
                    pagePlayback.seekTo(fraction, returningTo)
                }
            }
            returningTo != null -> {
                pagePlayback.snapTo(returningTo)
                deckOpening = null
                pageReturnProgress.snapTo(1f)
                pageReturnCommitted = false
                pageReturnTarget = null
            }
            pagePlayback.currentState == state.page -> pagePlayback.snapTo(state.page)
            else -> pagePlayback.animateTo(state.page)
        }
    }
    LaunchedEffect(pageReturnCommitted, returningTo) {
        if (pageReturnCommitted && returningTo != null) {
            val motionMillis = if (returningDeck == null) HomeTabMotionMillis else DeckReturnMotionMillis
            val easing = if (returningDeck == null) FastOutSlowInEasing else LinearEasing
            val duration = (pageReturnProgress.value * motionMillis).roundToInt()
            pageReturnProgress.animateTo(0f, tween(duration, easing = easing))
            cardsSourceAnchor = null
            viewModel.onEvent(HomeViewEvent.PageSelected(returningTo))
        }
    }

    LaunchedEffect(decksState.editor?.isSaved) {
        if (decksState.editor?.let { it.isSaved && !it.isEditing } == true) {
            tour?.dispatch(OnboardingViewEvent.DeckCreated)
        }
    }
    val createDeck = rememberCreateDeckAction(
        editor = decksState.editor.takeIf { decksEnabled },
        listState = decksListState,
        onEvent = { event ->
            if (event == DecksViewEvent.OpenCreation) focusPane(HomePage.DECKS)
            decksViewModel.onEvent(event)
        }
    )
    HomeScreen(
        state = state,
        event = { event ->
            val finishesLogout = event == HomeViewEvent.LogoutArrowFinished || event == HomeViewEvent.LogoutMenuClosed
            if (isInteractive || (finishingLogout && finishesLogout)) {
                if (event is HomeViewEvent.PageSelected && event.page != state.page) {
                    deckOpening = null
                    cardsSourceAnchor = null
                }
                viewModel.onEvent(event)
            }
        },
        avatarModifier = avatarModifier,
        showPageContent = showPageContent,
        isInteractive = isInteractive && arrivingDeckId == null,
        finishingLogout = finishingLogout,
        finishingPasswordChange = finishingPasswordChange,
        animateOnEnter = animateOnEnter,
        keepAvatarInPlace = keepAvatarInPlace,
        cardsDeckTitle = deckCardsState.deckName.takeIf { it.isNotEmpty() },
        hasDecks = decksState.decks.isNotEmpty(),
        isOpeningDeck = deckOpening != null && returningDeck == null,
        isReturningDeck = returningDeck != null,
        isReturningPage = returningTo != null,
        canCelebrateStreak = !pendingPractice && listHintsEnabled,
        onStreakAnchorChanged = { streakAnchor = it },
        pageTransition = pageTransition,
        onPageBack = { goBackFromPage() },
        searchEditorOpen = pageEnabled && cardEditorState?.source == WordCardEditorSource.SEARCH,
        searchEditor = { editorFor(WordCardEditorSource.SEARCH) },
        onSearchVisibilityChanged = { searchVisible = it },
        onAddWord = { result, anchor ->
            if (cardEditorState == null) {
                cardEditorAnchor = anchor
                val deck = currentCardsDeck.takeIf { cardsEnabled }
                cardEditorViewModel.onEvent(WordCardEditorViewEvent.AddFromSearch(result, deck))
            }
        },
        predictivePageBack = { enabled ->
            PredictiveBackAnimation(
                enabled = enabled && pageEnabled && !pageReturnCommitted,
                progress = pageReturnProgress,
                onStarted = { backDestination?.let { startPageReturn(it, fromGesture = true) } },
                onDismiss = { goBackFromPage() },
                onRestored = {
                    if (!pageReturnCommitted) {
                        deckOpening?.takeIf { it.isReturning }?.let { motion ->
                            if (motion.canResumeOpening) motion.resumeOpening() else deckOpening = null
                        }
                        pageReturnTarget = null
                    }
                }
            )
        },
        activityContent = { enabled ->
            val activity by viewModel.activity.collectAsStateWithLifecycle()
            HomeActivityCard(
                state = activity,
                enabled = enabled && homeEnabled && !hasPageModal && !searchVisible && !state.isActivityOpen &&
                    state.streak.previousDays == null && !state.accountMenu.isOpen,
                onClick = { viewModel.onEvent(HomeViewEvent.OpenActivity(ActivitySource.CARD)) },
                onRetry = viewModel::loadStreak,
                onAnchorChanged = { activityCardAnchor = it }
            )
        },
        practiceContent = { enabled ->
            PracticeHomeCard(
                state = practiceState,
                isLoadingDecks = decksState.isLoading,
                deckLoadError = decksState.failure,
                onEvent = practiceViewModel::onEvent,
                deckPickerOpen = practicePickerOpen,
                onChooseDeck = { practicePickerOpen = true },
                onRetryDecks = { decksViewModel.onEvent(DecksViewEvent.RetryLoading) },
                onAnchorChanged = { practiceAnchor = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = enabled && homeEnabled && !searchVisible
            )
        },
        decksAction = { enabled -> createDeck(enabled && !decksState.isRefreshing && !decksState.hasDeletion) },
        cardsAction = { enabled ->
            if (currentCardsDeck != null) {
                val canCreate = enabled && paneSwitch == null && deckOpening == null && cardEditorState == null &&
                    deckCardsState.openedCard == null && deckCardsState.menuCardId == null && deckCardsState.cardDeletion == null &&
                    deckCardsState.insertedCardId == null && deckCardsState.departingCardId == null
                CreateCardAction(deckCardsListState, enabled = canCreate, reveal = cardCreationMotion?.asState()) { anchor ->
                    focusPane(HomePage.CARDS)
                    cardEditorAnchor = anchor
                    cardEditorViewModel.onEvent(WordCardEditorViewEvent.AddCard(currentCardsDeck))
                }
            }
        },
        decksOverlay = { DeckManagementOverlay(decksState, deckMenuAnchor, deckLift, decksViewModel::onEvent) },
        cardsOverlay = {
            val editingFromMenu = cardEditorState != null && cardEditorAnchor != null && cardEditorAnchor === cardMenuAnchor
            DeckWordMenuOverlay(
                visible = deckCardsState.menuCardId != null ||
                    deckCardsState.openedCard?.opensEditor == true || editingFromMenu,
                anchor = cardMenuAnchor,
                onDismiss = { deckCardsViewModel.onEvent(DeckCardsViewEvent.DismissCardMenu) }
            )
        },
        deckOpeningOverlay = { if (!split) DeckMotionCover(deckOpening, Modifier.matchParentSize()) },
        cardsContent = { modifier, paneTransition ->
            if (deckCardsState.deckId == null) {
                DeckCardsPlaceholder(
                    isLoading = decksState.failure == null && (decksState.isLoading || decksState.nextOffset != null ||
                        decksState.decks.isNotEmpty()),
                    loadError = decksState.failure,
                    emptyMessage = R.string.home_page_no_decks,
                    onRetry = { if (cardsEnabled && returningTo == null) decksViewModel.onEvent(DecksViewEvent.RetryLoading) },
                    modifier = modifier
                )
            } else {
                DeckCardsScreen(
                    state = deckCardsState,
                    event = { event ->
                        if (event is DeckCardsViewEvent.CardOpened || event is DeckCardsViewEvent.OpenCardMenu) {
                            focusPane(HomePage.CARDS)
                        }
                        deckCardsViewModel.onEvent(event)
                    },
                    timezone = state.streak.timezone,
                    modifier = modifier,
                    enabled = cardsEnabled && returningTo == null,
                    hintsEnabled = listHintsEnabled,
                    paneTransition = paneTransition,
                    insertionReady = cardEditorState == null && !searchVisible && !state.accountMenu.isOpen &&
                        pageTransition.currentState == (if (split) HomePage.DECKS else HomePage.CARDS),
                    listState = deckCardsListState,
                    departure = cardDeparture,
                    opening = paneSwitch?.gathering?.takeIf { it.isReturning }
                        ?: deckOpening?.takeIf { it.deck.id == deckCardsState.deckId && (cardsEnabled || it.isReturning) },
                    onOpeningFinished = { opening -> if (deckOpening === opening && !opening.isReturning) deckOpening = null },
                    onMenuAnchorChanged = { anchor -> cardMenuAnchor = anchor },
                    onEditCard = { details, anchor, source ->
                        if (cardEditorState == null) {
                            currentCardsDeck?.let {
                                cardEditorAnchor = anchor
                                cardEditorViewModel.onEvent(WordCardEditorViewEvent.EditCard(it, details, source))
                            }
                        }
                    },
                    cardDetailsEditor = { editorFor(WordCardEditorSource.CARD_DETAILS) }
                )
            }
        }
    ) { modifier, origin ->
        DecksPageView(
            state = decksState,
            onEvent = decksViewModel::onEvent,
            modifier = modifier,
            enabled = decksEnabled && returningTo == null && arrivingDeckId == null &&
                (!split || deckCardsState.departingCardId == null),
            listState = decksListState,
            createDeck = createDeck,
            departure = deckDeparture,
            lift = deckLiftProgress,
            selectedDeckId = deckCardsState.deckId.takeIf { split },
            openingDeckId = deckOpening?.deck?.id.takeUnless { split },
            returningDeckId = returningDeck?.deck?.id,
            gathering = paneSwitch != null,
            hintsEnabled = listHintsEnabled,
            onDeckClick = ::selectDeck,
            onMenuOpen = { anchor ->
                focusPane(HomePage.DECKS)
                deckMenuAnchor = anchor
                decksViewModel.onEvent(DecksViewEvent.OpenMenu(anchor.id))
            },
            onAnchorChanged = { deckMenuAnchor = it },
            onReturnAnchorChanged = { anchor ->
                if (origin.isSpecified) returningDeck?.anchor = anchor.copy(
                    front = anchor.front.translate(origin),
                    stack = anchor.stack.translate(origin)
                )
            },
            arrivingDeckId = arrivingDeckId,
            onArrivalPositioned = onDeckArrivalPositioned
        )
    }
    editorFor(WordCardEditorSource.CARD_LIST)
    if (homeEnabled && practicePickerOpen) {
        DeckPickerSheet(
            decks = decksState.decks,
            deckId = Deck::id,
            deckName = Deck::name,
            selectedId = practiceState.deck?.id,
            nextOffset = decksState.nextOffset,
            isLoading = decksState.isLoading || decksState.isRefreshing,
            loadError = decksState.failure,
            emptyMessage = stringResource(R.string.practice_no_decks),
            onSelect = {
                practiceViewModel.onEvent(PracticeViewEvent.DeckSelected(it))
                practicePickerOpen = false
            },
            onDismiss = { practicePickerOpen = false },
            onLoadMore = { decksViewModel.onEvent(DecksViewEvent.LoadMore) },
            onRetry = { decksViewModel.onEvent(DecksViewEvent.RetryLoading) }
        )
    }
    practiceState.run?.takeIf { homeEnabled }?.let { run ->
        PracticeDialog(run, practiceAnchor) { event ->
            if (event == PracticeViewEvent.Closed) tour?.dispatch(OnboardingViewEvent.PracticeClosed)
            practiceViewModel.onEvent(event)
        }
    }
    if (pageEnabled) state.activitySource?.let { source ->
        val anchor = when (source) {
            ActivitySource.STREAK -> streakAnchor
            ActivitySource.CARD -> activityCardAnchor
        }
        ActivityDialog(anchor, onClosed = {
            viewModel.onEvent(HomeViewEvent.DismissActivity)
            if (tour?.step == OnboardingStep.STREAK) tour.dispatch(OnboardingViewEvent.Next)
        })
    }
}

@Preview(name = "Home tab", showBackground = true)
@Preview(name = "Home landscape", widthDp = 880, heightDp = 380)
@Preview(name = "Home tablet", widthDp = 1280, heightDp = 800)
@Composable
private fun HomeScreenPreview() {
    SloukaTheme {
        HomeScreen(state = HomeViewState(streak = StreakViewState(days = 7, activeToday = true)), event = {})
    }
}

@Preview(name = "Streak celebration", showBackground = true)
@Composable
private fun HomeStreakPreview() {
    SloukaTheme {
        var streak by remember { mutableStateOf(StreakViewState(days = 7, activeToday = true, previousDays = 6)) }
        HomeScreen(
            state = HomeViewState(streak = streak),
            event = { if (it is HomeViewEvent.StreakCelebrationFinished) streak = streak.copy(previousDays = null) }
        )
    }
}
