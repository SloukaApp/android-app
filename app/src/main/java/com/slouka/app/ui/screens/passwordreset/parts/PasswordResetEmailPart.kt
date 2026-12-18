package com.slouka.app.ui.screens.passwordreset.parts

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
import androidx.compose.runtime.remember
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
import com.slouka.app.R
import com.slouka.app.account.validation.FormField
import com.slouka.app.ui.adaptive.currentAppWindowInfo
import com.slouka.app.ui.adaptive.keepFieldVisible
import com.slouka.app.ui.animations.VerificationEnvelope
import com.slouka.app.ui.animations.rememberInvalidInputFeedback
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetPhase
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewEvent
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewState
import com.slouka.app.ui.screens.passwordreset.model.PasswordResetViewStep
import com.slouka.app.ui.views.buttons.PrimaryButtonLabel

@Composable
internal fun PasswordResetEmailPart(
    state: PasswordResetViewState,
    visible: Boolean,
    progressIsIndeterminate: Boolean,
    onEvent: (PasswordResetViewEvent) -> Unit
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val fold = remember { Animatable(0f) }
    val canEdit = state.phase == PasswordResetPhase.EMAIL
    val ready = state.phase == PasswordResetPhase.CODE_READY
    val showEnvelope = ready || state.step == PasswordResetViewStep.CODE
    val emailError = state.fieldErrors[FormField.EMAIL]

    LaunchedEffect(ready, progressIsIndeterminate, visible) {
        if (ready && !progressIsIndeterminate && visible) {
            fold.animateTo(1f, tween(300, easing = FastOutSlowInEasing))
            onEvent(PasswordResetViewEvent.CodeRequestAnimationFinished)
        } else if (canEdit) {
            fold.snapTo(0f)
        }
    }

    if (!currentAppWindowInfo().useAuthPanes) Text(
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
                onValueChange = { onEvent(PasswordResetViewEvent.EmailChanged(it)) },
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
                    .keepFieldVisible()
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
            onEvent(PasswordResetViewEvent.RequestCode)
        }
    ) {
        PrimaryButtonLabel(stringResource(R.string.password_reset_send_code))
    }
}
