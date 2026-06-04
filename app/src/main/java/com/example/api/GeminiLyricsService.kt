package com.example.api

import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Query

interface GeminiLyricsService {
    @POST("v1beta/models/gemini-3.5-flash:generateContent")
    suspend fun generateLyrics(
        @Query("key") apiKey: String,
        @Body request: GenerateContentRequest
    ): GenerateContentResponse
}
