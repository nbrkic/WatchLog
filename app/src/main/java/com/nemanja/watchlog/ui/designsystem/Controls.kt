package com.nemanja.watchlog.ui.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl

private val ButtonPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)

/** The one filled action of a screen or sheet. */
@Composable
fun WlButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = WlDimens.touchTarget),
        enabled = enabled,
        shape = WlShapes.input,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.wl.primary,
            contentColor = MaterialTheme.wl.onPrimary,
            disabledContainerColor = MaterialTheme.wl.surface3,
            disabledContentColor = MaterialTheme.wl.textDisabled
        ),
        contentPadding = ButtonPadding,
        content = content
    )
}

/** A quiet highlighted action: primary container with light-blue content, instead of a bright fill. */
@Composable
fun WlTonalButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = WlDimens.touchTarget),
        enabled = enabled,
        shape = WlShapes.input,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.wl.primaryContainer,
            contentColor = MaterialTheme.wl.primary,
            disabledContainerColor = MaterialTheme.wl.surface3,
            disabledContentColor = MaterialTheme.wl.textDisabled
        ),
        contentPadding = ButtonPadding,
        content = content
    )
}

@Composable
fun WlOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = WlDimens.touchTarget),
        enabled = enabled,
        shape = WlShapes.input,
        border = BorderStroke(1.dp, MaterialTheme.wl.borderStrong),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.wl.textPrimary,
            disabledContentColor = MaterialTheme.wl.textDisabled
        ),
        contentPadding = ButtonPadding,
        content = content
    )
}

/** A text action; defaults to the accent, pass [color] for muted or destructive ones. */
@Composable
fun WlTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = MaterialTheme.wl.primary,
    content: @Composable RowScope.() -> Unit
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = WlDimens.touchTarget),
        enabled = enabled,
        shape = WlShapes.input,
        colors = ButtonDefaults.textButtonColors(contentColor = color, disabledContentColor = MaterialTheme.wl.textDisabled),
        content = content
    )
}

/** A 44dp icon target; [filled] gives it the subtle dark surface used for back buttons and toolbar actions. */
@Composable
fun WlIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.wl.textSecondary,
    enabled: Boolean = true,
    filled: Boolean = false,
    iconSize: Int = 22
) {
    Box(
        modifier = modifier
            .size(WlDimens.touchTarget)
            .clip(WlShapes.input)
            .then(
                if (filled) Modifier.background(MaterialTheme.wl.surface2).border(1.dp, MaterialTheme.wl.border, WlShapes.input)
                else Modifier
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(iconSize.dp))
    }
}

@Composable
fun WlFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.wl
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1) },
        modifier = modifier,
        shape = WlShapes.control,
        colors = FilterChipDefaults.filterChipColors(
            containerColor = colors.surface2,
            labelColor = colors.textSecondary,
            selectedContainerColor = colors.primaryContainer,
            selectedLabelColor = colors.primary
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = colors.border,
            selectedBorderColor = colors.primary.copy(alpha = 0.35f)
        )
    )
}

/** Read-only information (favorite genres, people): shaped like a chip but clearly not a control. */
@Composable
fun WlInfoChip(label: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = WlShapes.control,
        color = MaterialTheme.wl.surface2,
        border = BorderStroke(1.dp, MaterialTheme.wl.border)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.wl.textSecondary,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

@Composable
fun WlFab(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        modifier = modifier,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
        containerColor = MaterialTheme.wl.primary,
        contentColor = MaterialTheme.wl.onPrimary,
        elevation = FloatingActionButtonDefaults.elevation(3.dp, 3.dp, 2.dp, 3.dp)
    ) {
        Icon(icon, contentDescription = contentDescription)
    }
}

/** A compact tool button next to the content it acts on (e.g. "Filters (2)"); light blue while it has an effect. */
@Composable
fun WlActionChip(
    label: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.wl
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 36.dp),
        shape = WlShapes.control,
        color = if (active) c.primaryContainer else c.surface2,
        border = BorderStroke(1.dp, if (active) c.primary.copy(alpha = 0.35f) else c.border)
    ) {
        androidx.compose.foundation.layout.Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = if (active) c.primary else c.textSecondary, modifier = Modifier.size(16.dp))
            androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = if (active) c.primary else c.textSecondary, maxLines = 1)
        }
    }
}
