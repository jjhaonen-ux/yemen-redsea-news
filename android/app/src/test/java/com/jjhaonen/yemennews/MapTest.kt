package com.jjhaonen.yemennews

import com.jjhaonen.yemennews.domain.MapData
import com.jjhaonen.yemennews.domain.REGIONS
import com.jjhaonen.yemennews.domain.hitTest
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class MapTest {
    private val map = Json.decodeFromString<MapData>(File("src/main/res/raw/yemen_map.json").readText()).regions

    @Test
    fun everyRegionHasAShape() = assertEquals(REGIONS.map { it.id }.toSet(), map.map { it.id }.toSet())

    @Test
    fun tapsFindCities() {
        mapOf(
            (44.99f to 12.88f) to "aden", (44.02f to 13.58f) to "taiz", (44.2f to 15.35f) to "sanaa_city",
            (45.32f to 15.46f) to "marib", (41.8f to 15.0f) to "red_sea", (47.5f to 12.6f) to "gulf_of_aden",
        ).forEach { (point, id) -> assertEquals(id, hitTest(map, point.first, point.second)?.id) }
    }
}
