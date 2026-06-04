package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "comments")
data class Comment(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val songId: String,
    val songTitle: String,
    val artist: String,
    val username: String,
    val content: String,
    val timestamp: Long,
    val avatarUrl: String? = null,
    val likes: Int = 0
)
