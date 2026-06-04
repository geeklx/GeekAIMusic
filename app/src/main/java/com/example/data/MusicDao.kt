package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MusicDao {
    @Query("SELECT * FROM songs")
    fun getAllSongs(): Flow<List<Song>>

    @Query("SELECT * FROM songs WHERE id = :id")
    suspend fun getSongById(id: String): Song?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSongs(songs: List<Song>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSong(song: Song)

    @Update
    suspend fun updateSong(song: Song)

    @Query("SELECT * FROM comments ORDER BY timestamp DESC")
    fun getAllComments(): Flow<List<Comment>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertComment(comment: Comment)

    @Query("SELECT * FROM playback_logs")
    fun getAllPlaybackLogs(): Flow<List<PlaybackLog>>

    @Query("SELECT * FROM playback_logs WHERE songId = :songId")
    suspend fun getLogForSong(songId: String): PlaybackLog?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaybackLog(log: PlaybackLog)

    @Update
    suspend fun updatePlaybackLog(log: PlaybackLog)
}
