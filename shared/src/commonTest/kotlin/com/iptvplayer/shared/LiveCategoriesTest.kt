package com.iptvplayer.shared

import com.iptvplayer.shared.data.LiveCategory
import com.iptvplayer.shared.data.StalkerChannel
import com.iptvplayer.shared.data.describeChannel
import com.iptvplayer.shared.data.categoryCountry
import com.iptvplayer.shared.data.UNKNOWN_COUNTRY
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
    fun portalCategoryInTheNameStays() {
        // The portal category is also the start of the channel name: the name must stay whole,
        // else "DAZN 1" and "Sport 1" both became "1" and were merged.
        assertEquals("DAZN 1 Bar", of("DE: DAZN 1 Bar", "DAZN").name)
        assertEquals("DAZN 1", of("DAZN 1", "DAZN").name)
        assertEquals("Sport 1", of("Sport 1", "Sport").name)
        assertEquals("Sky Cinema Action", of("Sky Cinema Action", "Sky").name)
        assertEquals("DAZN Event 1", of("DAZN Event 1", "DAZN").name)
        // A real group label before the name is still removed.
        assertEquals("ProSieben", of("DE | Unterhaltung ProSieben", "DE | Unterhaltung").name)
        assertEquals("ProSieben", of("Unterhaltung: ProSieben", "Unterhaltung").name)
    }

    @Test
    fun countryNameAnywhereInTheCategory() {
        for (label in listOf("Germany VIP", "Germany HEVC", "24/7 Germany", "GERMANY 4K", "germany", "Deutschland Sport", "VIP Almanya")) {
            assertEquals("DE", categoryCountry(label), label)
        }
        assertEquals("TR", categoryCountry("Turkiye Ulusal"))
        assertEquals("GB", categoryCountry("United Kingdom Sports"))
        // Two countries or a word that only looks like one: not decided.
        assertEquals(UNKNOWN_COUNTRY, categoryCountry("Germany Austria"))
        assertEquals(UNKNOWN_COUNTRY, categoryCountry("Love Island"))
        // A channel in such a category gets its country.
        assertEquals("DE", of("ProSieben", "Germany VIP").country)
        assertEquals("ProSieben", of("ProSieben HEVC", "Germany HEVC").name)
    }

    @Test
    fun countryCodeBeforeOrAfterTheName() {
        for (name in listOf("ProSieben DE", "DE ProSieben", "ProSieben - DE", "ProSieben HD DE", "DE: ProSieben", "ProSieben (DE)", "ProSieben | DE")) {
            val description = of(name)
            assertEquals("ProSieben", description.name, name)
            assertEquals("DE", description.country, name)
        }
        // Words that are no country stay.
        assertEquals("RTL UP", of("RTL UP", "DE | Unterhaltung").name)
        assertEquals("ProSieben", of("ProSieben DE", "Germany VIP").name)
    }

    @Test
    fun sameStationOfTwoCountriesStaysApart() {
        val de = of("DE: Sky Sport 1")
        val tr = of("Sky Sport 1", "TR | Spor")
        assertEquals("DE", de.country)
        assertEquals("TR", tr.country)
    }
}
