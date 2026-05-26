package com.example.data.network

import com.example.data.model.SupabaseCodeEntry
import com.example.data.model.SupabaseSessionEntry
import retrofit2.http.*

interface SupabaseService {
    @GET("iptv_codes")
    suspend fun getCodes(
        @Header("apikey") apiKey: String,
        @Header("Authorization") auth: String
    ): List<SupabaseCodeEntry>

    @POST("iptv_codes")
    suspend fun insertCode(
        @Header("apikey") apiKey: String,
        @Header("Authorization") auth: String,
        @Body code: SupabaseCodeEntry
    ): List<SupabaseCodeEntry>

    @PATCH("iptv_codes")
    suspend fun updateCode(
        @Header("apikey") apiKey: String,
        @Header("Authorization") auth: String,
        @Query("code") query: String, // e.g., "eq.A1"
        @Body code: SupabaseCodeEntry
    ): List<SupabaseCodeEntry>

    @DELETE("iptv_codes")
    suspend fun deleteCode(
        @Header("apikey") apiKey: String,
        @Header("Authorization") auth: String,
        @Query("code") query: String // e.g., "eq.A1"
    )

    @GET("device_sessions")
    suspend fun getSessions(
        @Header("apikey") apiKey: String,
        @Header("Authorization") auth: String
    ): List<SupabaseSessionEntry>

    @POST("device_sessions")
    @Headers("Prefer: resolution=merge-duplicates")
    suspend fun upsertSession(
        @Header("apikey") apiKey: String,
        @Header("Authorization") auth: String,
        @Body session: SupabaseSessionEntry
    ): List<SupabaseSessionEntry>

    @DELETE("device_sessions")
    suspend fun deleteSession(
        @Header("apikey") apiKey: String,
        @Header("Authorization") auth: String,
        @Query("device_id") query: String // e.g., "eq.some_device_id"
    )
}
