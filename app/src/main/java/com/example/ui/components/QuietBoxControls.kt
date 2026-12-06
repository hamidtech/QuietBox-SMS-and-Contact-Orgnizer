package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.focus.onFocusChanged
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

internal object QuietBoxControls {
    val touch = 48.dp
    val inset = 16.dp
    val gap = 8.dp
}

/** Natural text follows the first strong character of each paragraph. */
@Composable
internal fun TextStyle.quietBoxInputDirection(fixedLtr: Boolean = false) = copy(
    textAlign = TextAlign.Start,
    textDirection = when {
        fixedLtr -> TextDirection.Ltr
        LocalLayoutDirection.current == LayoutDirection.Rtl -> TextDirection.ContentOrRtl
        else -> TextDirection.ContentOrLtr
    }
)

@Composable
internal fun QuietBoxSearch(
    query: String,
    onQuery: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    focusRequester: FocusRequester? = null
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography.bodyMedium.quietBoxInputDirection()
    Column(modifier) {
        BasicTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth().then(focusRequester?.let { Modifier.focusRequester(it) } ?: Modifier).semantics { contentDescription = label },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            textStyle = typography.copy(color = colors.onSurface),
            cursorBrush = SolidColor(colors.primary),
            decorationBox = { field ->
                QuietBoxInputSurface(hasError = error != null) {
                    Row(Modifier.fillMaxWidth().heightIn(min = QuietBoxControls.touch).padding(start = QuietBoxControls.inset),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QuietBoxControls.gap)) {
                        Icon(Icons.Default.Search, null, Modifier.size(20.dp))
                        Box(Modifier.weight(1f).padding(vertical = QuietBoxControls.gap), propagateMinConstraints = true) {
                            if (query.isEmpty()) Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis, style = typography)
                            field()
                        }
                        if (query.isNotEmpty()) TextButton(onClick = { onQuery("") }) { Text("Clear") }
                        else Spacer(Modifier.width(QuietBoxControls.gap))
                    }
                }
            }
        )
        error?.let { Text(it, Modifier.padding(start = QuietBoxControls.inset, top = 4.dp),
            style = MaterialTheme.typography.labelSmall, color = colors.error) }
    }
}

@Composable
private fun QuietBoxInputSurface(hasError: Boolean = false, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (hasError) colors.errorContainer else colors.surfaceContainerHigh,
        contentColor = if (hasError) colors.onErrorContainer else colors.onSurface,
        content = content
    )
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun QuietBoxFormInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String = label,
    enabled: Boolean = true,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default
) {
    val colors = MaterialTheme.colorScheme
    val relocation = remember { BringIntoViewRequester() }
    val scope = rememberCoroutineScope()
    val fixedLtr = when (keyboardOptions.keyboardType) {
        KeyboardType.Phone, KeyboardType.Number, KeyboardType.Decimal, KeyboardType.Uri, KeyboardType.Email -> true
        else -> false
    }
    val textStyle = MaterialTheme.typography.bodyMedium.quietBoxInputDirection(fixedLtr).copy(color = colors.onSurface)
    Column(modifier.bringIntoViewRequester(relocation), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = colors.onSurfaceVariant)
        BasicTextField(
            value = value, onValueChange = onValueChange,
            modifier = Modifier.fillMaxWidth().onFocusChanged { focus ->
                if (focus.isFocused) scope.launch { relocation.bringIntoView() }
            }.semantics { contentDescription = label },
            enabled = enabled, singleLine = singleLine, maxLines = if (singleLine) 1 else 4,
            keyboardOptions = keyboardOptions, textStyle = textStyle,
            cursorBrush = SolidColor(colors.primary),
            decorationBox = { field ->
                QuietBoxInputSurface {
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = QuietBoxControls.touch)
                            .padding(horizontal = QuietBoxControls.inset, vertical = QuietBoxControls.gap),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (value.isEmpty() && hint != label) Text(hint, Modifier.fillMaxWidth(), style = textStyle.copy(color = colors.onSurfaceVariant))
                        Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { field() }
                    }
                }
            }
        )
    }
}

@Composable
internal fun QuietBoxMessageInput(
    body: String,
    onBodyChange: (String) -> Unit,
    hint: String,
    accessibilityLabel: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography.bodyLarge.quietBoxInputDirection()
    BasicTextField(
        value = body,
        onValueChange = onBodyChange,
        modifier = modifier.semantics { contentDescription = accessibilityLabel },
        maxLines = 4,
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        textStyle = typography.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { field ->
            QuietBoxInputSurface {
                Box(
                    Modifier.fillMaxWidth().heightIn(min = QuietBoxControls.touch)
                        .padding(horizontal = QuietBoxControls.inset, vertical = QuietBoxControls.gap),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (body.isEmpty()) {
                        Text(hint, Modifier.fillMaxWidth(), color = colors.onSurfaceVariant, style = typography)
                    }
                    // Start follows each paragraph's direction within the entire editing width.
                    Box(Modifier.fillMaxWidth(), propagateMinConstraints = true) { field() }
                }
            }
        }
    )
}

@Composable
internal fun ReplyQuoteCard(excerpt: String, modifier: Modifier = Modifier, onJump: (() -> Unit)? = null, onRemove: (() -> Unit)? = null) {
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val content: @Composable () -> Unit = {
        Row(Modifier.padding(start = 12.dp, end = if (onRemove == null) 12.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(QuietBoxControls.gap)) {
            Icon(Icons.AutoMirrored.Filled.Reply, null, Modifier.size(18.dp), tint = colors.onSecondaryContainer)
            Column(Modifier.weight(1f, fill = false).padding(vertical = QuietBoxControls.gap)) {
                Text("Reply to message", style = MaterialTheme.typography.labelSmall)
                Text(excerpt, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Content))
            }
            if (onRemove != null) IconButton(onClick = onRemove) { Icon(Icons.Default.Close, "Remove reply quote") }
        }
    }
    if (onJump != null) Surface(onClick = onJump, modifier = modifier.heightIn(min = QuietBoxControls.touch),
        shape = shape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer, content = content)
    else Surface(modifier, shape = shape, color = colors.secondaryContainer, contentColor = colors.onSecondaryContainer, content = content)
}
