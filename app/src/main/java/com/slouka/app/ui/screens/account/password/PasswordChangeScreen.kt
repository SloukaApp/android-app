package com.slouka.app.ui.screens.account.password

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.slouka.app.R
import com.slouka.app.account.validation.FormField
import com.slouka.app.ui.adaptive.FormMaxWidth
import com.slouka.app.ui.adaptive.compactInputMode
import com.slouka.app.ui.animations.rememberInvalidInputFeedback
import com.slouka.app.ui.screens.account.AccountNavigationGuard
import com.slouka.app.ui.screens.account.password.model.PasswordChangePhase
import com.slouka.app.ui.screens.account.password.model.PasswordChangeViewEffect
import com.slouka.app.ui.screens.account.password.model.PasswordChangeViewEvent
import com.slouka.app.ui.screens.account.password.model.PasswordChangeViewModel
import com.slouka.app.ui.screens.account.password.model.PasswordChangeViewState
import com.slouka.app.ui.screens.account.password.parts.PasswordChangeTicket
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.views.bars.AdvancedLinearProgressBar
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel
import com.slouka.app.ui.views.fields.PasswordField
import com.slouka.app.ui.views.fields.newPasswordAutofill
import com.slouka.app.ui.views.snackbars.SlidingSnackbarHost
import kotlinx.coroutines.launch

@Composable
internal fun PasswordChangeScreenRoot(
    onBack: (() -> Unit)?,
    onNavigationBlocked: (Boolean) -> Unit = {},
    viewModel: PasswordChangeViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val resources = LocalResources.current

    LaunchedEffect(viewModel.effect, lifecycleOwner, resources) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            viewModel.effect.collect { effect ->
                when (effect) {
                    is PasswordChangeViewEffect.ShowError -> this@repeatOnLifecycle.launch {
                        snackbarHostState.showSnackbar(effect.message.resolve(resources))
                    }
                }
            }
        }
    }

    AccountNavigationGuard(state.phase != PasswordChangePhase.EDITING, onNavigationBlocked)
    PasswordChangeScreen(state, viewModel::onEvent, onBack, snackbarHostState)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasswordChangeScreen(
    state: PasswordChangeViewState,
    onEvent: (PasswordChangeViewEvent) -> Unit,
    onBack: (() -> Unit)?,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val autofillManager = LocalAutofillManager.current
    val canEdit = state.phase == PasswordChangePhase.EDITING
    val isLoading = state.phase == PasswordChangePhase.REQUESTING
    val accepted = state.phase == PasswordChangePhase.ACCEPTED
    var progressIsIndeterminate by remember { mutableStateOf(isLoading) }
    val steps = remember { intArrayOf(-1) }
    val feedback = Modifier.rememberInvalidInputFeedback(state.invalidAttempt)
    val newPasswordAutofill = Modifier.newPasswordAutofill(canEdit) {
        onEvent(PasswordChangeViewEvent.NewPasswordAutofilled(it))
    }
    fun fieldModifier(field: FormField): Modifier =
        (if (field in state.shakenFields) feedback else Modifier).fillMaxWidth()

    LaunchedEffect(accepted, autofillManager) {
        if (accepted) autofillManager?.commit()
    }

    Scaffold(
        topBar = {
            Column {
                if (!compactInputMode()) TopAppBar(
                    title = { Text(stringResource(R.string.password_change_title)) },
                    navigationIcon = {
                        if (onBack != null) IconButton(enabled = canEdit, onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.common_back)
                            )
                        }
                    }
                )
                Box(Modifier.fillMaxWidth().height(4.dp).padding(horizontal = 16.dp)) {
                    AdvancedLinearProgressBar(
                        steps = steps,
                        modifier = Modifier.fillMaxWidth(),
                        isVisible = isLoading,
                        onIndeterminateChanged = { progressIsIndeterminate = it }
                    )
                }
            }
        },
        snackbarHost = { SlidingSnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = FormMaxWidth).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                PasswordChangeTicket(
                    isTensioned = !canEdit,
                    isTearing = accepted && !progressIsIndeterminate,
                    onSuccessFinished = { onEvent(PasswordChangeViewEvent.SuccessAnimationFinished) },
                    currentPassword = {
                        PasswordField(
                            value = state.currentPassword,
                            onValueChange = { onEvent(PasswordChangeViewEvent.CurrentPasswordChanged(it)) },
                            label = stringResource(R.string.password_change_current),
                            enabled = canEdit,
                            imeAction = ImeAction.Next,
                            modifier = fieldModifier(FormField.CURRENT_PASSWORD)
                                .semantics { contentType = ContentType.Password },
                            error = state.fieldErrors[FormField.CURRENT_PASSWORD]?.let { stringResource(it) }
                        )
                    },
                    newPassword = {
                        PasswordField(
                            value = state.newPassword,
                            onValueChange = { onEvent(PasswordChangeViewEvent.NewPasswordChanged(it)) },
                            label = stringResource(R.string.password_change_new),
                            enabled = canEdit,
                            imeAction = ImeAction.Next,
                            modifier = fieldModifier(FormField.PASSWORD).then(newPasswordAutofill),
                            error = state.fieldErrors[FormField.PASSWORD]?.let { stringResource(it) },
                            helperText = stringResource(R.string.auth_error_password_length)
                        )
                        PasswordField(
                            value = state.passwordConfirmation,
                            onValueChange = { onEvent(PasswordChangeViewEvent.PasswordConfirmationChanged(it)) },
                            label = stringResource(R.string.password_change_confirm),
                            enabled = canEdit,
                            imeAction = ImeAction.Done,
                            modifier = fieldModifier(FormField.CONFIRMATION).padding(top = 6.dp).then(newPasswordAutofill),
                            error = state.fieldErrors[FormField.CONFIRMATION]?.let { stringResource(it) }
                        )
                    }
                )
                PasswordChangeSignOutWarning()
                Button(
                    modifier = Modifier.fillMaxWidth(),
                    enabled = canEdit,
                    onClick = {
                        focus.clearFocus()
                        keyboard?.hide()
                        onEvent(PasswordChangeViewEvent.SubmitClicked)
                    }
                ) {
                    PrimaryButtonLabel(stringResource(R.string.password_change_title))
                }
            }
        }
    }
}

@Composable
private fun PasswordChangeSignOutWarning() {
    val message = AnnotatedString(stringResource(R.string.password_change_sign_in_again))
    val warningColor = MaterialTheme.colorScheme.error
    val warningIconId = "warning"

    Text(
        text = buildAnnotatedString {
            appendInlineContent(warningIconId)
            append('\u00A0')
            append(message)
            append('\u00A0')
            appendInlineContent(warningIconId)
        },
        inlineContent = mapOf(
            warningIconId to InlineTextContent(Placeholder(16.sp, 16.sp, PlaceholderVerticalAlign.TextCenter)) {
                Icon(
                    imageVector = Icons.Rounded.Warning,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    tint = warningColor
                )
            }
        ),
        color = warningColor,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp)
            .clearAndSetSemantics { text = message }
    )
}

@Preview(showBackground = true)
@Composable
private fun PasswordChangeScreenPreview() {
    SloukaTheme {
        PasswordChangeScreen(state = PasswordChangeViewState(), onEvent = {}, onBack = {})
    }
}
