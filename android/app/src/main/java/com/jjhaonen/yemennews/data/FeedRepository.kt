package com.jjhaonen.yemennews.data

import android.content.Context
import android.util.Log
import com.jjhaonen.yemennews.BuildConfig
import com.jjhaonen.yemennews.domain.Article
import com.jjhaonen.yemennews.domain.RegionStat
import com.jjhaonen.yemennews.domain.RelatedSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit

@Serializable
data class FeedDto(
    @SerialName("updated_at") val updatedAt: String = "",
    @SerialName("region_stats_24h") val stats: Map<String, Int> = emptyMap(),
    val articles: List<ArticleDto> = emptyList(),
)

@Serializable
data class ArticleDto(
    val id: String,
    val title: String,
    val summary: String = "",
    val source: String = "",
    val url: String,
    val image: String = "",
    @SerialName("published_at") val publishedAt: String,
    @SerialName("region_id") val regionId: String = "",
    @SerialName("region_name") val regionName: String = "",
    val category: String = "",
    val urgency: String = "normal",
    @SerialName("related_sources") val related: List<RelatedSource> = emptyList(),
)

@Serializable
data class Update(val versionCode: Int = 0, val versionName: String = "", val apkUrl: String = "")

private val json = Json { ignoreUnknownKeys = true }

private fun parseTime(value: String): Long = runCatching {
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .parse(value)!!.time
}.getOrDefault(0L)

private fun ArticleDto.toEntity() = ArticleEntity(
    id, title, summary, source, url, image, parseTime(publishedAt), regionId, regionName,
    category, urgency == "breaking", json.encodeToString(related),
)

private fun related(value: String): List<RelatedSource> =
    runCatching { json.decodeFromString<List<RelatedSource>>(value) }.getOrDefault(emptyList())

private fun ArticleEntity.toDomain() = Article(
    id, title, summary, source, url, image, publishedAt, regionId, regionName, category, breaking,
    related(relatedJson),
)

private fun FavoriteEntity.toDomain() = Article(
    id, title, summary, source, url, image, publishedAt, regionId, regionName, category, breaking,
    related(relatedJson),
)

private fun Article.toFavorite() = FavoriteEntity(
    id, title, summary, source, url, image, publishedAt, regionId, regionName, category, breaking,
    json.encodeToString(related), System.currentTimeMillis(),
)

class FeedRepository(context: Context, database: AppDatabase, private val onChanged: suspend () -> Unit = {}) {
    private val dao = database.feedDao()
    private val prefs = context.getSharedPreferences("feed", Context.MODE_PRIVATE)
    private val client = OkHttpClient.Builder().callTimeout(30, TimeUnit.SECONDS).build()

    val articles: Flow<List<Article>> = dao.articles().map { list -> list.map { it.toDomain() } }
    val stats: Flow<List<RegionStat>> = dao.stats().map { list -> list.map { RegionStat(it.regionId, it.count) } }

    val favorites: Flow<List<Article>> = dao.favorites().map { list -> list.map { it.toDomain() } }

    suspend fun setFavorite(article: Article, saved: Boolean) = withContext(Dispatchers.IO) {
        if (saved) dao.addFavorite(article.toFavorite()) else dao.removeFavorite(article.id)
    }

    /** The published release, only if it is newer and hosted in this project's releases. */
    suspend fun newerVersion(): Update? = withContext(Dispatchers.IO) {
        runCatching {
            val url = BuildConfig.FEED_URL.replace("feed.json", "version.json")
            client.newCall(Request.Builder().url(url).build()).execute().use {
                json.decodeFromString<Update>(it.body!!.string())
            }
        }.getOrNull()?.takeIf {
            it.versionCode > BuildConfig.VERSION_CODE &&
                it.apkUrl.startsWith("https://github.com/jjhaonen-ux/yemen-redsea-news/releases/")
        }
    }

    /** A minimal copy from a push message; the next sync replaces it with the full one. */
    suspend fun addFromAlert(data: Map<String, String>) = withContext(Dispatchers.IO) {
        val id = data["id"].orEmpty()
        if (dao.count(id) == 0) {
            val region = data["region_id"].orEmpty()
            dao.upsert(
                listOf(
                    ArticleEntity(
                        id, data["title"].orEmpty(), "", data["source"].orEmpty(), data["url"].orEmpty(), "",
                        parseTime(data["published_at"].orEmpty()).takeIf { it > 0 } ?: System.currentTimeMillis(),
                        region, data["region_name"].orEmpty(), "", true, "[]",
                    ),
                ),
            )
            prefs.edit().remove("etag").apply()
            onChanged()
        }
    }

    val lastSync: Long get() = prefs.getLong("last_sync", 0L)

    /** Downloads feed.json only when it changed (ETag). Returns false when offline or on a bad reply. */
    suspend fun refresh(): Boolean = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(BuildConfig.FEED_URL).apply {
            prefs.getString("etag", null)?.let { header("If-None-Match", it) }
        }.build()
        try {
            client.newCall(request).execute().use { response ->
                if (response.code != 304) {
                    if (!response.isSuccessful) return@withContext false
                    val feed = json.decodeFromString<FeedDto>(response.body!!.string())
                    dao.save(
                        feed.articles.map { it.toEntity() },
                        feed.stats.map { RegionStatEntity(it.key, it.value) },
                    )
                    prefs.edit().putString("etag", response.header("ETag")).apply()
                    onChanged()
                }
                prefs.edit().putLong("last_sync", System.currentTimeMillis()).apply()
                true
            }
        } catch (e: IOException) {
            Log.w("Feed", "refresh failed", e)
            false
        } catch (e: IllegalArgumentException) {
            Log.w("Feed", "bad feed", e)
            false // malformed JSON
        }
    }
}
