package com.slouka.app.ui.screens.passwordreset

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import com.slouka.app.R
import com.slouka.app.account.validation.FormField
import com.slouka.app.ui.animations.VerificationEnvelope
import com.slouka.app.ui.animations.passwordResetBounds
import com.slouka.app.ui.animations.rememberInvalidInputFeedback
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetPhase
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewEvent
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewModel

@Composable
internal fun SharedTransitionScope.PasswordResetEmailScreen(
    viewModel: PasswordResetViewModel,
    initialEmail: String,
    visibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onCodeReady: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbar = rememberPasswordResetSnackbar(viewModel)
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val fold = remember { Animatable(0f) }
    val openCode by rememberUpdatedState(onCodeReady)
    val target = visibilityScope.transition.targetState
    val canEdit = state.phase == PasswordResetPhase.EMAIL
    val ready = state.phase == PasswordResetPhase.CODE_READY
    val showEnvelope = ready || (state.phase == PasswordResetPhase.CODE && target == EnterExitState.PostExit)
    val emailError = state.fieldErrors[FormField.EMAIL]

    LaunchedEffect(viewModel, lifecycleOwner) {
        viewModel.initializeEmail(initialEmail)
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.onEvent(PasswordResetViewEvent.EmailStepOpened)
        }
    }

    PasswordResetScaffold(
        title = stringResource(R.string.password_reset_request_title),
        isLoading = state.isLoading,
        canGoBack = canEdit,
        onBack = onBack,
        snackbarHostState = snackbar,
        visibilityScope = visibilityScope,
        modifier = passwordResetBounds(visibilityScope)
    ) { progressIsIndeterminate ->
        LaunchedEffect(ready, progressIsIndeterminate, target) {
            if (ready && !progressIsIndeterminate && target == EnterExitState.Visible) {
                fold.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
                viewModel.onEvent(PasswordResetViewEvent.CodeStepOpened)
                openCode()
            } else if (canEdit) {
                fold.snapTo(0f)
            }
        }

        Text(
            text = stringResource(R.string.password_reset_request_description),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center
        )
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            Card(
                modifier = Modifier.fillMaxWidth().graphicsLayer {
                    val progress = if (showEnvelope) fold.value else 0f
                    scaleY = 1f - 0.55f * progress
                    scaleX = 1f - 0.06f * progress
                    alpha = 1f - progress
                }
            ) {
                OutlinedTextField(
                    value = state.email,
                    onValueChange = { viewModel.onEvent(PasswordResetViewEvent.EmailChanged(it)) },
                    label = { Text(stringResource(R.string.auth_email)) },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) },
                    enabled = canEdit,
                    singleLine = true,
                    isError = emailError != null,
                    supportingText = emailError?.let { { Text(stringResource(it)) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Done),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .rememberInvalidInputFeedback(if (emailError != null) state.invalidAttempt else 0)
                        .semantics { contentType = ContentType.EmailAddress }
                )
            }
            if (showEnvelope) {
                VerificationEnvelope(
                    modifier = Modifier.matchParentSize().graphicsLayer {
                        alpha = fold.value
                        scaleY = 0.84f + 0.16f * fold.value
                        translationY = -8.dp.toPx() * fold.value
                    },
                    open = false
                ) {
                    Spacer(Modifier.fillMaxWidth().height(48.dp))
                }
            }
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = canEdit,
            onClick = {
                focus.clearFocus()
                keyboard?.hide()
                viewModel.onEvent(PasswordResetViewEvent.RequestCode)
            }
        ) {
            Text(stringResource(R.string.password_reset_send_code))
        }
    }
}
