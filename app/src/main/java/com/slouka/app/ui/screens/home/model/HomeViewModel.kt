package com.slouka.app.ui.screens.home.model

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.slouka.app.R
import com.slouka.app.account.AccountRepository
import com.slouka.app.notifications.ReminderRepository
import com.slouka.app.settings.AppSettingsRepository
import com.slouka.app.stats.ActivityMonth
import com.slouka.app.stats.StatsRepository
import com.slouka.app.stats.StatsSummary
import com.slouka.app.stats.StreakSnapshot
import com.slouka.app.ui.UiText
import com.slouka.app.ui.accountErrorState
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.errors.errorState
import com.slouka.app.ui.screens.activity.model.ActivityDayState
import com.slouka.app.words.WordSearchMode
import com.slouka.app.words.WordSearchRepository
import com.slouka.app.words.WordSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import kotlin.time.Clock
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Instant
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@HiltViewModel
class HomeViewModel @Inject internal constructor(
    savedStateHandle: SavedStateHandle,
    private val accountRepository: AccountRepository,
    private val appSettingsRepository: AppSettingsRepository,
    private val wordSearchRepository: WordSearchRepository,
    private val statsRepository: StatsRepository,
    private val reminders: ReminderRepository
) : ViewModel() {
    private val page = savedStateHandle.getMutableStateFlow("home_page", HomePage.HOME).apply {
        if (value == HomePage.ACCOUNT || value == HomePage.DICTIONARY) value = HomePage.HOME
    }
    private val cardsReturnDeckId = savedStateHandle.getMutableStateFlow<String?>("home_cards_return_deck_id", null)
    private val query = savedStateHandle.getMutableStateFlow("home_query", "")
    private val searchMode = savedStateHandle.getMutableStateFlow("home_search_mode", WordSearchMode.DICTIONARY)
    private val activityOpen = savedStateHandle.getMutableStateFlow("home_activity_open", false)
    private val mSearch = MutableStateFlow(WordSearchViewState(query = query.value, mode = searchMode.value))
    private val searchTabs = mutableMapOf<WordSearchMode, WordSearchViewState>()
    private val searchCooldowns = mutableMapOf<WordSearchMode, ErrorViewState>()
    private var searchTerm: String? = null
    private var searchJob: Job? = null
    private var detailJob: Job? = null
    private var reminderSync: Job? = null
    private var isSearchDebounced = false
    private val mAccountMenu = MutableStateFlow(HomeAccountMenuState())
    private val mStreak = MutableStateFlow(StreakViewState())
    private val mActivity = MutableStateFlow(HomeActivityViewState())
    private var weekLocale: Locale? = null
    private var weekJob: Job? = null
    internal val activity = this.mActivity.asStateFlow()
    private val streakMutex = Mutex()
    private var streakSnapshot: StreakSnapshot? = null
    val accountMenu = this.mAccountMenu.asStateFlow()

    private val pageState = combine(page, cardsReturnDeckId, mSearch, appSettingsRepository.settings) { page, deckId, search, settings ->
        HomeViewState(
            page = page,
            cardsReturnDeckId = deckId.takeIf { page == HomePage.CARDS },
            search = search,
            dynamicFlameEnabled = settings.dynamicFlameEnabled,
            animateFlameChanges = settings.animateFlameChanges
        )
    }

    val state = combine(pageState, mAccountMenu, accountRepository.accountEmail, mStreak, activityOpen) { pageState, menu, email, streak, activityOpen ->
        pageState.copy(accountMenu = menu, accountEmail = email, streak = streak, isActivityOpen = activityOpen)
    }.stateIn(
        viewModelScope,
        SharingStarted.Eagerly,
        HomeViewState(
            page = page.value,
            cardsReturnDeckId = cardsReturnDeckId.value.takeIf { page.value == HomePage.CARDS },
            search = mSearch.value,
            dynamicFlameEnabled = appSettingsRepository.settings.value.dynamicFlameEnabled,
            animateFlameChanges = appSettingsRepository.settings.value.animateFlameChanges,
            isActivityOpen = activityOpen.value,
            accountEmail = accountRepository.accountEmail.value
        )
    )

    init {
        this.startSearch(query.value)
        this.viewModelScope.launch {
            accountRepository.timezoneRevision.drop(1).collect { loadStreak() }
        }
    }

    internal fun loadStreak() {
        this.syncStreak(afterReview = false)
    }

    internal fun loadStats(locale: Locale?) {
        this.weekLocale = locale
        this.loadStreak()
    }

    internal fun hideActivityWeek() {
        this.weekLocale = null
        this.weekJob?.cancel()
    }

    internal fun onResume() {
        if (this.reminderSync?.isActive != true) {
            this.reminderSync = this.viewModelScope.launch { reminders.resume() }
        }
    }

    internal fun openPractice() {
        if (!this.mAccountMenu.value.isLoggingOut) this.mAccountMenu.value = HomeAccountMenuState()
        this.activityOpen.value = false
        this.onEvent(HomeViewEvent.PageSelected(HomePage.HOME))
    }

    internal fun onReviewConfirmed(acceptedAt: Instant?) {
        this.reminders.reviewed()
        this.syncStreak(afterReview = true, acceptedAt = acceptedAt)
    }

    private fun syncStreak(afterReview: Boolean, acceptedAt: Instant? = null) {
        this.viewModelScope.launch {
            streakMutex.withLock {
                val previous = streakSnapshot
                val locale = weekLocale
                if (afterReview && locale == null && previous?.activeToday == true &&
                    previous.isCurrentDay(acceptedAt ?: Clock.System.now())
                ) {
                    return@withLock
                }
                val summary = locale?.let { loadSummary(it) }
                val updated = summary?.streak ?: statsRepository.getStreak().getOrNull() ?: return@withLock
                if (updated == previous) return@withLock
                if (!afterReview && updated.activeToday) reminders.reviewed()
                val extended = previous != null && acceptedAt != null && updated.isExtensionOf(previous, acceptedAt)
                streakSnapshot = updated
                mStreak.update { current ->
                    StreakViewState(
                        days = updated.days,
                        activeToday = updated.activeToday,
                        timezone = updated.timezone,
                        previousDays = if (extended) current.previousDays ?: current.days else null
                    )
                }
            }
        }
    }

    private suspend fun loadSummary(locale: Locale): StatsSummary? {
        val result = this.statsRepository.getSummary()
        if (this.weekLocale == locale) {
            result.onSuccess { loadWeek(it, locale) }.onFailure { failure ->
                mActivity.value = HomeActivityViewState(error = failure.errorState(R.string.activity_summary_error))
            }
        }
        return result.getOrNull()
    }

    private fun loadWeek(summary: StatsSummary, locale: Locale) {
        this.weekJob?.cancel()
        this.mActivity.update {
            if (it.summary == summary && it.error == null) it else HomeActivityViewState(summary)
        }
        this.weekJob = this.viewModelScope.launch {
            val today = summary.streak.today
            val month = ActivityMonth.fromDate(today)
            val start = ActivityDayState.weekStart(today, locale)
            val first = ActivityMonth(start.get(Calendar.YEAR), start.get(Calendar.MONTH) + 1)
            val result = statsRepository.getCalendar(month).mapCatching { current ->
                val calendar = if (first == month) current else {
                    val previous = statsRepository.getCalendar(first).getOrThrow()
                    check(current.timezone == previous.timezone)
                    current.copy(activeDates = current.activeDates + previous.activeDates)
                }
                ActivityDayState.week(start, calendar, locale)
            }
            ensureActive()
            mActivity.value = HomeActivityViewState(
                summary = summary,
                week = result.getOrNull().orEmpty(),
                error = result.exceptionOrNull()?.errorState(R.string.activity_calendar_error)
            )
        }
    }

    fun onEvent(event: HomeViewEvent) {
        when (event) {
            is HomeViewEvent.PageSelected -> if (this.page.value != event.page) {
                this.cardsReturnDeckId.value = null
                this.page.value = event.page
            }
            is HomeViewEvent.DeckOpened -> {
                this.cardsReturnDeckId.value = event.id
                this.page.value = HomePage.CARDS
            }
            is HomeViewEvent.QueryChanged -> if (this.query.value != event.query) this.startSearch(event.query)
            is HomeViewEvent.SearchSubmitted -> this.startSearch(event.query, submitted = true)
            is HomeViewEvent.SearchModeSelected -> this.selectSearchMode(event.mode)
            is HomeViewEvent.SearchResultSelected -> this.selectResult(event.index)
            is HomeViewEvent.OpenWord -> this.loadDetail(event.id, event.title)
            HomeViewEvent.LoadMoreSearchResults -> if (!this.mSearch.value.isLoading) this.loadSearchPage()
            HomeViewEvent.OpenActivity -> this.activityOpen.value = true
            HomeViewEvent.DismissActivity -> {
                this.activityOpen.value = false
                this.loadStreak()
            }
            is HomeViewEvent.StreakCelebrationFinished -> this.mStreak.update { streak ->
                if (streak.days == event.days) streak.copy(previousDays = null) else streak
            }
            HomeViewEvent.OpenAccountMenu -> if (!this.mAccountMenu.value.isOpen) {
                this.mAccountMenu.value = HomeAccountMenuState(isOpen = true)
            }
            HomeViewEvent.DismissAccountMenu -> this.mAccountMenu.update { menu ->
                if (!menu.isLoggingOut && !menu.isLogoutConfirmationOpen && menu.destination == null) {
                    HomeAccountMenuState()
                } else menu
            }
            is HomeViewEvent.AccountDestinationSelected -> this.mAccountMenu.update { menu ->
                if (menu.isOpen && !menu.isLoggingOut && !menu.isLogoutConfirmationOpen && menu.destination == null) {
                    menu.copy(destination = event.destination)
                } else menu
            }
            HomeViewEvent.AccountDestinationDismissed -> this.mAccountMenu.update { it.copy(destination = null) }
            HomeViewEvent.LogoutClicked -> this.mAccountMenu.update { menu ->
                if (menu.isOpen && !menu.isLoggingOut && menu.destination == null && menu.logoutError?.isWaiting != true) {
                    menu.copy(isLogoutConfirmationOpen = true)
                } else menu
            }
            HomeViewEvent.LogoutConfirmationDismissed -> this.mAccountMenu.update {
                it.copy(isLogoutConfirmationOpen = false)
            }
            HomeViewEvent.LogoutConfirmed -> this.logout()
            HomeViewEvent.LogoutArrowFinished -> {
                val menu = this.mAccountMenu.value
                if (menu.logoutPhase == LogoutPhase.CONFIRMED) {
                    this.mAccountMenu.value = menu.copy(isOpen = false, logoutPhase = LogoutPhase.CLOSING)
                }
            }
            HomeViewEvent.LogoutMenuClosed -> if (this.mAccountMenu.value.logoutPhase == LogoutPhase.CLOSING) {
                this.mAccountMenu.value = HomeAccountMenuState()
            }
        }
    }

    private fun selectSearchMode(mode: WordSearchMode) {
        val current = this.mSearch.value
        if (mode == current.mode) return

        this.searchJob?.cancel()
        this.detailJob?.cancel()
        this.isSearchDebounced = false
        if (current.results.isNotEmpty() || (!current.isLoading && current.error == null && current.hint == null)) {
            this.searchTabs[current.mode] = current.copy(isLoading = false, error = current.error?.takeIf { it.isWaiting })
        }
        this.searchMode.value = mode
        val cached = this.searchTabs.remove(mode)
        if (cached != null) {
            this.mSearch.value = cached.copy(query = this.query.value)
            cached.detail?.takeIf { it.isLoading }?.let { this.loadDetail(it.id, it.title) }
        } else {
            this.startSearch(this.query.value, submitted = true)
        }
    }

    private fun startSearch(value: String, submitted: Boolean = false) {
        this.query.value = value
        val term = value.trim().lowercase()
        val length = Character.codePointCount(term, 0, term.length)
        val valid = isValidSearchQuery(value, length)
        val current = this.mSearch.value
        val needsSubmit = this.isSearchDebounced || current.hint != null || current.error != null
        if (current.mode == this.searchMode.value && valid && term == this.searchTerm && (!submitted || !needsSubmit)) {
            this.mSearch.value = current.copy(query = value)
            return
        }

        this.searchJob?.cancel()
        this.detailJob?.cancel()
        this.isSearchDebounced = false
        if (!valid || term != this.searchTerm) this.searchTabs.clear()
        this.searchTerm = term.takeIf { valid && term.isNotEmpty() }
        val needsMoreInput = valid && !submitted && length in 1 until MinSearchLength
        val search = WordSearchViewState(
            query = value,
            mode = this.searchMode.value,
            nextRequest = this.searchMode.value.firstRequest.takeIf { this.searchTerm != null && !needsMoreInput },
            hint = UiText.Resource(R.string.home_search_more_characters).takeIf { needsMoreInput },
            error = ErrorViewState(UiText.Resource(R.string.home_search_invalid_query)).takeUnless { valid }
        )
        if (search.nextRequest == null) {
            this.mSearch.value = search
        } else {
            this.loadSearchPage(search, debounce = !submitted)
        }
    }

    private fun loadSearchPage(search: WordSearchViewState = this.mSearch.value, debounce: Boolean = false) {
        val request = search.nextRequest ?: return
        val term = this.searchTerm ?: return
        val cooldown = this.searchCooldowns[search.mode]
        if (cooldown?.isWaiting == true) {
            this.mSearch.value = search.copy(isLoading = false, error = cooldown)
            return
        }
        this.searchCooldowns.remove(search.mode)
        this.isSearchDebounced = debounce
        this.mSearch.value = search.copy(isLoading = true, hint = null, error = null)
        this.searchJob = this.viewModelScope.launch {
            if (debounce) delay(SearchDebounceMillis.milliseconds)
            isSearchDebounced = false
            val responsePage = wordSearchRepository.search(term, request)
            ensureActive()
            responsePage.fold(
                onSuccess = { response ->
                    mSearch.update { it.append(response, term, request) }
                    if (search.results.isEmpty()) selectResult(mSearch.value.selectedIndex)
                },
                onFailure = { failure ->
                    val error = failure.wordSearchError(search.mode)
                    if (error.isWaiting) searchCooldowns[search.mode] = error
                    mSearch.update { it.copy(isLoading = false, error = error) }
                }
            )
        }
    }

    private fun selectResult(index: Int) {
        val current = this.mSearch.value
        val result = current.results.getOrNull(index) ?: return
        if (index == current.selectedIndex && result is WordSummary && result.id == current.detail?.id) return
        this.mSearch.value = current.copy(selectedIndex = index, detail = null)
        if (result is WordSummary) this.loadDetail(result.id, result.title)
    }

    private fun loadDetail(id: UUID, title: String) {
        val search = this.mSearch.value
        if (search.mode != WordSearchMode.DICTIONARY || search.results.isEmpty()) return
        this.detailJob?.cancel()
        val cooldown = this.searchCooldowns[WordSearchMode.DICTIONARY]?.takeIf { it.isWaiting }
        val request = WordDetailViewState(id, title, error = cooldown)
        this.mSearch.value = search.copy(detail = request)
        if (cooldown != null) return

        this.detailJob = this.viewModelScope.launch {
            val response = wordSearchRepository.detail(request.id)
            ensureActive()
            if (mSearch.value.detail != request) return@launch
            val error = response.exceptionOrNull()?.wordSearchError(WordSearchMode.DICTIONARY, detail = true)
            if (error?.isWaiting == true) searchCooldowns[WordSearchMode.DICTIONARY] = error
            mSearch.update { it.finishDetail(request, response.getOrNull(), error) }
        }
    }

    private fun logout() {
        val menu = this.mAccountMenu.value
        if (!menu.isLogoutConfirmationOpen || menu.isLoggingOut || menu.logoutError?.isWaiting == true) return

        this.mAccountMenu.value = menu.copy(
            logoutPhase = LogoutPhase.REQUESTING,
            logoutError = null,
            isLogoutConfirmationOpen = false
        )

        this.viewModelScope.launch {
            this@HomeViewModel.mAccountMenu.value = this@HomeViewModel.accountRepository.logout().fold(
                onSuccess = { HomeAccountMenuState(isOpen = true, logoutPhase = LogoutPhase.CONFIRMED) },
                onFailure = { failure ->
                    val message = failure.accountErrorState(R.string.account_menu_error_logout)
                    HomeAccountMenuState(isOpen = true, logoutError = message)
                }
            )
        }
    }

    private companion object {
        const val MinSearchLength = 2
        const val SearchDebounceMillis = 500L
    }
}
