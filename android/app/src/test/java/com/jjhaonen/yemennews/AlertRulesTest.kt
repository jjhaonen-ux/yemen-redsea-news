package com.jjhaonen.yemennews

import com.jjhaonen.yemennews.domain.isQuiet
import com.jjhaonen.yemennews.domain.wantedTopics
import org.junit.Assert.assertEquals
import org.junit.Test

class AlertRulesTest {
    @Test
    fun topics() {
        assertEquals(setOf("breaking_all"), wantedTopics(true, false, setOf("marib")))
        assertEquals(setOf("region_marib"), wantedTopics(true, true, setOf("marib")))
        assertEquals(setOf("breaking_all"), wantedTopics(true, true, emptySet()))
        assertEquals(emptySet<String>(), wantedTopics(false, true, setOf("marib")))
    }

    @Test
    fun quietHoursCrossMidnight() {
        assertEquals(listOf(true, true, false, false), listOf(23, 2, 6, 12).map { isQuiet(it, 23, 6) })
        assertEquals(listOf(false, true, false), listOf(12, 13, 15).map { isQuiet(it, 13, 15) })
    }
}
