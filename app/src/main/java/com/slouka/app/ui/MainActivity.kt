package com.slouka.app.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.slouka.app.notifications.ReminderNotifications
import com.slouka.app.settings.AppLanguage
import com.slouka.app.settings.AppLanguagePreferences
import com.slouka.app.settings.AppSettingsRepository
import com.slouka.app.ui.animations.AppMotionScale
import com.slouka.app.ui.navigation.HomeRoute
import com.slouka.app.ui.navigation.LoginRoute
import com.slouka.app.ui.navigation.SharedDeckLink
import com.slouka.app.ui.navigation.SloukaNavigation
import com.slouka.app.ui.startup.StartupState
import com.slouka.app.ui.startup.StartupViewModel
import com.slouka.app.ui.theme.SloukaTheme
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@AndroidEntryPoint
class LoginActivity : ComponentActivity() {
    @Inject lateinit var settingsRepository: AppSettingsRepository
    @Inject internal lateinit var reminders: ReminderNotifications

    private val startupViewModel: StartupViewModel by viewModels()
    private var appliedLegacyLanguage: AppLanguage? = null

    override fun attachBaseContext(newBase: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            super.attachBaseContext(newBase)
        } else {
            val language = AppLanguagePreferences.get(newBase)
            this.appliedLegacyLanguage = language
            super.attachBaseContext(AppLanguagePreferences.localize(newBase, language))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) this.handleIntent(this.intent)
        this.appliedLegacyLanguage?.let { language ->
            lifecycleScope.launch {
                settingsRepository.settings.first { it.language != language }
                recreate()
            }
        }
        enableEdgeToEdge()
        val viewModel = this.startupViewModel
        val motion = AppMotionScale(contentResolver, viewModel.settings.value.animationsEnabled)
        lifecycle.addObserver(motion)
        lifecycleScope.launch {
            viewModel.settings.collect { motion.enabled = it.animationsEnabled }
        }
        val parent = window.decorView.createLifecycleAwareWindowRecomposer(motion, lifecycle)
        setContent(parent = parent) {
            SloukaTheme(dynamicAnimations = motion.scaleFactor > 0f) {
                val state by viewModel.state.collectAsStateWithLifecycle()
                val pendingSharedDeck by viewModel.pendingSharedDeck.collectAsStateWithLifecycle()
                val pendingPractice by viewModel.pendingPractice.collectAsStateWithLifecycle()

                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    when (state) {
                        StartupState.CHECKING -> Box(contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                        StartupState.SIGNED_IN, StartupState.SIGNED_OUT -> {
                            val route = if (state == StartupState.SIGNED_IN) HomeRoute else LoginRoute
                            key(route) {
                                SloukaNavigation(
                                    startDestination = route,
                                    allowHome = viewModel.allowHome,
                                    animateLogout = viewModel.animateLogout,
                                    passwordChangePending = viewModel.passwordChangePending,
                                    passwordChanged = viewModel.passwordChanged,
                                    onHomeOpened = viewModel::onHomeOpened,
                                    pendingPractice = pendingPractice,
                                    onPracticeOpened = viewModel::onPracticeOpened,
                                    pendingSharedDeck = pendingSharedDeck,
                                    onSharedDeckOpened = viewModel::onSharedDeckOpened,
                                    onSharedDeckSignInRequired = viewModel::onSharedDeckSignInRequired
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        this.settingsRepository.refreshLanguage()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        this.setIntent(intent)
        this.handleIntent(intent)
    }

    private fun handleIntent(intent: Intent) {
        if (this.reminders.consume(intent)) this.startupViewModel.onPracticeReminder()
        if (intent.action != Intent.ACTION_VIEW) return
        intent.dataString?.let(SharedDeckLink::deckId)?.let(this.startupViewModel::onSharedDeckLink)
    }
}
