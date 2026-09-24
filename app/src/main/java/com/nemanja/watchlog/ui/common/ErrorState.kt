package com.nemanja.watchlog.ui.common

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.ErrorKind
import com.nemanja.watchlog.ui.designsystem.WlEmptyState
import com.nemanja.watchlog.ui.theme.wl

@StringRes
fun ErrorKind.messageRes(): Int = when (this) {
    ErrorKind.NETWORK -> R.string.error_network
    ErrorKind.TIMEOUT -> R.string.error_timeout
    ErrorKind.RATE_LIMITED -> R.string.error_rate_limited
    ErrorKind.SERVER -> R.string.error_server
    ErrorKind.NOT_FOUND -> R.string.error_not_found
    ErrorKind.UNAUTHORIZED -> R.string.error_unauthorized
    ErrorKind.UNKNOWN -> R.string.error_unknown
}

/**
 * A calm explanation of what went wrong: the error color only touches the icon, and there is a retry
 * button when retrying can help (not for a missing movie or a bad access key).
 */
@Composable
fun ErrorState(kind: ErrorKind, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    val canRetry = onRetry != null && kind != ErrorKind.NOT_FOUND && kind != ErrorKind.UNAUTHORIZED
    WlEmptyState(
        icon = Icons.Outlined.ErrorOutline,
        iconTint = MaterialTheme.wl.error,
        title = stringResource(R.string.error_title),
        message = stringResource(kind.messageRes()),
        modifier = modifier,
        actionLabel = if (canRetry) stringResource(R.string.common_retry) else null,
        onAction = if (canRetry) onRetry else null,
        quietAction = true
    )
}
