package com.jjhaonen.yemennews.domain

import kotlinx.serialization.Serializable

@Serializable
data class RelatedSource(val source: String, val url: String)

data class Article(
    val id: String,
    val title: String,
    val summary: String,
    val source: String,
    val url: String,
    val image: String,
    val publishedAt: Long,
    val regionId: String,
    val regionName: String,
    val category: String,
    val breaking: Boolean,
    val related: List<RelatedSource>,
)

data class RegionStat(val regionId: String, val count: Int)

/** Arabic "time ago" label. */
fun relativeTime(then: Long, now: Long = System.currentTimeMillis()): String {
    val minutes = ((now - then) / 60_000).coerceAtLeast(0)
    val hours = minutes / 60
    val days = hours / 24
    return when {
        minutes < 1 -> "الآن"
        minutes < 60 -> "قبل $minutes د"
        hours < 24 -> "قبل $hours س"
        else -> "قبل $days يوم"
    }
}
