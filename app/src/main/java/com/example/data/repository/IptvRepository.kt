package com.example.data.repository

import android.content.Context
import android.provider.Settings
import android.util.Log
import com.example.data.local.IptvCodeEntity
import com.example.data.local.IptvFavoriteEntity
import com.example.data.local.LoopLiveDatabase
import com.example.data.model.*
import com.example.data.network.SupabaseService
import com.example.data.network.XtreamService
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.TimeUnit

class IptvRepository(private val context: Context) {

    private val db = LoopLiveDatabase.getDatabase(context)
    private val dao = db.loopLiveDao()

    private val sharedPrefs = context.getSharedPreferences("loop_live_prefs", Context.MODE_PRIVATE)

    private val deviceId: String by lazy {
        val savedId = sharedPrefs.getString("device_uuid", null)
        if (savedId != null) {
            savedId
        } else {
            val systemId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
            val newId = if (systemId.isNullOrBlank()) UUID.randomUUID().toString() else systemId
            sharedPrefs.edit().putString("device_uuid", newId).apply()
            newId
        }
    }

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(60, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .addInterceptor(HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.HEADERS
        })
        .build()

    private val supabaseRetrofit = Retrofit.Builder()
        .baseUrl("https://ddtlnbpzmxqpplnbpwtp.supabase.co/rest/v1/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val xtreamRetrofit = Retrofit.Builder()
        .baseUrl("http://localhost/") // Dynamic URLs will override this
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()

    private val supabaseService = supabaseRetrofit.create(SupabaseService::class.java)
    val xtreamService = xtreamRetrofit.create(XtreamService::class.java)

    private val apiKey = "sb_publishable_Mf7f_APYQokO_OCA7CsS1Q_Jfd4eDZp"
    private val authHeader = "Bearer $apiKey"

    init {
        // Initialize default code A1 locally so it's always ready immediately
        kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) {
            try {
                val existing = dao.getAllCodes().first()
                if (existing.isEmpty()) {
                    dao.insertCode(
                        IptvCodeEntity(
                            code = "A1",
                            host = "http://core.itsall.pro",
                            username = "Allgoodlotfi",
                            password = "hhDZSxCpeD"
                        )
                    )
                    // Also include preset A2 as fallback/example
                    dao.insertCode(
                        IptvCodeEntity(
                            code = "A2",
                            host = "http://iptv-premium-ott.com",
                            username = "SKHT48488",
                            password = "SLAM48499"
                        )
                    )
                }
            } catch (e: Exception) {
                Log.e("IptvRepository", "Error initializing local database presets", e)
            }
        }
    }

    // --- Room Dao exposed flows ---
    val localCodesFlow: Flow<List<IptvCodeEntity>> = dao.getAllCodes()
    val localFavoritesFlow: Flow<List<IptvFavoriteEntity>> = dao.getAllFavorites()

    // --- Active Connected Session management ---
    suspend fun saveActiveAccount(code: String, host: String, user: String, pass: String) {
        sharedPrefs.edit()
            .putString("active_code", code)
            .putString("active_host", host)
            .putString("active_username", user)
            .putString("active_password", pass)
            .apply()
    }

    fun getActiveAccount(): XtreamAccount? {
        val code = sharedPrefs.getString("active_code", null) ?: return null
        val host = sharedPrefs.getString("active_host", "") ?: ""
        val username = sharedPrefs.getString("active_username", "") ?: ""
        val password = sharedPrefs.getString("active_password", "") ?: ""
        return XtreamAccount(code, host, username, password)
    }

    fun logout() {
        sharedPrefs.edit()
            .remove("active_code")
            .remove("active_host")
            .remove("active_username")
            .remove("active_password")
            .apply()
        
        // Also fire off session deletion from Supabase
        kotlinx.coroutines.GlobalScope.launch(Dispatchers.IO) {
            try {
                supabaseService.deleteSession(apiKey, authHeader, "eq.$deviceId")
            } catch (e: Exception) {
                Log.e("IptvRepository", "Failed to clear online session", e)
            }
        }
    }

    // --- Supabase online codes sync ---
    suspend fun fetchOnlineCodes(): List<SupabaseCodeEntry> = withContext(Dispatchers.IO) {
        try {
            val response = supabaseService.getCodes(apiKey, authHeader)
            // Synchronize with local database
            for (code in response) {
                dao.insertCode(
                    IptvCodeEntity(
                        code = code.code,
                        host = code.host,
                        username = code.username,
                        password = code.password
                    )
                )
            }
            response
        } catch (e: Exception) {
            Log.e("IptvRepository", "Failed to fetch online codes from Supabase, returning local instead", e)
            // Table could be empty or doesn't exist yet, we fallback to local room caching
            val local = dao.getAllCodes().first()
            local.map {
                SupabaseCodeEntry(
                    id = null,
                    code = it.code,
                    host = it.host,
                    username = it.username,
                    password = it.password
                )
            }
        }
    }

    suspend fun addNewCode(code: String, host: String, username: String, password: String) = withContext(Dispatchers.IO) {
        val entry = IptvCodeEntity(code, host, username, password)
        // Store locally first
        dao.insertCode(entry)

        // Sync to Supabase
        try {
            val apiEntry = SupabaseCodeEntry(
                id = null,
                code = code,
                host = host,
                username = username,
                password = password
            )
            supabaseService.insertCode(apiKey, authHeader, apiEntry)
        } catch (e: Exception) {
            Log.e("IptvRepository", "Failed to sync added code to Supabase online", e)
        }
    }

    suspend fun updateCode(code: String, host: String, username: String, password: String) = withContext(Dispatchers.IO) {
        val entry = IptvCodeEntity(code, host, username, password)
        dao.insertCode(entry)

        try {
            val apiEntry = SupabaseCodeEntry(
                id = null,
                code = code,
                host = host,
                username = username,
                password = password
            )
            supabaseService.updateCode(apiKey, authHeader, "eq.$code", apiEntry)
        } catch (e: Exception) {
            Log.e("IptvRepository", "Failed to sync modified code to Supabase online", e)
        }
    }

    suspend fun deleteCode(code: String) = withContext(Dispatchers.IO) {
        dao.deleteCode(code)

        try {
            supabaseService.deleteCode(apiKey, authHeader, "eq.$code")
        } catch (e: Exception) {
            Log.e("IptvRepository", "Failed to sync deleted code to Supabase online", e)
        }
    }

    // --- Online session and active users count calculation ---
    suspend fun pingSession(code: String) = withContext(Dispatchers.IO) {
        try {
            val nowStr = DateTimeFormatter.ISO_INSTANT.format(Instant.now())
            val session = SupabaseSessionEntry(
                deviceId = deviceId,
                code = code,
                lastActive = nowStr
            )
            // Try Standard Upsert
            supabaseService.upsertSession(apiKey, authHeader, session)
        } catch (e: Exception) {
            Log.e("IptvRepository", "Failed standard upsertSession, executing delete-then-post fallback", e)
            try {
                // Delete existing session then insert
                supabaseService.deleteSession(apiKey, authHeader, "eq.$deviceId")
                val nowStr = DateTimeFormatter.ISO_INSTANT.format(Instant.now())
                val session = SupabaseSessionEntry(
                    deviceId = deviceId,
                    code = code,
                    lastActive = nowStr
                )
                supabaseService.upsertSession(apiKey, authHeader, session)
            } catch (e2: Exception) {
                Log.e("IptvRepository", "Session ping failed entirely", e2)
            }
        }
    }

    suspend fun getActiveUserCount(): Int = withContext(Dispatchers.IO) {
        try {
            val sessions = supabaseService.getSessions(apiKey, authHeader)
            val fiveMinutesAgo = Instant.now().minus(5, ChronoUnit.MINUTES)
            
            var count = 0
            for (sess in sessions) {
                try {
                    val activeTime = Instant.parse(sess.lastActive)
                    if (activeTime.isAfter(fiveMinutesAgo)) {
                        count++
                    }
                } catch (e: Exception) {
                    // String timestamp fallback, include it as active anyway
                    count++
                }
            }
            // Ensure at least 1 (the current user) is returned to keep it realistic
            if (count == 0) 1 else count
        } catch (e: Exception) {
            Log.e("IptvRepository", "Failed to query active connected sessions online", e)
            1 // Default back to 1 user if Supabase table is absent/blocked
        }
    }

    // --- Favorites handler ---
    suspend fun addFavorite(type: String, streamId: String, name: String, icon: String, categoryId: String) {
        dao.insertFavorite(
            IptvFavoriteEntity(
                id = "${type}_${streamId}",
                type = type,
                streamId = streamId,
                name = name,
                icon = icon,
                categoryId = categoryId
            )
        )
    }

    suspend fun removeFavorite(type: String, streamId: String) {
        dao.deleteFavoriteById("${type}_${streamId}")
    }

    suspend fun isFavorite(type: String, streamId: String): Boolean {
        val favs = dao.getAllFavorites().first()
        return favs.any { it.id == "${type}_${streamId}" }
    }
}

data class XtreamAccount(
    val code: String,
    val host: String,
    val user: String,
    val pass: String
)
