package com.example.data.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class XtreamCategory(
    @Json(name = "category_id") val categoryId: String,
    @Json(name = "category_name") val categoryName: String,
    @Json(name = "parent_id") val parentId: Int = 0
)

@JsonClass(generateAdapter = true)
data class XtreamStream(
    @Json(name = "num") val num: Int? = null,
    @Json(name = "name") val name: String?,
    @Json(name = "stream_id") val streamId: Any?,
    @Json(name = "stream_icon") val streamIcon: String? = null,
    @Json(name = "category_id") val categoryId: String?,
    @Json(name = "container_extension") val containerExtension: String? = null,
    @Json(name = "direct_source") val directSource: String? = null
) {
    fun getSafeStreamId(): Int {
        return when (val id = streamId) {
            is Number -> id.toInt()
            is String -> id.toIntOrNull() ?: 0
            else -> 0
        }
    }
}

@JsonClass(generateAdapter = true)
data class XtreamSeries(
    @Json(name = "num") val num: Int? = null,
    @Json(name = "name") val name: String?,
    @Json(name = "series_id") val seriesId: Any?,
    @Json(name = "cover") val cover: String? = null,
    @Json(name = "category_id") val categoryId: String?,
    @Json(name = "rating") val rating: Any? = null
) {
    fun getSafeSeriesId(): Int {
        return when (val id = seriesId) {
            is Number -> id.toInt()
            is String -> id.toIntOrNull() ?: 0
            else -> 0
        }
    }
}

@JsonClass(generateAdapter = true)
data class XtreamLoginResponse(
    @Json(name = "user_info") val userInfo: XtreamUserInfo? = null,
    @Json(name = "server_info") val serverInfo: XtreamServerInfo? = null
)

@JsonClass(generateAdapter = true)
data class XtreamUserInfo(
    @Json(name = "status") val status: String? = null,
    @Json(name = "exp_date") val expDate: String? = null,
    @Json(name = "max_connections") val maxConnections: String? = null,
    @Json(name = "active_cons") val activeCons: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamServerInfo(
    @Json(name = "url") val url: String? = null,
    @Json(name = "port") val port: String? = null
)

@JsonClass(generateAdapter = true)
data class XtreamSeriesInfoResponse(
    @Json(name = "seasons") val seasons: List<XtreamSeason>? = null,
    @Json(name = "episodes") val episodes: Map<String, List<XtreamEpisode>>? = null
)

@JsonClass(generateAdapter = true)
data class XtreamSeason(
    @Json(name = "air_date") val airDate: String? = null,
    @Json(name = "name") val name: String? = null,
    @Json(name = "season_number") val seasonNumber: Int? = null
)

@JsonClass(generateAdapter = true)
data class XtreamEpisode(
    @Json(name = "id") val id: String?,
    @Json(name = "episode_num") val episodeNum: Any?,
    @Json(name = "title") val title: String?,
    @Json(name = "container_extension") val containerExtension: String? = null,
    @Json(name = "info") val info: XtreamEpisodeInfo? = null
) {
    fun getSafeEpisodeNum(): Int {
        return when (val num = episodeNum) {
            is Number -> num.toInt()
            is String -> num.toIntOrNull() ?: 1
            else -> 1
        }
    }
}

@JsonClass(generateAdapter = true)
data class XtreamEpisodeInfo(
    @Json(name = "duration") val duration: String? = null,
    @Json(name = "rating") val rating: Any? = null
)
