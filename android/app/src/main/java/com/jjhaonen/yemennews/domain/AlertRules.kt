package com.jjhaonen.yemennews.domain

/** Everything by default; only the chosen governorates when asked and at least one is chosen. */
fun wantedTopics(alerts: Boolean, favoritesOnly: Boolean, favorites: Set<String>): Set<String> = when {
    !alerts -> emptySet()
    favoritesOnly && favorites.isNotEmpty() -> favorites.map { "region_$it" }.toSet()
    else -> setOf("breaking_all")
}

/** Hours are 0..23; the window may cross midnight. */
fun isQuiet(hour: Int, from: Int, to: Int): Boolean =
    if (from <= to) hour in from until to else hour >= from || hour < to
