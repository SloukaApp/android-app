package com.slouka.app.ui.views.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.slouka.app.R
import com.slouka.app.notifications.ReminderSettings
import com.slouka.app.ui.animations.ExpansionMotion
import com.slouka.app.ui.screens.settings.model.ReminderViewState
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.decos.AnimatedNotificationBell
import com.slouka.app.ui.views.errors.RetryErrorBanner
import com.slouka.app.ui.views.errors.rememberRetrySeconds
import java.util.Calendar

@Composable
internal fun NotificationSettings(
    state: ReminderViewState,
    onEnabled: (Boolean) -> Unit,
    onTimeChange: (Int) -> Unit,
    onPermissionChanged: () -> Unit,
    onRetry: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        onPermissionChanged()
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { onPermissionChanged() }

    val settings = state.settings
    val seconds = rememberRetrySeconds(state.error)
    val enabled = settings?.enabled == true
    var picking by rememberSaveable { mutableStateOf(false) }
    val toggle: (Boolean) -> Unit = { checked ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onEnabled(checked)
        if (checked && Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }
    Column {
        GroupedListTitle(stringResource(R.string.app_settings_notifications))
        GroupedListItem(index = 0, count = if (enabled) 2 else 1, animateCorners = true) {
            ListItem(
                headlineContent = {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        Text(stringResource(R.string.reminder_daily))
                        Text(
                            stringResource(R.string.reminder_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                leadingContent = { AnimatedNotificationBell(enabled, Modifier.size(28.dp)) },
                trailingContent = { Switch(checked = enabled, enabled = settings != null, onCheckedChange = null) },
                colors = GroupedListDefaults.itemColors(),
                modifier = Modifier.toggleable(enabled, enabled = settings != null, role = Role.Switch, onValueChange = toggle)
            )
        }
        AnimatedVisibility(visible = enabled, enter = ExpansionMotion.enter, exit = ExpansionMotion.exit) {
            if (settings != null) GroupedListItem(
                index = 1,
                count = 2,
                modifier = Modifier.padding(top = GroupedListDefaults.itemGap)
            ) {
                val time = Calendar.getInstance().apply {
                    set(Calendar.HOUR_OF_DAY, settings.minutes / 60)
                    set(Calendar.MINUTE, settings.minutes % 60)
                }
                ListItem(
                    headlineContent = { Text(stringResource(R.string.reminder_time)) },
                    supportingContent = { Text(settings.timezone) },
                    leadingContent = { Icon(Icons.Rounded.Schedule, null) },
                    trailingContent = {
                        if (state.saving) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        else Text(DateFormat.getTimeFormat(context).format(time.time), color = MaterialTheme.colorScheme.primary)
                    },
                    colors = GroupedListDefaults.itemColors(),
                    modifier = Modifier.clickable(enabled = enabled && !state.saving && seconds == 0) { picking = true }
                )
            }
        }
        AnimatedVisibility(visible = enabled && !state.allowed, enter = ExpansionMotion.enter, exit = ExpansionMotion.exit) {
            Column {
                ListItem(
                    headlineContent = { Text(stringResource(R.string.reminder_blocked)) },
                    leadingContent = { Icon(Icons.Rounded.WarningAmber, null, tint = MaterialTheme.colorScheme.error) },
                    colors = GroupedListDefaults.itemColors()
                )
                TextButton(onClick = {
                    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    } else Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + context.packageName))
                    context.startActivity(intent)
                }) { Text(stringResource(R.string.reminder_open_settings)) }
            }
        }
        state.error?.let {
            RetryErrorBanner(it, onRetry, modifier = Modifier.padding(top = 8.dp), enabled = !state.saving)
        }
    }
    if (picking && settings != null && enabled) {
        ReminderTimeDialog(settings.minutes, onDismiss = { picking = false }) {
            picking = false
            onTimeChange(it)
        }
    }
}

@Preview
@Composable
private fun NotificationSettingsPreview() {
    SloukaTheme {
        NotificationSettings(ReminderViewState(ReminderSettings(enabled = true), allowed = true), {}, {}, {}, {})
    }
}
