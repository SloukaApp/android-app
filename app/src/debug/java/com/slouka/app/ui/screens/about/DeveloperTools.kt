package com.slouka.app.ui.screens.about

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.ui.animations.UnrollCardAnimation
import com.slouka.app.ui.hints.LocalHints
import com.slouka.app.ui.onboarding.LocalOnboarding
import com.slouka.app.ui.screens.about.model.DeveloperToolsViewModel
import com.slouka.app.ui.screens.home.parts.StreakCelebration
import com.slouka.app.ui.screens.home.parts.StreakCelebrationMotion
import com.slouka.app.ui.screens.home.parts.StreakIndicator
import com.slouka.app.ui.views.decos.AnimatedFlame
import com.slouka.app.ui.views.decos.FlameMode
import com.slouka.app.ui.views.errors.ErrorNotice
import com.slouka.app.ui.views.settings.GroupedList

@Composable
internal fun DeveloperTools() {
    val viewModel: DeveloperToolsViewModel = hiltViewModel()
    val error by viewModel.error.collectAsStateWithLifecycle()
    val message by viewModel.message.collectAsStateWithLifecycle()
    val tour = LocalOnboarding.current
    val hints = LocalHints.current
    var flame by remember { mutableStateOf(FlameMode.REST) }
    var streak by remember { mutableStateOf(false) }
    val unroll = remember { MutableTransitionState(false) }

    GroupedList(1, title = stringResource(R.string.debug_tools)) {
        Column(Modifier.fillMaxWidth().padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            TextButton(onClick = { streak = true }) { Text(stringResource(R.string.debug_streak)) }
            TextButton(onClick = { flame = FlameMode.entries[(flame.ordinal + 1) % FlameMode.entries.size] }) {
                AnimatedFlame(flame, Modifier.size(32.dp))
                Text(stringResource(R.string.debug_flame))
            }
            TextButton(onClick = { unroll.targetState = !unroll.targetState }) {
                Text(stringResource(R.string.debug_unroll))
            }
            UnrollCardAnimation(unroll, Modifier.fillMaxWidth()) {
                Card(Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.app_name), Modifier.padding(36.dp), style = MaterialTheme.typography.headlineMedium)
                }
            }
            TextButton(onClick = viewModel::simulateFailure) { Text(stringResource(R.string.debug_error)) }
            error?.let { ErrorNotice(it) }
            TextButton(onClick = viewModel::sendTestNotification) { Text(stringResource(R.string.debug_reminder)) }
            message?.let { Text(stringResource(it), Modifier.padding(horizontal = 12.dp)) }
            if (tour != null && hints != null) {
                TextButton(onClick = {
                    hints.reset()
                    tour.replay()
                }) { Text(stringResource(R.string.debug_reset)) }
            }
        }
    }

    if (streak) Dialog(onDismissRequest = { streak = false }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val motion = remember { StreakCelebrationMotion() }
        val layer = rememberGraphicsLayer()
        var origin by remember { mutableStateOf(Offset.Zero) }
        var center by remember { mutableStateOf(Offset.Zero) }
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            StreakIndicator(
                days = if (motion.ignited) 7 else 6,
                mode = if (motion.ignited) FlameMode.BURNING else FlameMode.REST,
                animateStateChanges = true,
                ignite = motion.ignited,
                modifier = Modifier.onGloballyPositioned {
                    origin = it.positionInRoot()
                    center = origin + Offset(it.size.width / 2f, it.size.height / 2f)
                }.drawWithContent { layer.record { this@drawWithContent.drawContent() } }
            )
            StreakCelebration(motion, layer, 7, origin, center, true, { streak = false }, Modifier.fillMaxSize())
        }
    }
}
