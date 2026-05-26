package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "iptv_codes")
data class IptvCodeEntity(
    @PrimaryKey val code: String,
    val host: String,
    val username: String,
    val password: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "iptv_favorites")
data class IptvFavoriteEntity(
    @PrimaryKey val id: String, // format: "${type}_${streamId}"
    val type: String, // "live", "movie", "series"
    val streamId: String,
    val name: String,
    val icon: String,
    val categoryId: String,
    val timestamp: Long = System.currentTimeMillis()
)
