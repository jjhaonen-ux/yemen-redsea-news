package com.jjhaonen.yemennews.domain

import kotlinx.serialization.Serializable

@Serializable
data class MapShape(val id: String, val sea: Boolean, val label: List<Float>, val rings: List<List<Float>>)

@Serializable
data class MapData(val regions: List<MapShape>)

/** Ray casting over a flat [x0, y0, x1, y1, ...] ring. */
fun contains(ring: List<Float>, x: Float, y: Float): Boolean {
    var inside = false
    var j = ring.size - 2
    var i = 0
    while (i < ring.size) {
        val xi = ring[i]
        val yi = ring[i + 1]
        val xj = ring[j]
        val yj = ring[j + 1]
        if ((yi > y) != (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) inside = !inside
        j = i
        i += 2
    }
    return inside
}

private fun area(ring: List<Float>): Double {
    var sum = 0.0
    var j = ring.size - 2
    for (i in ring.indices step 2) {
        sum += ring[j].toDouble() * ring[i + 1] - ring[i].toDouble() * ring[j + 1]
        j = i
    }
    return kotlin.math.abs(sum) / 2
}

/** Land is drawn over the sea, so it wins; among nested land shapes the smaller (later) check wins. */
fun hitTest(shapes: List<MapShape>, lon: Float, lat: Float): MapShape? {
    val hits = shapes.filter { s -> s.rings.any { contains(it, lon, lat) } }
    return hits.filter { !it.sea }.minByOrNull { s -> s.rings.sumOf(::area) } ?: hits.firstOrNull()
}

private const val DAY = 24 * 60 * 60 * 1000L

/** Stories per region in the 24 hours before [reference] (the last successful update). */
fun lastDay(articles: List<Article>, reference: Long): Map<String, List<Article>> =
    articles.filter { it.regionId.isNotEmpty() && reference - it.publishedAt <= DAY }.groupBy { it.regionId }
