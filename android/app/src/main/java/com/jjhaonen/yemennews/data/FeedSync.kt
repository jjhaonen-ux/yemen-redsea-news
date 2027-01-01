package com.jjhaonen.yemennews.data

import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.text.ParseException
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/** What must survive a restart. */
interface SyncStore {
    var etag: String?

    /** The feed's updated_at; 0 when unknown. */
    var feedUpdatedAt: Long

    /** When the phone last got a valid answer from the server; says nothing about the news' age. */
    var checkedAt: Long
}

internal val json = Json { ignoreUnknownKeys = true }

internal fun parseTime(value: String): Long = try {
    SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .parse(value)?.time ?: 0L
} catch (_: ParseException) {
    0L
}

/** Conditional download of feed.json. Blocking; call it off the main thread. */
class FeedSync(
    private val client: OkHttpClient,
    private val url: String,
    private val store: SyncStore,
    private val now: () -> Long = System::currentTimeMillis,
) {
    /** Throws on network or format errors, leaving the store as it was. */
    suspend fun run(save: suspend (FeedDto) -> Unit) {
        val request = Request.Builder().url(url).apply {
            // Without a known feed time, ask for the whole file again (also covers upgrades from older builds).
            store.etag?.takeIf { store.feedUpdatedAt > 0 }?.let { header("If-None-Match", it) }
        }.build()
        client.newCall(request).execute().use { response ->
            if (response.code != 304) {
                if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
                val feed = json.decodeFromString<FeedDto>(response.body!!.string())
                save(feed)
                store.feedUpdatedAt = parseTime(feed.updatedAt)
                store.etag = response.header("ETag")
            }
            store.checkedAt = now()
        }
    }
}
