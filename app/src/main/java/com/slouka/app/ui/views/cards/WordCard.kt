package com.slouka.app.ui.views.cards

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.slouka.app.R
import com.slouka.app.ui.theme.dictionaryCaption
import com.slouka.app.ui.theme.emphasized
import com.slouka.app.ui.theme.headword
import com.slouka.app.ui.views.fadeScrollEdges
import com.slouka.app.words.WordMeaning

@Composable
internal fun WordCard(
    title: String,
    meanings: List<WordMeaning>,
    maxHeight: Dp,
    modifier: Modifier = Modifier,
    forms: String? = null,
    source: String? = null,
    footer: (@Composable () -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    action: @Composable () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth().heightIn(max = maxHeight),
        shape = WordCardShape(),
        color = containerColor,
        contentColor = colors.onSurface
    ) {
        WordCardContent(title, meanings, forms = forms, source = source, footer = footer, containerColor = containerColor, action = action)
    }
}

@Composable
internal fun WordCardContent(
    title: String,
    meanings: List<WordMeaning>,
    modifier: Modifier = Modifier,
    forms: String? = null,
    source: String? = null,
    note: String? = null,
    status: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
    detailsModifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    action: @Composable () -> Unit
) {
    val typography = MaterialTheme.typography
    var expanded by rememberSaveable { mutableStateOf(false) }
    val meaningsScroll = rememberScrollState()
    val moreCount = meanings.size - 1
    val toggleMeanings = { expanded = !expanded }
    LaunchedEffect(expanded) {
        if (!expanded) meaningsScroll.scrollTo(0)
    }

    Column(
        modifier = modifier.padding(start = 28.dp, end = 16.dp, top = 14.dp, bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    title,
                    style = typography.headlineSmall.headword,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                forms?.let {
                    Text(it, style = typography.bodySmall.dictionaryCaption, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            action()
        }
        if (meanings.isNotEmpty() || note != null || status != null || footer != null) {
            Box(
                Modifier.fillMaxWidth().weight(1f, fill = false).then(detailsModifier)
                    .fadeScrollEdges(meaningsScroll, containerColor)
                    .verticalScroll(meaningsScroll)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    WordCardMeanings(meanings, expanded, containerColor)
                    if (moreCount > 0 && footer != null) {
                        WordCardMeaningsButton(expanded, moreCount, toggleMeanings)
                    }
                    if (note != null) {
                        Text(stringResource(R.string.deck_card_details_note), style = typography.labelLarge)
                        Text(note, style = typography.bodyMedium)
                    }
                    status?.invoke()
                    footer?.invoke()
                }
            }
        }
        if (moreCount > 0 && footer == null) {
            WordCardMeaningsButton(expanded, moreCount, toggleMeanings, detailsModifier)
        }
        if (source != null) {
            Text(source, style = typography.labelSmall.dictionaryCaption, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun WordCardMeaningsButton(expanded: Boolean, count: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    TextButton(onClick = onClick, modifier = modifier) {
        Icon(
            if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = null
        )
        Text(
            if (expanded) stringResource(R.string.home_search_hide_meanings)
            else pluralStringResource(R.plurals.home_search_show_more_meanings, count, count)
        )
    }
}

@Composable
private fun WordCardMeanings(meanings: List<WordMeaning>, expanded: Boolean, containerColor: Color) {
    if (meanings.size < 2) {
        meanings.firstOrNull()?.let { MeaningContent(it) }
        return
    }

    val colors = MaterialTheme.colorScheme
    val numberColor = lerp(containerColor, colors.onSurface, 0.14f)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        NumberedMeaning(number = 1, meaning = meanings.first(), numberColor = numberColor)
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(expandFrom = Alignment.Top) + fadeIn(),
            exit = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                meanings.drop(1).forEachIndexed { index, meaning ->
                    HorizontalDivider(
                        modifier = Modifier.padding(start = 36.dp),
                        color = colors.onSurface.copy(alpha = 0.16f)
                    )
                    NumberedMeaning(number = index + 2, meaning = meaning, numberColor = numberColor)
                }
            }
        }
    }
}

@Composable
private fun NumberedMeaning(number: Int, meaning: WordMeaning, numberColor: Color) {
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Surface(shape = CircleShape, color = numberColor, contentColor = MaterialTheme.colorScheme.onSurface) {
            Text(
                stringResource(R.string.home_search_meaning_number, number),
                style = typography.labelMedium.emphasized,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(min = 26.dp).padding(horizontal = 5.dp, vertical = 3.dp)
            )
        }
        MeaningContent(meaning, Modifier.weight(1f))
    }
}

@Composable
private fun MeaningContent(meaning: WordMeaning, modifier: Modifier = Modifier) {
    val typography = MaterialTheme.typography
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(meaning.definition, style = typography.bodyLarge)
        meaning.examples.forEach { example ->
            Text(
                example.text,
                style = typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        meaning.dictionaryName?.let { Text(it, style = typography.labelSmall.dictionaryCaption) }
    }
}

