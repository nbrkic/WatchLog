package com.nemanja.watchlog.ui.designsystem

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.theme.WlDimens
import com.nemanja.watchlog.ui.theme.WlShapes
import com.nemanja.watchlog.ui.theme.wl

/**
 * The top of every screen. Tab screens get a large title; screens reached from another one get a back
 * button on a subtle dark surface and a smaller title. No divider, no elevation: the title just sits on the
 * background.
 */
@Composable
fun WlTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .heightIn(min = 64.dp)
            .padding(horizontal = WlDimens.screenPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (onBack != null) {
            WlIconButton(
                icon = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = stringResource(R.string.common_back),
                onClick = onBack,
                tint = MaterialTheme.wl.textPrimary,
                filled = true
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = title,
            style = if (onBack != null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.wl.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        actions()
    }
}

/** Equal-width text tabs with one thin light-blue indicator that slides to the selected tab. */
@Composable
fun WlTabRow(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val c = MaterialTheme.wl
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val tabWidth = maxWidth / labels.size
        val indicatorWidth = 36.dp
        val indicatorOffset by androidx.compose.animation.core.animateDpAsState(
            targetValue = tabWidth * selectedIndex + (tabWidth - indicatorWidth) / 2,
            animationSpec = tween(220),
            label = "tabIndicator"
        )
        Column {
            Row(modifier = Modifier.fillMaxWidth()) {
                labels.forEachIndexed { index, label ->
                    val selected = index == selectedIndex
                    val color by animateColorAsState(if (selected) c.textPrimary else c.textMuted, tween(180), label = "tabText")
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = WlDimens.touchTarget)
                            .semantics { this.selected = selected }
                            .clickable(role = Role.Tab) { onSelect(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge,
                            color = color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().height(2.dp)) {
                HorizontalDivider(color = c.border, modifier = Modifier.align(Alignment.BottomCenter))
                Box(
                    modifier = Modifier
                        .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                        .width(indicatorWidth)
                        .height(2.dp)
                        .clip(RoundedCornerShape(1.dp))
                        .background(c.primary)
                )
            }
        }
    }
}

/** A dark elevated menu; every dropdown in the app goes through this and [WlMenuItem]. */
@Composable
fun WlDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        shape = WlShapes.card,
        containerColor = MaterialTheme.wl.surface3,
        tonalElevation = 0.dp,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, MaterialTheme.wl.borderStrong),
        content = content
    )
}

/** A menu row; the selected one gets a light-blue tint and a check. */
@Composable
fun WlMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean = false,
    leadingIcon: ImageVector? = null,
    destructive: Boolean = false
) {
    val c = MaterialTheme.wl
    val content = when {
        destructive -> c.error
        selected -> c.primary
        else -> c.textPrimary
    }
    DropdownMenuItem(
        text = { Text(text, style = MaterialTheme.typography.bodyLarge, color = content) },
        onClick = onClick,
        modifier = modifier.background(if (selected) c.primaryContainer.copy(alpha = 0.55f) else Color.Transparent),
        leadingIcon = leadingIcon?.let { icon -> { Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(20.dp)) } },
        trailingIcon = if (selected) {
            { Icon(Icons.Outlined.Check, contentDescription = null, tint = c.primary, modifier = Modifier.size(18.dp)) }
        } else null,
        colors = MenuDefaults.itemColors(textColor = content)
    )
}

/** The compact button that opens a menu ("Genre v"); light blue while a value is chosen. */
@Composable
fun WlDropdownButton(
    label: String,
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
        Row(
            modifier = Modifier.padding(start = 12.dp, end = 8.dp, top = 7.dp, bottom = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (active) c.primary else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 120.dp)
            )
            Icon(
                Icons.Outlined.ExpandMore,
                contentDescription = null,
                tint = if (active) c.primary else c.textMuted,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * The bottom sheet used for filters and for logging a watch: dark elevated surface, 24dp top corners, a quiet
 * drag handle, and an optional action row that stays put while the content scrolls.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WlBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.wl
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = WlShapes.sheet,
        containerColor = c.surface2,
        contentColor = c.textPrimary,
        tonalElevation = 0.dp,
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(36.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(c.borderStrong)
            )
        }
    ) {
        Column {
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 16.dp),
                content = content
            )
            if (actions != null) {
                HorizontalDivider(color = c.border)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End,
                    content = actions
                )
            }
        }
    }
}

/** Every dialog: surface 2, 20dp corners, a subtle border, white title, muted body, actions at the bottom right. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WlDialog(
    onDismissRequest: () -> Unit,
    title: String,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val c = MaterialTheme.wl
    BasicAlertDialog(onDismissRequest = onDismissRequest, modifier = modifier) {
        Surface(
            shape = WlShapes.dialog,
            color = c.surface2,
            border = BorderStroke(1.dp, c.borderStrong)
        ) {
            Column(modifier = Modifier.padding(start = 24.dp, end = 16.dp, top = 24.dp, bottom = 12.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = c.textPrimary,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Column(modifier = Modifier.padding(end = 8.dp), content = content)
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    dismissButton?.invoke()
                    confirmButton()
                }
            }
        }
    }
}

/** Compact notification: dark surface, subtle border, small accent icon. */
@Composable
fun WlSnackbarHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Info
) {
    val c = MaterialTheme.wl
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        Surface(
            modifier = Modifier.padding(horizontal = WlDimens.screenPadding, vertical = 8.dp),
            shape = WlShapes.card,
            color = c.surface3,
            border = BorderStroke(1.dp, c.borderStrong),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(icon, contentDescription = null, tint = c.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                data.visuals.actionLabel?.let { label ->
                    WlTextButton(onClick = { data.performAction() }) { Text(label) }
                }
            }
        }
    }
}

/** A titled section of content on a subtle elevated surface (statistics blocks, personal watches, collections). */
@Composable
fun WlCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    shape: androidx.compose.ui.graphics.Shape = WlShapes.largeCard,
    color: Color = MaterialTheme.wl.surface1,
    content: @Composable () -> Unit
) {
    val border = BorderStroke(1.dp, MaterialTheme.wl.border)
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, shape = shape, color = color, border = border, content = content)
    } else {
        Surface(modifier = modifier, shape = shape, color = color, border = border, content = content)
    }
}
