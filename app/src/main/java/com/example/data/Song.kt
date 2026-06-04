package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "songs")
data class Song(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val duration: Long,
    val lyrics: String = "",
    val isLocal: Boolean = false,
    val localFilePath: String? = null,
    val audioUrl: String? = null,
    val isFavorite: Boolean = false,
    val isCachedOffline: Boolean = false,
    val category: String = "Popular"
)
