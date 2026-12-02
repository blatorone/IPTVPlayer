package com.iptvplayer.shared

import com.iptvplayer.shared.data.PortalTitle
import com.iptvplayer.shared.data.SavedPortal
import com.iptvplayer.shared.data.SourceItem
import com.iptvplayer.shared.data.mergeCatalogueTitles
import com.iptvplayer.shared.data.titleIdentity
import kotlin.test.Test
import kotlin.test.assertEquals

class TitleMergingTest {
    private fun portal(address: String) = SavedPortal(address, "00:1A:79:00:00:01", emptyList(), emptyMap(), emptyMap())

    @Test
    fun spellingsOfOneTitleAreMerged() {
        val a = portal("http://a.tv/c")
        val b = portal("http://b.tv/c")
        val groups = mergeCatalogueTitles(
            listOf(
                SourceItem(a, PortalTitle("Spider-Man: No Way Home", year = 2021)),
                SourceItem(b, PortalTitle("Spider Man - No Way Home", year = 2021)),
                SourceItem(a, PortalTitle("Fast & Furious", year = 2009)),
                SourceItem(b, PortalTitle("Fast and Furious", year = 2009)),
                // Another year stays apart.
                SourceItem(b, PortalTitle("Fast and Furious", year = 2001))
            )
        )
        assertEquals(listOf(2, 2, 1), groups.map { it.size })
        // The stored identity (progress, Merkliste) keeps its old form.
        assertEquals("title:2021:spider-man: no way home", titleIdentity(PortalTitle("Spider-Man: No Way Home", year = 2021)))
    }
}
