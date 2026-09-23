package com.nemanja.watchlog.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class VideosResponseDto(
    val results: List<VideoDto> = emptyList()
)

@Serializable
data class VideoDto(
    val id: String,
    val key: String,
    val name: String,
    val site: String,
    val type: String,
    val official: Boolean = false
)
