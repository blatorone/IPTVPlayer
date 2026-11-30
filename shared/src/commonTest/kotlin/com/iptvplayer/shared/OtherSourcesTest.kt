package com.iptvplayer.shared

import com.iptvplayer.shared.data.M3uSource
import com.iptvplayer.shared.data.SourceKind
import com.iptvplayer.shared.data.sourceKind
import com.iptvplayer.shared.data.sourceTarget
import com.iptvplayer.shared.data.xtreamAccessOf
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class OtherSourcesTest {
    @Test
    fun parsesM3u() {
        val (channels, genres) = M3uSource.parse(
            """
            #EXTM3U url-tvg="http://epg.example/guide.xml"
            #EXTINF:-1 tvg-id="ard.de" tvg-logo="http://logo/ard.png" group-title="DE | Allgemein",Das Erste HD
            http://stream.example/live/1.m3u8
            #EXTINF:-1 group-title="Sport",Sport 1
            #EXTVLCOPT:http-user-agent=Test
            http://stream.example/live/2.ts
            """.trimIndent()
        )
        assertEquals(2, channels.size)
        assertEquals("Das Erste HD", channels[0].name)
        assertEquals("ard.de", channels[0].epgIdentity)
        assertEquals("http://stream.example/live/2.ts", channels[1].command)
        assertEquals(setOf("DE | Allgemein", "Sport"), genres.keys)
    }

    @Test
    fun recognisesXtreamLinks() {
        val access = xtreamAccessOf("http://provider.tv:8080/get.php?username=max&password=12%2034&type=m3u_plus")!!
        assertEquals("http://provider.tv:8080", access.server)
        assertEquals("max", access.user)
        assertEquals("12 34", access.password)
        assertEquals("anna", xtreamAccessOf("http://provider.tv/live/anna/geheim/123.ts")!!.user)
        assertNull(xtreamAccessOf("http://provider.tv/playlist.m3u"))
        assertEquals(SourceKind.XTREAM, sourceKind("xtream+http://provider.tv:8080"))
        assertEquals("http://provider.tv:8080", sourceTarget("xtream+http://provider.tv:8080"))
    }
}
