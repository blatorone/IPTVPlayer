package com.iptvplayer.shared

import com.iptvplayer.shared.data.LiveChannelGroup
import com.iptvplayer.shared.data.LiveStreamVariant
import com.iptvplayer.shared.data.SavedPortal
import com.iptvplayer.shared.data.StalkerChannel
import com.iptvplayer.shared.data.applyVariantHomes
import com.iptvplayer.shared.data.buildLiveChannelGroups
import com.iptvplayer.shared.data.variantKey
import com.iptvplayer.shared.data.legacyVariantKey
import com.iptvplayer.shared.data.migrateVariantKeys
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class VariantHomesTest {
    private fun source(address: String, vararg names: String) = SavedPortal(
        address, "00:1A:79:00:00:01",
        names.mapIndexed { index, name -> StalkerChannel(name, "cmd-$address-$index", null, null) },
        emptyMap(), emptyMap()
    )

    private fun names(groups: List<LiveChannelGroup>) =
        groups.map { group -> group.variants.map { it.item.value.name } }.sortedBy { it.first() }

    private fun entry(groups: List<LiveChannelGroup>, name: String): LiveStreamVariant =
        groups.flatMap { it.variants }.first { it.item.value.name == name }

    @Test
    fun movesAnEntryIntoAnotherChannelOrOnItsOwn() {
        val groups = buildLiveChannelGroups(
            listOf(source("http://a.tv/c", "DE: Das Erste", "DE: ZDF"), source("http://b.tv/c", "DE: Das Erste HD")),
            combine = true
        )
        // Automatic: both "Das Erste" entries are one channel.
        assertEquals(listOf(listOf("DE: Das Erste", "DE: Das Erste HD"), listOf("DE: ZDF")), names(groups))

        val wrong = variantKey(entry(groups, "DE: Das Erste HD"))
        val zdf = variantKey(entry(groups, "DE: ZDF"))
        assertEquals(
            listOf(listOf("DE: Das Erste"), listOf("DE: ZDF", "DE: Das Erste HD")),
            names(applyVariantHomes(groups, mapOf(wrong to zdf)))
        )
        assertEquals(
            listOf(listOf("DE: Das Erste"), listOf("DE: Das Erste HD"), listOf("DE: ZDF")),
            names(applyVariantHomes(groups, mapOf(wrong to "")))
        )
        // On its own into another category (the app keeps the category in the value): also split off.
        assertEquals(
            listOf(listOf("DE: Das Erste"), listOf("DE: Das Erste HD"), listOf("DE: ZDF")),
            names(applyVariantHomes(groups, mapOf(wrong to "category:Sport")))
        )
        // Several entries form a new channel together: the first on its own, the next one joins it.
        val first = variantKey(entry(groups, "DE: Das Erste"))
        assertEquals(
            listOf(listOf("DE: Das Erste HD", "DE: Das Erste"), listOf("DE: ZDF")),
            names(applyVariantHomes(groups, mapOf(wrong to "category:Sport", first to wrong))).map { it.sortedDescending() }
                .sortedBy { it.first() }
        )
        // Nothing set: the same groups.
        assertSame(groups, applyVariantHomes(groups, emptyMap()))
    }

    @Test
    fun spellingsOfOneStationAreMerged() {
        val groups = buildLiveChannelGroups(
            listOf(
                source("http://a.tv/c", "DE: ProSieben", "DE: Sat.1", "DE: Kabel eins", "DE: RTL II", "DE: Das Erste"),
                source("http://b.tv/c", "DE: Pro7", "DE: PRO 7 UHD", "DE| SAT 1 HD", "DE: Kabel 1", "DE: RTL 2", "DE: ARD"),
                source("http://c.tv/c", "DE: Pro7 Maxx", "DE: ProSieben MAXX", "DE: Sport 1", "DE: DAZN 1", "DE: DAZN 1 Bar", "DE: DAZN Bar 2", "DE: DAZN 1 Event", "DE: DAZN 2", "DE: NDR Fernsehen", "DE: Crime & Investigation", "DE: Nickelodeon", "DE: Eurosport"),
                source("http://d.tv/c", "DE: NDR", "DE: Crime and Investigation", "DE: Nick", "DE: Eurosport 1", "DE: Sport1", "DE: DAZN Event 1", "DE: DAZN 2 Bar")
            ),
            combine = true
        )
        assertEquals(
            listOf(
                listOf("DE: Crime & Investigation", "DE: Crime and Investigation"),
                listOf("DE: DAZN 1", "DE: DAZN 1 Bar"),
                listOf("DE: DAZN 1 Event", "DE: DAZN Event 1"),
                listOf("DE: DAZN Bar 2", "DE: DAZN 2", "DE: DAZN 2 Bar"),
                listOf("DE: Das Erste", "DE: ARD"),
                listOf("DE: Eurosport", "DE: Eurosport 1"),
                listOf("DE: Kabel eins", "DE: Kabel 1"),
                listOf("DE: NDR Fernsehen", "DE: NDR"),
                listOf("DE: Nickelodeon", "DE: Nick"),
                listOf("DE: Pro7 Maxx", "DE: ProSieben MAXX"),
                listOf("DE: ProSieben", "DE: Pro7", "DE: PRO 7 UHD"),
                listOf("DE: RTL II", "DE: RTL 2"),
                listOf("DE: Sat.1", "DE| SAT 1 HD"),
                listOf("DE: Sport 1", "DE: Sport1")
            ),
            names(groups)
        )
    }

    @Test
    fun qualityMarksAreMergedButUltraStaysApart() {
        val groups = buildLiveChannelGroups(
            listOf(
                source("http://a.tv/c", "DE: ProSieben", "DE: Sky Sport Ultra HD", "DE: Sat.1 HD"),
                source(
                    "http://b.tv/c", "DE: ProSieben FHD", "DE: Pro7 2K", "DE: ProSieben ᶠᴴᴰ", "DE: ProSieben QHD 50fps",
                    "DE: ProSieben FHD DE", "DE: Pro7 Ultra HD", "DE: Sky Sport", "DE: Sat.1 SD", "DE: Sat.1 1080p HEVC"
                )
            ),
            combine = true
        )
        assertEquals(
            listOf(
                listOf("DE: Pro7 Ultra HD"),
                listOf("DE: ProSieben", "DE: ProSieben FHD", "DE: Pro7 2K", "DE: ProSieben ᶠᴴᴰ", "DE: ProSieben QHD 50fps", "DE: ProSieben FHD DE"),
                listOf("DE: Sat.1 HD", "DE: Sat.1 SD", "DE: Sat.1 1080p HEVC"),
                listOf("DE: Sky Sport"),
                listOf("DE: Sky Sport Ultra HD")
            ),
            names(groups)
        )
    }

    @Test
    fun channelsNamedLikeTheirPortalCategoryStayApart() {
        fun channel(name: String, category: String, index: Int) = StalkerChannel(name, "cmd-$index", null, category)
        val portal = SavedPortal(
            "http://a.tv/c", "00:1A:79:00:00:01",
            listOf(
                channel("DE: DAZN 1", "DAZN", 1), channel("DAZN 1", "DAZN", 2), channel("DE: DAZN 1 Bar", "DAZN", 3),
                channel("DE: DAZN 2 Bar", "DAZN", 4), channel("DE: Sport 1", "Sport", 5), channel("Sport 1", "Sport", 6),
                channel("DE: Sky Premium Horror 1", "Sky", 7), channel("Sky Premium Horror 1", "Sky", 8)
            ),
            emptyMap(), emptyMap()
        )
        assertEquals(
            listOf(
                listOf("DE: DAZN 1", "DAZN 1", "DE: DAZN 1 Bar"),
                listOf("DE: DAZN 2 Bar"),
                listOf("DE: Sky Premium Horror 1", "Sky Premium Horror 1"),
                listOf("DE: Sport 1", "Sport 1")
            ),
            names(buildLiveChannelGroups(listOf(portal), combine = true))
        )
    }

    @Test
    fun entryEditsSurviveAChangingStreamToken() {
        fun portal(token: String) = SavedPortal(
            "http://a.tv/c", "00:1A:79:00:00:01",
            listOf(
                StalkerChannel("DE: DAZN 1", "ffmpeg http://a.tv/play/live.php?stream=1&play_token=$token", null, null, id = "1"),
                StalkerChannel("DE: Sky Sport 1", "ffmpeg http://a.tv/play/live.php?stream=2&play_token=$token", null, null, id = "2")
            ),
            emptyMap(), emptyMap()
        )
        val before = buildLiveChannelGroups(listOf(portal("abc")), combine = true)
        val homes = mapOf(variantKey(entry(before, "DE: Sky Sport 1")) to variantKey(entry(before, "DE: DAZN 1")))
        val after = applyVariantHomes(buildLiveChannelGroups(listOf(portal("xyz")), combine = true), homes)
        assertEquals(listOf(listOf("DE: DAZN 1", "DE: Sky Sport 1")), names(after))

        // Edits stored by command (up to 2.0.7) move to the new keys.
        val old = buildLiveChannelGroups(listOf(portal("abc")), combine = true)
        val legacy = mapOf(legacyVariantKey(entry(old, "DE: Sky Sport 1")) to legacyVariantKey(entry(old, "DE: DAZN 1")))
        val names = mapOf(legacyVariantKey(entry(old, "DE: DAZN 1")) to "DAZN")
        val (newHomes, newNames) = migrateVariantKeys(old, legacy, names)!!
        assertEquals(homes, newHomes)
        assertEquals(mapOf(variantKey(entry(old, "DE: DAZN 1")) to "DAZN"), newNames)
    }
}
