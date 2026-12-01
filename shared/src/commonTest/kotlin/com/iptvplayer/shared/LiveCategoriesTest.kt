package com.iptvplayer.shared

import com.iptvplayer.shared.data.LiveCategory
import com.iptvplayer.shared.data.StalkerChannel
import com.iptvplayer.shared.data.describeChannel
import kotlin.test.Test
import kotlin.test.assertEquals

class LiveCategoriesTest {
    private fun of(name: String, provider: String? = null) = describeChannel(StalkerChannel(name, "c", null, null), provider)

    @Test
    fun knownStationsAndOtherLanguages() {
        val expected = mapOf(
            "DE: n-tv" to LiveCategory.NEWS, "DE: Welt" to LiveCategory.NEWS, "DE: Kika" to LiveCategory.KIDS,
            "DE: Nickelodeon" to LiveCategory.KIDS, "DE: MTV" to LiveCategory.MUSIC, "DE: Bibel TV" to LiveCategory.RELIGION,
            "DE: Discovery Channel" to LiveCategory.DOCUMENTARY, "DE: Sport1" to LiveCategory.SPORTS, "DE: Eurosport 1" to LiveCategory.SPORTS,
            "TR: TRT Spor" to LiveCategory.SPORTS, "TR: Habertürk" to LiveCategory.NEWS, "TR: Minika Çocuk" to LiveCategory.KIDS,
            "TR: Kral Pop" to LiveCategory.MUSIC, "TR: TRT Belgesel" to LiveCategory.DOCUMENTARY, "FR: BFM TV" to LiveCategory.NEWS,
            "FR: Gulli" to LiveCategory.KIDS, "IT: Rai News 24" to LiveCategory.NEWS, "ES: Teledeporte Deportes" to LiveCategory.SPORTS,
            "PL: Polsat Sport" to LiveCategory.SPORTS, "NL: NPO Nieuws" to LiveCategory.NEWS, "UK: Sky Cinema Action" to LiveCategory.MOVIES,
            "DE: Sky Krimi" to LiveCategory.CRIME, "DE: Sky Crime" to LiveCategory.CRIME, "DE: 13th Street" to LiveCategory.CRIME,
            "DE: Crime + Investigation" to LiveCategory.CRIME, "DE: RTL Crime" to LiveCategory.CRIME, "TR: TV8 Polisiye" to LiveCategory.CRIME,
            "DE: ProSieben" to LiveCategory.GENERAL, "DE: ZDF" to LiveCategory.GENERAL, "TR: FOX" to LiveCategory.GENERAL
        )
        for ((name, category) in expected) assertEquals(category, of(name).category, name)
    }

    @Test
    fun sameStationOfTwoCountriesStaysApart() {
        val de = of("DE: Sky Sport 1")
        val tr = of("Sky Sport 1", "TR | Spor")
        assertEquals("DE", de.country)
        assertEquals("TR", tr.country)
    }
}
