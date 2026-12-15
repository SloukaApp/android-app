package com.slouka.app.ui.screens.practice

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.os.ConfigurationCompat
import com.slouka.app.R
import com.slouka.app.practice.PracticeFinishReason
import com.slouka.app.practice.PracticeMode
import com.slouka.app.practice.PracticeSession
import com.slouka.app.ui.theme.SloukaTheme
import com.slouka.app.ui.theme.emphasized
import com.slouka.app.ui.theme.tabular
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
internal fun PracticeResult(session: PracticeSession) {
    val rate = session.successRate
    val interrupted = session.finishReason == PracticeFinishReason.INTERRUPTED
    val perfect = !interrupted && rate == 1.0
    val title = when {
        interrupted -> R.string.practice_interrupted
        perfect -> R.string.practice_perfect
        else -> R.string.practice_finished
    }
    val preview = LocalInspectionMode.current
    val progress = remember(session.id) { Animatable(if (preview) 1f else 0f) }
    LaunchedEffect(progress) {
        progress.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
    }

    val typography = MaterialTheme.typography
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            if (interrupted) Icons.Rounded.Flag else Icons.Rounded.CheckCircle,
            contentDescription = null,
            tint = colors.primary,
            modifier = Modifier.size(48.dp).graphicsLayer {
                val pulse = if (perfect) 0.18f * sin(progress.value * PI).toFloat() else 0f
                scaleX = 0.8f + 0.2f * progress.value + pulse
                scaleY = scaleX
            }
        )
        if (rate != null) {
            val summary = stringResource(R.string.practice_summary, session.successful, session.answered)
            Text(
                stringResource(R.string.practice_position, (session.successful * progress.value).roundToInt(), session.answered),
                style = typography.displayMedium.tabular.emphasized,
                color = colors.primary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                autoSize = TextAutoSize.StepBased(minFontSize = 20.sp, maxFontSize = typography.displayMedium.fontSize),
                modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = summary }.graphicsLayer {
                    alpha = progress.value
                    scaleX = 0.84f + 0.16f * progress.value
                    scaleY = scaleX
                }
            )
        }
        Text(
            stringResource(title),
            style = typography.headlineSmall.emphasized,
            textAlign = TextAlign.Center
        )
        if (interrupted) {
            Text(
                stringResource(R.string.practice_reviewed, session.answered, session.cards.size),
                style = typography.bodyLarge.tabular,
                textAlign = TextAlign.Center
            )
        }
        if (rate != null) {
            val locale = ConfigurationCompat.getLocales(LocalConfiguration.current)[0] ?: Locale.getDefault()
            val percent = remember(locale, rate) { NumberFormat.getPercentInstance(locale).format(rate) }
            Text(
                stringResource(R.string.practice_success_rate, percent),
                style = typography.titleMedium.tabular,
                color = colors.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun PracticeResultPreview() {
    SloukaTheme {
        PracticeResult(
            PracticeSession("preview", null, PracticeMode.FORWARD, "", null, PracticeFinishReason.COMPLETED, emptyList(), 20, 18)
        )
    }
}
