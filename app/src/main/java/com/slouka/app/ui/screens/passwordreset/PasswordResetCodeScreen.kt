package com.slouka.app.ui.screens.passwordreset

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalAutofillManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.slouka.app.R
import com.slouka.app.account.validation.FormField
import com.slouka.app.ui.animations.VerificationEnvelope
import com.slouka.app.ui.animations.rememberInvalidInputFeedback
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetPhase
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewEvent
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewModel
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewState
import com.slouka.app.ui.views.decos.VerificationStamp
import com.slouka.app.ui.views.fields.OtpCodeField
import com.slouka.app.ui.views.fields.PasswordField
import com.slouka.app.ui.views.fields.newPasswordAutofill
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun SharedTransitionScope.PasswordResetCodeScreen(
    viewModel: PasswordResetViewModel,
    visibilityScope: AnimatedVisibilityScope,
    onBack: () -> Unit,
    onPasswordReset: (String) -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackbar = rememberPasswordResetSnackbar(viewModel)
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val autofill = LocalAutofillManager.current
    val finish by rememberUpdatedState(onPasswordReset)
    val canEdit = state.phase == PasswordResetPhase.CODE
    val accepted = state.phase == PasswordResetPhase.RESET
    val visible = visibilityScope.transition.targetState == EnterExitState.Visible
    val confirmation = remember { Animatable(0f) }
    val feedback = Modifier.rememberInvalidInputFeedback(state.invalidAttempt)
    val onEvent = viewModel::onEvent
    val codeLabel = stringResource(R.string.password_reset_code_label)
    val passwordAutofill = Modifier.newPasswordAutofill(canEdit) {
        onEvent(PasswordResetViewEvent.NewPasswordAutofilled(it))
    }
    fun fieldModifier(field: FormField): Modifier =
        if (field in state.shakenFields) feedback else Modifier

    LaunchedEffect(state.phase, visible) {
        if (state.phase == PasswordResetPhase.EMAIL && visible) onBack()
    }
    PasswordResetScaffold(
        title = stringResource(R.string.password_reset_code_title),
        isLoading = state.isLoading,
        canGoBack = canEdit,
        onBack = {
            autofill?.cancel()
            onBack()
        },
        snackbarHostState = snackbar,
        visibilityScope = visibilityScope
    ) { progressIsIndeterminate ->
        LaunchedEffect(accepted, progressIsIndeterminate, visible) {
            if (accepted && !progressIsIndeterminate && visible) {
                confirmation.animateTo(1f, tween(230, easing = FastOutSlowInEasing))
                delay(280.milliseconds)
                autofill?.commit()
                finish(state.email)
            }
        }

        Text(
            text = stringResource(R.string.verification_enter_code_for_email, state.email),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        VerificationEnvelope(modifier = Modifier.fillMaxWidth(), openDelayMillis = 0) {
            PasswordResetCodeStrip(
                state = state,
                enabled = canEdit,
                onChange = { onEvent(PasswordResetViewEvent.CodeChanged(it)) },
                onComplete = { focus.moveFocus(FocusDirection.Next) },
                modifier = fieldModifier(FormField.CODE).semantics { contentDescription = codeLabel }
            )
        }
        state.fieldErrors[FormField.CODE]?.let { error ->
            Text(stringResource(error), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
        TextButton(
            enabled = canEdit,
            onClick = {
                focus.clearFocus()
                keyboard?.hide()
                onEvent(PasswordResetViewEvent.ResendCode)
            }
        ) {
            Text(stringResource(R.string.verification_resend))
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PasswordField(
                    value = state.newPassword,
                    onValueChange = { onEvent(PasswordResetViewEvent.NewPasswordChanged(it)) },
                    label = stringResource(R.string.password_change_new),
                    enabled = canEdit,
                    imeAction = ImeAction.Next,
                    modifier = fieldModifier(FormField.PASSWORD).fillMaxWidth().then(passwordAutofill),
                    error = state.fieldErrors[FormField.PASSWORD]?.let { stringResource(it) },
                    helperText = stringResource(R.string.auth_error_password_length)
                )
                PasswordField(
                    value = state.passwordConfirmation,
                    onValueChange = { onEvent(PasswordResetViewEvent.PasswordConfirmationChanged(it)) },
                    label = stringResource(R.string.password_change_confirm),
                    enabled = canEdit,
                    imeAction = ImeAction.Done,
                    modifier = fieldModifier(FormField.CONFIRMATION).fillMaxWidth().then(passwordAutofill),
                    error = state.fieldErrors[FormField.CONFIRMATION]?.let { stringResource(it) }
                )
                PasswordResetStamp(
                    showStamp = accepted,
                    impression = confirmation.asState(),
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
        Button(
            modifier = Modifier.fillMaxWidth(),
            enabled = canEdit,
            onClick = {
                focus.clearFocus()
                keyboard?.hide()
                onEvent(PasswordResetViewEvent.ConfirmReset)
            }
        ) {
            Text(stringResource(R.string.password_reset_confirm))
        }
        TextButton(
            enabled = canEdit,
            onClick = {
                autofill?.cancel()
                onBack()
            }
        ) {
            Text(stringResource(R.string.password_reset_edit_email))
        }
    }
}

@Composable
private fun PasswordResetStamp(
    showStamp: Boolean,
    impression: State<Float>,
    modifier: Modifier = Modifier
) {
    val guideColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
    Box(modifier.size(width = 58.dp, height = 42.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(width = 40.dp, height = 24.dp)) {
            val strokeWidth = 2.dp.toPx()
            drawRoundRect(
                color = guideColor,
                topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f),
                size = Size(size.width - strokeWidth, size.height - strokeWidth),
                cornerRadius = CornerRadius(2.dp.toPx()),
                style = Stroke(
                    width = strokeWidth,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 3.dp.toPx()))
                )
            )
        }
        if (showStamp) {
            VerificationStamp(
                impression = impression,
                modifier = Modifier.size(width = 54.dp, height = 32.dp),
                initialScale = 1.24f,
                fadeInFraction = 0.55f
            ) {
                Icon(Icons.Rounded.Check, stringResource(R.string.password_change_success))
            }
        }
    }
}

@Composable
private fun PasswordResetCodeStrip(
    state: PasswordResetViewState,
    enabled: Boolean,
    onChange: (String) -> Unit,
    onComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 22.dp)) {
        val cellSize = ((maxWidth - 40.dp) / 6).coerceIn(1.dp, 42.dp)
        AnimatedContent(
            targetState = state.codeRevision,
            modifier = Modifier.fillMaxWidth().clipToBounds(),
            contentAlignment = Alignment.Center,
            transitionSpec = {
                val enter = slideInVertically(tween(260)) { it / 2 } + fadeIn(tween(220))
                val exit = slideOutVertically(tween(200)) { -it / 2 } + fadeOut(tween(170))
                (enter togetherWith exit).using(null)
            },
            label = "password_reset_code"
        ) { revision ->
            OtpCodeField(
                otpText = state.code,
                onOtpTextChange = onChange,
                onOtpComplete = { onComplete() },
                enabled = enabled && revision == state.codeRevision,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Next),
                cellSize = cellSize,
                animateCells = false,
                isError = FormField.CODE in state.fieldErrors,
                hideKeyboardOnComplete = false,
                modifier = modifier
            )
        }
    }
}
