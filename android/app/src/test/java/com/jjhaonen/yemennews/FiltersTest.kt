package com.jjhaonen.yemennews

import com.jjhaonen.yemennews.domain.Article
import com.jjhaonen.yemennews.domain.Filter
import com.jjhaonen.yemennews.domain.applyFilter
import com.jjhaonen.yemennews.domain.search
import org.junit.Assert.assertEquals
import org.junit.Test

class FiltersTest {
    private fun article(id: String, title: String, region: String = "", breaking: Boolean = false) =
        Article(id, title, "", "مصدر", "https://x.test/$id", "", 0, region, "", "", breaking, emptyList())

    private val items = listOf(
        article("1", "قصفٌ على مدينة تعز", "taiz", breaking = true),
        article("2", "إحباط هجوم في البحر الأحمر", "red_sea"),
    )

    @Test
    fun searchIgnoresHamzaAndDiacritics() {
        assertEquals(listOf("1"), search(items, "قصف مدينه").map { it.id })
        assertEquals(listOf("2"), search(items, "احباط الاحمر").map { it.id })
        assertEquals(emptyList<Article>(), search(items, "  "))
    }

    @Test
    fun filters() {
        fun ids(filter: Filter, region: String? = null) = applyFilter(items, filter, region, setOf("taiz"), emptySet()).map { it.id }
        assertEquals(listOf("1"), ids(Filter.BREAKING))
        assertEquals(listOf("2"), ids(Filter.RED_SEA))
        assertEquals(listOf("1"), ids(Filter.MINE))
        assertEquals(listOf("2"), ids(Filter.ALL, "red_sea"))
    }
}
