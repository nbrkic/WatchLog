package com.nemanja.watchlog.domain.model

data class WatchedEntry(
    val id: Long,
    val movie: Movie,
    val watchedAt: Long,
    val notes: String?,
    val rating: Int?,
    val review: String?
)
