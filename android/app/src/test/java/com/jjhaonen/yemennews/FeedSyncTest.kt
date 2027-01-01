package com.jjhaonen.yemennews

import com.jjhaonen.yemennews.data.FeedSync
import com.jjhaonen.yemennews.data.SyncStore
import com.jjhaonen.yemennews.domain.Freshness
import com.jjhaonen.yemennews.domain.STALE_AFTER_MS
import com.jjhaonen.yemennews.domain.freshness
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

private class MemoryStore : SyncStore {
    override var etag: String? = null
    override var feedUpdatedAt = 0L
    override var checkedAt = 0L
}

class FeedSyncTest {
    private val server = MockWebServer().apply { start() }
    private val url = server.url("/feed.json").toString()
    private val store = MemoryStore()
    private var clock = 0L
    private var saves = 0

    // 2027-01-01T03:00:00Z
    private val built = 1_798_772_400_000L

    private fun sync() = FeedSync(OkHttpClient(), url, store) { clock }
    private fun run(sync: FeedSync = sync()) = runBlocking { sync.run { saves++ } }
    private fun feed(updatedAt: String = "2027-01-01T03:00:00Z") =
        MockResponse().setHeader("ETag", "\"v1\"").setBody("""{"updated_at":"$updatedAt","articles":[]}""")

    @After
    fun stop() {
        runCatching { server.shutdown() }
    }

    @Test
    fun notModifiedKeepsTheFeedTime() {
        server.enqueue(feed())
        server.enqueue(MockResponse().setResponseCode(304))
        clock = built + 60_000
        run()
        clock = built + 5 * STALE_AFTER_MS
        run()
        server.takeRequest()
        assertEquals("\"v1\"", server.takeRequest().getHeader("If-None-Match"))
        assertEquals(built, store.feedUpdatedAt)
        assertEquals(clock, store.checkedAt)
        assertEquals(1, saves)
        // Connected just now, but the news is still hours old.
        assertEquals(Freshness.STALE, freshness(store.feedUpdatedAt, clock))
    }

    @Test
    fun offlineRestartKeepsBothTimes() {
        server.enqueue(feed())
        clock = built + 60_000
        run()
        server.shutdown()
        clock = built + 3 * STALE_AFTER_MS
        val failed = runCatching { run(sync()) }.exceptionOrNull() // a new instance over the saved values
        assertTrue(failed is IOException)
        assertEquals(built, store.feedUpdatedAt)
        assertEquals(built + 60_000, store.checkedAt)
        assertEquals(Freshness.STALE, freshness(store.feedUpdatedAt, clock))
    }

    @Test
    fun upgradeWithOnlyAnEtagDownloadsAgain() {
        store.etag = "\"old\""
        server.enqueue(feed())
        run()
        assertNull(server.takeRequest().getHeader("If-None-Match"))
        assertEquals(built, store.feedUpdatedAt)
    }

    @Test
    fun unreadableFeedTimeIsUnknownAndServerErrorsChangeNothing() {
        server.enqueue(feed("soon"))
        server.enqueue(MockResponse().setResponseCode(500))
        clock = built
        run()
        assertEquals(Freshness.UNKNOWN, freshness(store.feedUpdatedAt, clock))
        clock = built + 1
        runCatching { run() }
        assertEquals(built, store.checkedAt)
    }
}
