package com.nemanja.watchlog.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke as Stroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl

/**
 * The one text input of the app: dark surface, subtle border that turns light blue on focus, muted
 * icons that brighten with it. Every field (search, review, notes, names, year) goes through this.
 */
@Composable
fun WlTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    leadingIcon: ImageVector? = null,
    trailing: (@Composable () -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    enabled: Boolean = true
) {
    val c = MaterialTheme.wl
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        enabled = enabled,
        singleLine = singleLine,
        minLines = if (singleLine) 1 else minLines,
        textStyle = MaterialTheme.typography.bodyLarge,
        placeholder = placeholder?.let { text -> { Text(text, style = MaterialTheme.typography.bodyLarge, maxLines = 1) } },
        leadingIcon = leadingIcon?.let { icon -> { Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp)) } },
        trailingIcon = trailing,
        keyboardOptions = keyboardOptions,
        shape = WlShapes.input,
        colors = OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.textPrimary,
            unfocusedTextColor = c.textPrimary,
            disabledTextColor = c.textDisabled,
            focusedContainerColor = c.surface1,
            unfocusedContainerColor = c.surface1,
            disabledContainerColor = c.surface1,
            focusedBorderColor = c.primary,
            unfocusedBorderColor = c.borderStrong,
            disabledBorderColor = c.border,
            cursorColor = c.primary,
            focusedPlaceholderColor = c.textMuted,
            unfocusedPlaceholderColor = c.textMuted,
            focusedLeadingIconColor = c.primary,
            unfocusedLeadingIconColor = c.textMuted,
            focusedTrailingIconColor = c.textSecondary,
            unfocusedTrailingIconColor = c.textMuted
        )
    )
}

/**
 * Search field with a leading magnifier. Once there is text it shows a clear button; while it is empty,
 * [trailingWhenEmpty] (e.g. a filter button) sits at the far right instead.
 */
@Composable
fun WlSearchField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    trailingWhenEmpty: (@Composable () -> Unit)? = null
) {
    WlTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        placeholder = placeholder,
        leadingIcon = Icons.Outlined.Search,
        singleLine = true,
        trailing = if (value.isNotEmpty()) {
            {
                WlIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.common_clear),
                    onClick = { onValueChange("") },
                    iconSize = 18
                )
            }
        } else trailingWhenEmpty
    )
}

/** A short label above a field; the label stays visible while typing, unlike a floating one. */
@Composable
fun WlFieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.wl.textMuted,
        modifier = modifier.padding(bottom = 6.dp)
    )
}

@Composable
fun WlSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.wl
    Slider(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        valueRange = valueRange,
        steps = steps,
        colors = SliderDefaults.colors(
            thumbColor = c.primary,
            activeTrackColor = c.primary,
            inactiveTrackColor = c.borderStrong,
            activeTickColor = c.onPrimary.copy(alpha = 0.5f),
            inactiveTickColor = c.textMuted.copy(alpha = 0.5f)
        )
    )
}

/** A compact single-choice control (System / Light / Dark) that replaces a stack of radio buttons. */
@Composable
fun <T> WlSegmented(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.wl
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = WlShapes.card,
        color = c.surface1,
        border = BorderStroke(1.dp, c.border)
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            options.forEach { (value, label) ->
                val isSelected = value == selected
                val background by animateColorAsState(if (isSelected) c.primaryContainer else androidx.compose.ui.graphics.Color.Transparent, tween(180), label = "segmentBg")
                val text by animateColorAsState(if (isSelected) c.primary else c.textSecondary, tween(180), label = "segmentText")
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(WlShapes.control)
                        .background(background)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(value) }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        color = text,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}
