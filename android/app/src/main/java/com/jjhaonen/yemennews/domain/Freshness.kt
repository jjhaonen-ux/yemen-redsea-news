package com.jjhaonen.yemennews.domain

/** The feed should be rebuilt every 10 minutes; past this age the reader must be told. */
const val STALE_AFTER_MS = 60 * 60 * 1000L

enum class Freshness { UNKNOWN, FRESH, STALE }

/** [feedUpdatedAt] is the feed's own updated_at, never the time the phone last connected. */
fun freshness(feedUpdatedAt: Long, now: Long): Freshness = when {
    feedUpdatedAt <= 0 -> Freshness.UNKNOWN
    now - feedUpdatedAt > STALE_AFTER_MS -> Freshness.STALE
    else -> Freshness.FRESH
}
