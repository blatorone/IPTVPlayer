package com.iptvplayer.shared

import com.iptvplayer.shared.data.LiveChannelGroup
import com.iptvplayer.shared.data.LiveStreamVariant
import com.iptvplayer.shared.data.SavedPortal
import com.iptvplayer.shared.data.StalkerChannel
import com.iptvplayer.shared.data.applyVariantHomes
import com.iptvplayer.shared.data.buildLiveChannelGroups
import com.iptvplayer.shared.data.variantKey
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
}
