package com.nemanja.watchlog.ui.watched

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nemanja.watchlog.domain.model.WatchedEntry

@Composable
fun EditWatchEntryDialog(
    entry: WatchedEntry,
    onDismiss: () -> Unit,
    onSave: (rating: Int?, review: String?) -> Unit,
    onDelete: () -> Unit
) {
    var rating by remember { mutableStateOf(entry.rating ?: 0) }
    var reviewText by remember { mutableStateOf(entry.review.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(entry.movie.title) },
        text = {
            Column {
                Text(if (rating > 0) "Tvoja ocena: $rating/10" else "Bez ocene")
                Slider(
                    value = rating.toFloat(),
                    onValueChange = { rating = it.toInt() },
                    valueRange = 0f..10f,
                    steps = 9
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = reviewText,
                    onValueChange = { reviewText = it },
                    label = { Text("Recenzija (opciono)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(rating.takeIf { it > 0 }, reviewText.ifBlank { null }) }) {
                Text("Sačuvaj")
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) {
                    Text("Obriši unos", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDismiss) { Text("Otkaži") }
            }
        }
    )
}
