package com.iptvplayer.shared

import com.iptvplayer.shared.data.PortalTitle
import com.iptvplayer.shared.data.StalkerChannel
import com.iptvplayer.shared.data.categoryCountry
import com.iptvplayer.shared.data.decodeProgrammeText
import com.iptvplayer.shared.data.describeChannel
import com.iptvplayer.shared.data.displayVodTitle
import com.iptvplayer.shared.data.germanDescription
import com.iptvplayer.shared.data.parsePortalExpiry
import com.iptvplayer.shared.data.parseSparklePortalDate
import com.iptvplayer.shared.data.portalProgrammeTime
import com.iptvplayer.shared.data.titleIdentity
import com.iptvplayer.shared.data.vodReleaseYear
import com.iptvplayer.shared.data.xmlTvTime
import com.iptvplayer.shared.ui.TitleSort
import com.iptvplayer.shared.ui.sortTitles
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Runs the text patterns (Regex) of the shared code on every platform: on iOS a pattern that the
 * JVM accepts can fail (other regex engine), which crashed the film and series pages.
 */
class PlatformPatternsTest {
    @Test
    fun filmTitlesAreCleanedOnEveryPlatform() {
        val title = PortalTitle("DE | Der Film (2021) [GERMAN]", id = "1")
        assertEquals("Der Film", displayVodTitle(title))
        assertEquals(2021, vodReleaseYear(title))
        titleIdentity(PortalTitle("Serie tt1234567"))
        sortTitles(listOf(title, PortalTitle("Ä-Titel")), TitleSort.YEAR) { it }
    }

    @Test
    fun channelNamesAreReadOnEveryPlatform() {
        describeChannel(StalkerChannel("🇩🇪 DE: ProSieben FHD+ | HEVC", "", null, null), "DE | Unterhaltung")
        describeChannel(StalkerChannel("[UK] BBC One HD", "", null, null), null)
        val flagged = describeChannel(StalkerChannel("🇩🇪 ProSieben", "", null, null), "DE | Unterhaltung")
        assertEquals("ProSieben", flagged.name)
        categoryCountry("【DE】 Sport ¦ Fußball")
        germanDescription("Ein Film über das Leben und die Liebe")
    }

    @Test
    fun timesAndSearchWorkOnEveryPlatform() {
        xmlTvTime("20261129120000 +0100")
        portalProgrammeTime("2026-11-29 12:00:00")
        decodeProgrammeText("SGFsbG8gV2VsdA==")
        parsePortalExpiry("November 29, 2026, 12:00 am")
        parseSparklePortalDate("29.11.2026")
        matchesSearch("Pro Sieben", "sieben")
        portalSearchTerm("die  sendung")
    }
}
