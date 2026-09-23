package com.nemanja.watchlog.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.domain.model.ErrorKind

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

/** A plain-language explanation of what went wrong and, when there is something to retry, a button for it. */
@Composable
fun ErrorState(kind: ErrorKind, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Column(
        modifier = modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(kind.messageRes()),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        // Retrying a missing movie or a bad access key can't help, so those don't offer it.
        if (onRetry != null && kind != ErrorKind.NOT_FOUND && kind != ErrorKind.UNAUTHORIZED) {
            TextButton(onClick = onRetry) { Text(stringResource(R.string.common_retry)) }
        }
    }
}
