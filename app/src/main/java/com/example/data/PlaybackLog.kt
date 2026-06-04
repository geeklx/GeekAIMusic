package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playback_logs")
data class PlaybackLog(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val songId: String,
    val playCount: Int,
    val lastPlayed: Long
)
