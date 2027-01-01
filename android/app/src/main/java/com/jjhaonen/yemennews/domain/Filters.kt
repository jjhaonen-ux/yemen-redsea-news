package com.jjhaonen.yemennews.domain

private val DIACRITICS = Regex("[\\u064B-\\u065F\\u0670\\u0640]")

/** Same folding as the backend: ignores hamza forms, taa marbuta, alef maqsura and diacritics. */
fun normalizeArabic(text: String): String = text.replace(DIACRITICS, "").map {
    when (it) {
        'أ', 'إ', 'آ', 'ٱ' -> 'ا'
        'ى', 'ئ' -> 'ي'
        'ة' -> 'ه'
        'ؤ' -> 'و'
        else -> it.lowercaseChar()
    }
}.joinToString("")

/** Every word of the query must appear in the title, summary, source or region. */
fun search(articles: List<Article>, query: String): List<Article> {
    val words = normalizeArabic(query).split(" ").filter { it.isNotBlank() }
    if (words.isEmpty()) return emptyList()
    return articles.filter { a ->
        val text = normalizeArabic("${a.title} ${a.summary} ${a.source} ${a.regionName}")
        words.all { it in text }
    }
}

enum class Filter(val label: String) {
    ALL("الكل"), BREAKING("عاجل"), RED_SEA("البحر الأحمر"), FRONTS("الجبهات"), MINE("مفضلتي")
}

fun applyFilter(
    articles: List<Article>,
    filter: Filter,
    regionId: String?,
    favoriteRegions: Set<String>,
    favoriteSources: Set<String>,
): List<Article> = when {
    regionId != null -> articles.filter { it.regionId == regionId }
    filter == Filter.BREAKING -> articles.filter { it.breaking }
    filter == Filter.RED_SEA -> articles.filter { it.regionId in SEA_IDS }
    filter == Filter.FRONTS -> articles.filter { it.category == "الجبهات" }
    filter == Filter.MINE -> articles.filter { it.regionId in favoriteRegions || it.source in favoriteSources }
    else -> articles
}
