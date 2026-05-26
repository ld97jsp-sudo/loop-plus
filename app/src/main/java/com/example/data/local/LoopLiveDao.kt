package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LoopLiveDao {
    @Query("SELECT * FROM iptv_codes ORDER BY createdAt DESC")
    fun getAllCodes(): Flow<List<IptvCodeEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCode(code: IptvCodeEntity)

    @Query("DELETE FROM iptv_codes WHERE code = :code")
    suspend fun deleteCode(code: String)

    @Query("SELECT * FROM iptv_favorites ORDER BY timestamp DESC")
    fun getAllFavorites(): Flow<List<IptvFavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFavorite(favorite: IptvFavoriteEntity)

    @Query("DELETE FROM iptv_favorites WHERE id = :id")
    suspend fun deleteFavoriteById(id: String)
}
