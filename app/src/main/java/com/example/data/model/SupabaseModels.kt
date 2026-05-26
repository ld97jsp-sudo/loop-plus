package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class SupabaseCodeEntry(
    @Json(name = "id") val id: Long? = null,
    @Json(name = "code") val code: String,
    @Json(name = "host") val host: String,
    @Json(name = "username") val username: String,
    @Json(name = "password") val password: String,
    @Json(name = "created_at") val createdAt: String? = null
)

@JsonClass(generateAdapter = true)
data class SupabaseSessionEntry(
    @Json(name = "device_id") val deviceId: String,
    @Json(name = "code") val code: String,
    @Json(name = "last_active") val lastActive: String
)
