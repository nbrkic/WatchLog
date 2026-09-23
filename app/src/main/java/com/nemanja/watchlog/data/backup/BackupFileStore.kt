package com.nemanja.watchlog.data.backup

import android.content.Context
import android.net.Uri
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

/** Reads/writes backup text through the Storage Access Framework URIs the user picked. */
@Singleton
class BackupFileStore @Inject constructor(
    @ApplicationContext private val context: Context
) {
    suspend fun write(uri: Uri, text: String) = withContext(Dispatchers.IO) {
        // "wt" truncates: overwriting an existing, longer file must not leave old bytes at the end.
        val stream = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("Could not open the file for writing")
        stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }
    }

    suspend fun read(uri: Uri): String = withContext(Dispatchers.IO) {
        val stream = context.contentResolver.openInputStream(uri) ?: throw IOException("Could not open the file for reading")
        stream.use { String(it.readBytes(), Charsets.UTF_8) }
    }
}
