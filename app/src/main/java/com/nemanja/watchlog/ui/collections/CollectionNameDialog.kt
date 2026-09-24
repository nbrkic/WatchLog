package com.nemanja.watchlog.ui.collections

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.R
import com.nemanja.watchlog.ui.designsystem.WlButton
import com.nemanja.watchlog.ui.designsystem.WlDialog
import com.nemanja.watchlog.ui.designsystem.WlFieldLabel
import com.nemanja.watchlog.ui.designsystem.WlTextButton
import com.nemanja.watchlog.ui.designsystem.WlTextField
import com.nemanja.watchlog.ui.theme.wl

/** Used both to create a new collection and to rename an existing one. */
@Composable
fun CollectionNameDialog(
    title: String,
    initialName: String = "",
    initialDescription: String = "",
    onConfirm: (name: String, description: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(initialName) }
    var description by remember { mutableStateOf(initialDescription) }

    WlDialog(
        onDismissRequest = onDismiss,
        title = title,
        confirmButton = {
            WlButton(
                onClick = { onConfirm(name, description.ifBlank { null }) },
                enabled = name.isNotBlank()
            ) { Text(stringResource(R.string.common_save)) }
        },
        dismissButton = {
            WlTextButton(onClick = onDismiss, color = MaterialTheme.wl.textSecondary) { Text(stringResource(R.string.common_cancel)) }
        }
    ) {
        WlFieldLabel(stringResource(R.string.collections_name_label))
        WlTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Spacer(modifier = Modifier.height(16.dp))
        WlFieldLabel(stringResource(R.string.collections_description_label))
        WlTextField(
            value = description,
            onValueChange = { description = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2
        )
    }
}
