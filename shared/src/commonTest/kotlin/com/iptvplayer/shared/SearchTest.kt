package com.iptvplayer.shared

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SearchTest {
    @Test
    fun matchesEveryWordIgnoringPunctuation() {
        assertTrue(matchesSearch("Spider-Man: Brand New Day", "spider-man brand new"))
        assertTrue(matchesSearch("Spider-Man: Brand New Day", "spiderman"))
        assertFalse(matchesSearch("Batman", "spiderman"))
        assertFalse(matchesSearch("Batman", "   "))
    }

    @Test
    fun portalGetsTheLongestWord() {
        assertEquals("Spider-Man", portalSearchTerm("the Spider-Man day"))
    }

    @Test
    fun labelsAreNormalized() {
        assertEquals("das erste hd", normalizedLabel("  Das   Erste ＨＤ "))
    }
}
