package com.slouka.app.ui.views.dialogs

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.slouka.app.R
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.errors.ErrorViewState
import com.slouka.app.ui.views.decos.AnimatedDialogIcon
import com.slouka.app.ui.views.decos.DialogHero
import com.slouka.app.ui.views.errors.ErrorNotice
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import com.slouka.app.ui.views.errors.retryLabel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SloukaAlertDialog(
    hero: DialogHero,
    @StringRes title: Int,
    onDismiss: () -> Unit,
    @StringRes confirmLabel: Int = R.string.common_cancel,
    onConfirm: (() -> Unit)? = null,
    busy: Boolean = false,
    error: ErrorViewState? = null,
    content: @Composable (submit: () -> Unit) -> Unit = {}
) {
    val seconds = rememberRetrySeconds(error)
    val enabled = !busy && seconds == 0
    val action = if (error == null) confirmLabel else R.string.network_retry
    var submittedLabel by remember { mutableIntStateOf(action) }
    val submit = {
        if (enabled && onConfirm != null) {
            submittedLabel = action
            onConfirm()
        }
    }
    val properties = DialogProperties(dismissOnBackPress = !busy, dismissOnClickOutside = !busy)
    val icon: @Composable () -> Unit = { AnimatedDialogIcon(hero) }
    val heading: @Composable () -> Unit = {
        Text(stringResource(title), style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
    }
    val cancel: @Composable () -> Unit = {
        TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.common_cancel)) }
    }

    val body: @Composable () -> Unit = {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            content(submit)
            AnimatedVisibility(visible = error != null) { error?.let { ErrorNotice(it) } }
        }
    }
    val confirm: @Composable () -> Unit = {
        if (onConfirm == null) {
            cancel()
        } else {
            DialogAction(hero, retryLabel(if (busy) submittedLabel else action, seconds), enabled, busy, submit)
        }
    }

    if (currentAppWindowInfo().compactHeight) {
        // Scroll actions along with the field when the keyboard fills most of the window.
        BasicAlertDialog(onDismissRequest = onDismiss, properties = properties, modifier = Modifier.imePadding()) {
            Surface(shape = AlertDialogDefaults.shape, color = AlertDialogDefaults.containerColor) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    icon()
                    heading()
                    val style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ProvideTextStyle(style, body)
                    FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                        if (onConfirm != null) cancel()
                        confirm()
                    }
                }
            }
        }
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.imePadding(),
        properties = properties,
        icon = icon,
        title = heading,
        text = { Box(Modifier.verticalScroll(rememberScrollState())) { body() } },
        dismissButton = if (onConfirm == null) null else cancel,
        confirmButton = confirm
    )
}

@Composable
private fun DialogAction(hero: DialogHero, label: String, enabled: Boolean, busy: Boolean, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val accent = if (hero.destructive) colors.error else colors.primary
    Button(
        onClick = onClick,
        enabled = enabled,
        colors = ButtonDefaults.buttonColors(
            containerColor = accent,
            contentColor = if (hero.destructive) colors.onError else colors.onPrimary
        )
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(label, modifier = Modifier.alpha(if (busy) 0f else 1f))
            if (busy) {
                CircularProgressIndicator(Modifier.size(ButtonDefaults.IconSize), strokeWidth = 2.dp, color = accent)
            }
        }
    }
}
