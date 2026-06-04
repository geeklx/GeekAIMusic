package com.example.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface CloudflareSyncService {
    @GET("api/songs")
    suspend fun getSongs(): List<CloudSong>

    @POST("api/songs")
    suspend fun syncSongs(@Body songs: List<CloudSong>): GenericResponse

    @GET("api/comments")
    suspend fun getComments(): List<CloudComment>

    @POST("api/comments")
    suspend fun postComment(@Body comment: CloudComment): GenericResponse

    @GET("api/stats")
    suspend fun getStats(): CloudStatsResponse
}
