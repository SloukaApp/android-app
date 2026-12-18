package com.slouka.app.ui.screens.about

import android.content.ClipData
import android.os.Build
import android.text.format.Formatter
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeveloperMode
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.slouka.app.BuildConfig
import com.slouka.app.R
import com.slouka.app.diagnostics.DiagnosticsSnapshot
import com.slouka.app.diagnostics.NetworkTransport
import com.slouka.app.diagnostics.RequestRecord
import com.slouka.app.ui.screens.about.model.DiagnosticGroup
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.settings.DetailValue
import com.slouka.app.ui.views.settings.ExpandableDetails
import com.slouka.app.ui.views.settings.GroupedList
import com.slouka.app.ui.views.settings.localDateTime
import kotlin.time.Instant
import kotlinx.coroutines.launch

@Composable
internal fun DiagnosticsScreen(snapshot: DiagnosticsSnapshot?, onBack: () -> Unit) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val title = stringResource(R.string.diagnostics_title)
    val groups = snapshot?.let { diagnosticGroups(it) }.orEmpty()

    AboutScaffold(title, onBack, actions = {
        IconButton(enabled = snapshot != null, onClick = {
            val report = groups.joinToString("\n\n") { group ->
                context.getString(group.title) + "\n" + group.rows.joinToString("\n") { (label, value) ->
                    context.getString(label) + " – " + value
                }
            }
            scope.launch { clipboard.setClipEntry(ClipEntry(ClipData.newPlainText(title, report))) }
        }) {
            Icon(Icons.Rounded.ContentCopy, stringResource(R.string.diagnostics_copy))
        }
    }) {
        if (snapshot == null) {
            CircularProgressIndicator()
            return@AboutScaffold
        }

        Text(
            stringResource(R.string.diagnostics_note), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        GroupedList(count = groups.size) { index ->
            val (heading, icon, rows) = groups[index]
            var expanded by rememberSaveable { mutableStateOf(index == 0) }
            ExpandableDetails(
                title = stringResource(heading), icon = icon, expanded = expanded,
                subtitle = if (heading == R.string.diagnostics_errors) {
                    stringResource(R.string.diagnostics_count, snapshot.errors.size)
                } else null,
                enabled = true, onToggle = { expanded = !expanded }
            ) {
                rows.forEachIndexed { position, (label, value) ->
                    if (position > 0 && heading == R.string.diagnostics_errors) HorizontalDivider()
                    DetailValue(label, value, selectable = true)
                }
            }
        }
        DeveloperTools()
    }
}

@Composable
private fun diagnosticGroups(snapshot: DiagnosticsSnapshot): List<DiagnosticGroup> {
    val window = LocalWindowInfo.current.containerDpSize
    val density = LocalDensity.current
    val unknown = stringResource(R.string.diagnostics_unknown)
    val yes = stringResource(R.string.diagnostics_yes)
    val no = stringResource(R.string.diagnostics_no)
    val network = when (snapshot.network) {
        NetworkTransport.OFFLINE -> R.string.diagnostics_offline
        NetworkTransport.WIFI -> R.string.diagnostics_wifi
        NetworkTransport.MOBILE -> R.string.diagnostics_mobile
        NetworkTransport.ETHERNET -> R.string.diagnostics_ethernet
        NetworkTransport.VPN -> R.string.diagnostics_vpn
        NetworkTransport.OTHER -> R.string.diagnostics_other
    }
    val errors = snapshot.errors.map { R.string.diagnostics_request to it.description() }
    return listOf(
        DiagnosticGroup(R.string.diagnostics_build, Icons.Rounded.DeveloperMode, listOf(
            R.string.diagnostics_app to "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · ${BuildConfig.BUILD_TYPE} · ${BuildConfig.GIT_REVISION}",
            R.string.diagnostics_device to "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})",
            R.string.diagnostics_window to stringResource(
                R.string.diagnostics_size, window.width.value.toInt(), window.height.value.toInt(), density.density
            )
        )),
        DiagnosticGroup(R.string.diagnostics_network, Icons.Rounded.Cloud, listOf(
            R.string.diagnostics_transport to stringResource(network),
            R.string.diagnostics_last_request to (snapshot.lastRequest?.description() ?: unknown)
        )),
        DiagnosticGroup(R.string.diagnostics_session, Icons.Rounded.Security, listOf(
            R.string.diagnostics_expiry to (snapshot.accessExpiresAt?.let { localDateTime(it) } ?: unknown),
            R.string.diagnostics_refresh to (snapshot.lastRefresh?.description() ?: unknown)
        )),
        DiagnosticGroup(R.string.diagnostics_storage, Icons.Rounded.Storage, listOf(
            R.string.diagnostics_schema to (snapshot.databaseVersion?.toString() ?: unknown),
            R.string.diagnostics_bytes to (snapshot.databaseBytes?.let { Formatter.formatFileSize(LocalContext.current, it) } ?: unknown),
            R.string.diagnostics_decks to (snapshot.deckCount?.toString() ?: unknown),
            R.string.diagnostics_cards to (snapshot.cardCount?.toString() ?: unknown)
        )),
        DiagnosticGroup(R.string.app_settings_notifications, Icons.Rounded.Notifications, listOf(
            R.string.diagnostics_allowed to if (snapshot.notificationPermission) yes else no,
            R.string.diagnostics_enabled to if (snapshot.remindersEnabled) yes else no,
            R.string.diagnostics_scheduled to (snapshot.scheduledAt?.let { localDateTime(Instant.fromEpochMilliseconds(it)) }
                ?: stringResource(R.string.diagnostics_unscheduled))
        )),
        DiagnosticGroup(R.string.diagnostics_errors, Icons.Rounded.ErrorOutline, errors.ifEmpty {
            listOf(R.string.diagnostics_request to stringResource(R.string.diagnostics_empty))
        })
    )
}

@Composable
private fun RequestRecord.description(): String {
    val result = this.code?.let { "HTTP $it" } ?: this.failure
    val time = localDateTime(Instant.fromEpochMilliseconds(this.timestamp))
    val duration = stringResource(R.string.diagnostics_duration, this.duration)
    val identifier = this.requestId?.let { "\nX-Request-ID · $it" }.orEmpty()
    return "${this.operation}\n$time · $result · $duration$identifier"
}

@Preview(showBackground = true)
@Composable
private fun DiagnosticsScreenPreview() {
    SloukaTheme {
        DiagnosticsScreen(
            DiagnosticsSnapshot(NetworkTransport.WIFI, null, null, null, 3, 8192, 4, 52, true, true, null, emptyList()),
            onBack = {}
        )
    }
}
