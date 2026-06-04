package com.example.api

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class CloudSong(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val lyrics: String = "",
    val audioUrl: String? = null,
    val category: String = "Popular"
)

@JsonClass(generateAdapter = true)
data class CloudComment(
    val id: Int? = null,
    val songId: String,
    val songTitle: String,
    val artist: String,
    val username: String,
    val content: String,
    val timestamp: Long,
    val avatarUrl: String? = null,
    val likes: Int = 0
)

@JsonClass(generateAdapter = true)
data class CloudStatsResponse(
    val totalPlayCount: Int,
    val totalListeningMinutes: Int,
    val favoriteCategory: String,
    val dailyProgress: List<Int>
)

@JsonClass(generateAdapter = true)
data class GenericResponse(
    val success: Boolean,
    val message: String? = null
)
