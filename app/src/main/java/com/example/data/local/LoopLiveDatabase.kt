package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [IptvCodeEntity::class, IptvFavoriteEntity::class], version = 1, exportSchema = false)
abstract class LoopLiveDatabase : RoomDatabase() {
    abstract fun loopLiveDao(): LoopLiveDao

    companion object {
        @Volatile
        private var INSTANCE: LoopLiveDatabase? = null

        fun getDatabase(context: Context): LoopLiveDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    LoopLiveDatabase::class.java,
                    "loop_live_database"
                )
                .fallbackToDestructiveMigration()
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
