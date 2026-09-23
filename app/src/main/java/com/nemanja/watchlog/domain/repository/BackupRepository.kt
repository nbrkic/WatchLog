package com.nemanja.watchlog.domain.repository

import com.nemanja.watchlog.domain.model.BackupSummary

interface BackupRepository {
    /** All personal data (never TMDB catalog data beyond the minimal movie cache) as a JSON document. */
    suspend fun exportJson(): String

    /** Validates a backup and reports what it contains without touching any local data. */
    suspend fun inspect(json: String): Result<BackupSummary>

    /** Replaces ALL current personal data with the backup's contents, atomically (all or nothing). */
    suspend fun restore(json: String): Result<BackupSummary>

    /** Deletes all personal data and the movie cache. Settings are kept. */
    suspend fun clearAll()
}
