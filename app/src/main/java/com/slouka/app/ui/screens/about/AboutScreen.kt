package com.slouka.app.ui.screens.about

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Source
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.BuildConfig
import com.slouka.app.R
import com.slouka.app.ui.adaptive.centeredWidth
import com.slouka.app.ui.animations.PredictiveBackAnimation
import com.slouka.app.ui.animations.revealContainer
import com.slouka.app.ui.screens.about.model.AboutViewModel
import com.slouka.app.ui.screens.about.model.AboutViewState
import com.slouka.app.ui.screens.about.parts.AboutLogo
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.theme.dictionaryCaption
import com.slouka.app.ui.theme.headword
import com.slouka.app.ui.views.settings.ExpandableDetails
import com.slouka.app.ui.views.settings.GroupedList
import com.slouka.app.ui.views.settings.GroupedListDefaults
import com.slouka.app.ui.views.snackbars.SlidingSnackbarHost
import kotlinx.coroutines.launch

@Composable
internal fun AboutScreenRoot(onBack: () -> Unit, viewModel: AboutViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AboutScreen(state, onBack, viewModel::tapLogo, viewModel::closeDiagnostics) {
        val snapshot by viewModel.snapshot.collectAsStateWithLifecycle()
        LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }
        DiagnosticsScreen(snapshot, viewModel::closeDiagnostics)
    }
}

@Composable
private fun AboutScreen(
    state: AboutViewState,
    onBack: () -> Unit,
    onLogo: () -> Unit,
    onClose: () -> Unit,
    diagnostics: @Composable () -> Unit
) {
    val intro = remember { Animatable(0f) }
    val motion = remember { Animatable(if (state.diagnosticsOpen) 1f else 0f) }
    val open = state.diagnosticsOpen
    val animating by remember { derivedStateOf { motion.value > 0f } }
    val showing = open || animating
    val reveal = { ((motion.value - 0.36f) / 0.64f).coerceIn(0f, 1f) }
    var anchor by remember { mutableStateOf<Rect?>(null) }
    var changesExpanded by rememberSaveable { mutableStateOf(false) }
    val uriHandler = LocalUriHandler.current
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val linkError = stringResource(R.string.about_link_error)
    val openDocument: (String) -> Unit = { url ->
        try {
            uriHandler.openUri(url)
        } catch (_: IllegalArgumentException) {
            scope.launch { snackbar.showSnackbar(linkError) }
        } catch (_: SecurityException) {
            scope.launch { snackbar.showSnackbar(linkError) }
        }
    }
    val colors = MaterialTheme.colorScheme

    LaunchedEffect(Unit) { intro.animateTo(1f, tween(360, delayMillis = 310)) }
    LaunchedEffect(open) {
        if (open) motion.animateTo(1f, tween(720))
        else if (motion.value > 0f) motion.animateTo(0f, tween(620))
    }
    PredictiveBackAnimation(enabled = showing, progress = motion, onDismiss = onClose)

    Box(Modifier.fillMaxSize()) {
        val behind = if (showing) Modifier.clearAndSetSemantics { hideFromAccessibility() } else Modifier
        AboutScaffold(
            stringResource(R.string.about_title), onBack, behind, scrollEnabled = !showing,
            snackbarHost = { SlidingSnackbarHost(snackbar) }
        ) {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                AboutLogo(
                    taps = state.taps,
                    progress = { motion.value },
                    onClick = { if (!showing) onLogo() },
                    modifier = Modifier.onGloballyPositioned { anchor = it.boundsInRoot() }
                )
                Column(
                    Modifier.graphicsLayer { alpha = intro.value }.padding(top = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(stringResource(R.string.app_name), style = MaterialTheme.typography.displaySmall.headword)
                    Text(
                        stringResource(R.string.about_version, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE),
                        style = MaterialTheme.typography.labelLarge, color = colors.primary
                    )
                    Text(
                        stringResource(R.string.about_tagline), Modifier.padding(top = 8.dp),
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant
                    )
                }
            }

            GroupedList(count = 4, modifier = Modifier.graphicsLayer {
                alpha = intro.value
                translationY = (1f - intro.value) * 18.dp.toPx()
            }) { index ->
                when (index) {
                    0 -> ExpandableDetails(
                        title = stringResource(R.string.about_changes), subtitle = null, icon = Icons.Rounded.History,
                        expanded = changesExpanded, enabled = !showing, onToggle = { changesExpanded = !changesExpanded }
                    ) {
                        Text(stringResource(R.string.about_changes_body))
                    }
                    1 -> DocumentLink(
                        title = stringResource(R.string.about_terms), icon = Icons.AutoMirrored.Rounded.Article,
                        url = stringResource(R.string.about_terms_url), enabled = !showing, onOpen = openDocument
                    )
                    2 -> DocumentLink(
                        title = stringResource(R.string.about_privacy), icon = Icons.Rounded.Policy,
                        url = stringResource(R.string.about_privacy_url), enabled = !showing, onOpen = openDocument
                    )
                    else -> DocumentLink(
                        title = stringResource(R.string.about_license), icon = Icons.Rounded.Source,
                        url = stringResource(R.string.about_license_url), enabled = !showing, onOpen = openDocument,
                        subtitle = stringResource(R.string.about_symbols)
                    )
                }
            }
            Text(
                stringResource(R.string.about_footer),
                Modifier.fillMaxWidth().graphicsLayer { alpha = intro.value },
                textAlign = TextAlign.Center, style = MaterialTheme.typography.bodyLarge.dictionaryCaption,
                color = colors.onSurfaceVariant
            )
        }
        if (showing) {
            var origin by remember { mutableStateOf(Offset.Zero) }
            Box(Modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }
                .revealContainer(
                    anchor = { anchor?.translate(-origin) }, shape = RoundedCornerShape(32.dp),
                    container = colors.primaryContainer, background = colors.background, progress = reveal
                )) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = reveal() }) { diagnostics() }
            }
        }
    }
}

@Composable
private fun DocumentLink(
    title: String,
    icon: ImageVector,
    url: String,
    enabled: Boolean,
    onOpen: (String) -> Unit,
    subtitle: String? = null
) {
    val published = url.isNotBlank()
    val description = if (published) subtitle else stringResource(R.string.about_unpublished)
    ListItem(
        headlineContent = { Text(title) },
        leadingContent = { Icon(icon, contentDescription = null) },
        supportingContent = description?.let { { Text(it) } },
        trailingContent = if (published) {
            { Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null) }
        } else null,
        colors = GroupedListDefaults.itemColors(),
        modifier = Modifier.clickable(
            enabled = enabled && published,
            role = Role.Button,
            onClickLabel = if (published) stringResource(R.string.about_open_link) else null
        ) { onOpen(url) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    scrollEnabled: Boolean = true,
    actions: @Composable () -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    Scaffold(modifier = modifier, snackbarHost = snackbarHost, topBar = {
        TopAppBar(
            title = { Text(title) },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.common_back))
                }
            },
            actions = { actions() }
        )
    }) { padding ->
        Column(
            Modifier.padding(padding).centeredWidth().verticalScroll(rememberScrollState(), enabled = scrollEnabled)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
            content = content
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutScreenPreview() {
    SloukaTheme { AboutScreen(AboutViewState(), {}, {}, {}) {} }
}
