package com.iptvplayer.app

import com.iptvplayer.shared.data.*
import com.iptvplayer.shared.ui.*

import com.google.gson.JsonParser
import com.google.gson.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteProtocolTest {
    private val epoch = "e1"

    private fun decode(json: String) = RemoteProtocol.decodeCommand(json, epoch)

    @Test
    fun rejectsCommandsOfAnotherEpoch() {
        assertNull(RemoteProtocol.decodeCommand("""{"t":"hello","epoch":"old"}""", epoch))
        assertNull(decode("""{"t":"hello"}"""))
        assertEquals(RemoteCommand.Hello, decode("""{"t":"hello","epoch":"e1"}"""))
    }

    @Test
    fun parsesProtectionAndKidsAccountCommands() {
        val area = decode("""{"t":"parental","epoch":"e1","field":"area.MOVIES","value":false,"pin":"1234"}""")
        assertEquals("area.MOVIES", (area as RemoteCommand.Parental).field)
        assertEquals("1234", area.pin)
        val name = decode("""{"t":"parental","epoch":"e1","field":"kidsName","value":"Mia"}""") as RemoteCommand.Parental
        assertEquals("Mia", name.value?.asString)
        assertNull(decode("""{"t":"parental","epoch":"e1","field":"somethingElse","value":true}"""))
    }

    @Test
    fun parsesCategoryAndCountryCommands() {
        val categories = decode("""{"t":"categories","epoch":"e1","section":"MOVIES","ids":["a","b"],"hidden":true}""")
        assertEquals(RemoteCommand.Categories(PortalSection.MOVIES, setOf("a", "b"), true), categories)
        assertNull(decode("""{"t":"categories","epoch":"e1","section":"RADIO","ids":["a"],"hidden":true}"""))
        val countries = decode("""{"t":"countries","epoch":"e1","codes":["DE","AT","unknown"]}""")
        assertEquals(RemoteCommand.Countries(listOf("DE", "AT", "unknown")), countries)
        assertNull(decode("""{"t":"countries","epoch":"e1","codes":["Deutschland"]}"""))
    }

    @Test
    fun validatesPortalsAndPins() {
        assertEquals(
            RemoteCommand.PortalAdd("http://portal.example/c/", "00:1A:79:00:00:01"),
            decode("""{"t":"portalAdd","epoch":"e1","address":" http://portal.example/c/ ","mac":"00:1A:79:00:00:01"}""")
        )
        assertNull(decode("""{"t":"portalAdd","epoch":"e1","address":"javascript:alert(1)","mac":"x"}"""))
        assertEquals(RemoteCommand.Pin("1234", null), decode("""{"t":"pin","epoch":"e1","pin":"1234"}"""))
        // A password (letters allowed) works as well; control characters do not.
        assertEquals(RemoteCommand.Pin("Kino 2026", null), decode("""{"t":"pin","epoch":"e1","pin":"Kino 2026"}"""))
        assertNull(decode("""{"t":"pin","epoch":"e1","pin":"ab\ncd"}"""))
        assertNull(decode("""{"t":"pin","epoch":"e1","pin":"123"}"""))
        assertEquals(RemoteCommand.KidsPin(null, "1234"), decode("""{"t":"kidsPin","epoch":"e1","pin":null,"current":"1234"}"""))
        assertNull(decode("""{"t":"parental","epoch":"e1","field":"somethingElse","value":true}"""))
    }

    @Test
    fun parsesCountryConfirmationAndPortalEdit() {
        assertEquals(
            RemoteCommand.Countries(listOf("DE"), confirm = true),
            decode("""{"t":"countries","epoch":"e1","codes":["DE"],"confirm":true}""")
        )
        assertEquals(RemoteCommand.CountriesLater, decode("""{"t":"countriesLater","epoch":"e1"}"""))
        assertEquals(RemoteCommand.Finish, decode("""{"t":"finish","epoch":"e1"}"""))
        assertEquals(
            RemoteCommand.PortalEdit("id1", "https://new.example/c/", "00:1A:79:00:00:02"),
            decode("""{"t":"portalEdit","epoch":"e1","id":"id1","address":"https://new.example/c/","mac":"00:1A:79:00:00:02"}""")
        )
        assertNull(decode("""{"t":"portalEdit","epoch":"e1","id":"id1","address":"ftp://x","mac":"00:1A:79:00:00:02"}"""))
    }

    @Test
    fun ignoresGarbage() {
        assertNull(decode("not json"))
        assertNull(decode("""{"t":"unknown","epoch":"e1"}"""))
        assertNull(decode("""["t"]"""))
    }

    @Test
    fun appliesOnlyValidSettingValues() {
        var flag = false
        var choice = "A"
        var number = 10
        val entries = listOf(
            RemoteEntry.Toggle("flag", "S", "Flag", { flag }) { flag = it },
            RemoteEntry.Choice("choice", "S", "Choice", listOf(RemoteOption("A", "a"), RemoteOption("B", "b")), { choice }) { choice = it },
            RemoteEntry.Number("number", "S", "Number", 5, 60, 5, "s", { number }) { number = it }
        )
        assertTrue(entries.applyRemoteValue("flag", JsonPrimitive(true)))
        assertTrue(flag)
        assertFalse(entries.applyRemoteValue("flag", JsonPrimitive("yes")))
        assertTrue(entries.applyRemoteValue("choice", JsonPrimitive("B")))
        assertEquals("B", choice)
        assertFalse(entries.applyRemoteValue("choice", JsonPrimitive("C")))
        assertTrue(entries.applyRemoteValue("number", JsonPrimitive(25)))
        assertEquals(25, number)
        assertFalse(entries.applyRemoteValue("number", JsonPrimitive(27)))
        assertFalse(entries.applyRemoteValue("number", JsonPrimitive(65)))
        assertFalse(entries.applyRemoteValue("number", JsonPrimitive(2.5)))
        assertFalse(entries.applyRemoteValue("missing", JsonPrimitive(true)))
    }

    @Test
    fun encodesStateForThePage() {
        var flag = true
        val state = RemoteState(
            device = "StreamWatch (TV)",
            settings = listOf(RemoteEntry.Toggle("flag", "Allgemein", "Flag", { flag }) { flag = it }),
            portals = listOf(RemotePortal("id1", "Portal 1 · host", "http://host/c/", "00:1A:79:00:00:01", true, null, null, true)),
            categories = mapOf("LIVE" to listOf(RemoteCategory("News", "News", hidden = false, locked = true))),
            countries = listOf(RemoteCountry("DE", "Deutschland", true)),
            parental = RemoteParental(hasPin = true, separateKidsPin = false, kidsMode = false),
            busy = null, error = null
        )
        val json = JsonParser.parseString(RemoteProtocol.encodeState(state, epoch)).asJsonObject
        assertEquals("state", json["t"].asString)
        assertEquals(epoch, json["epoch"].asString)
        assertTrue(json["settings"].asJsonArray[0].asJsonObject["value"].asBoolean)
        assertTrue(json["categories"].asJsonObject["LIVE"].asJsonArray[0].asJsonObject["locked"].asBoolean)
        assertFalse(json["portals"].asJsonArray[0].asJsonObject.has("reachable"))
        assertFalse(json["portals"].asJsonArray[0].asJsonObject["preferred"].asBoolean)
    }

    @Test
    fun parsesActionsInputsAndPreferredPortal() {
        assertEquals(RemoteCommand.Action("epgRefreshNow"), decode("""{"t":"action","epoch":"e1","id":"epgRefreshNow"}"""))
        assertEquals(
            RemoteCommand.Input("epgAdd", "https://guide.example/epg.xml"),
            decode("""{"t":"input","epoch":"e1","id":"epgAdd","value":"https://guide.example/epg.xml"}""")
        )
        assertNull(decode("""{"t":"input","epoch":"e1","id":"epgAdd","value":5}"""))
        assertNull(decode("""{"t":"input","epoch":"e1","id":"epgAdd","value":"${"x".repeat(3_000)}"}"""))
        assertEquals(
            RemoteCommand.PortalPreferred("id1", true),
            decode("""{"t":"portalPreferred","epoch":"e1","id":"id1","preferred":true}""")
        )
        assertNull(decode("""{"t":"portalPreferred","epoch":"e1","id":"id1"}"""))
    }

    @Test
    fun encodesDependentEntriesButNeverInputValues() {
        var manual = "AUTO"
        val state = RemoteState(
            device = "StreamWatch",
            settings = listOf(
                RemoteEntry.Choice("introMode", "Folgen", "Intro", listOf(RemoteOption("AUTO", "a"), RemoteOption("TIME", "t")),
                    { manual }) { manual = it },
                RemoteEntry.Number("introStart", "Folgen", "Start", 0, 60, 5, "s", { 10 }) {}.shownIf("introMode", "TIME"),
                RemoteEntry.Input("tmdbToken", "Metadaten", "Token", "Token", true, "Verbinden") { null },
                RemoteEntry.Action("refresh", "Quellen", "Alle", "Aktualisieren") { null },
                RemoteEntry.Info("trakt", "Konten", "Trakt", "Nicht verbunden.", "https://trakt.tv/activate")
            ),
            portals = emptyList(), categories = emptyMap(), countries = emptyList(),
            parental = RemoteParental(hasPin = false, separateKidsPin = false, kidsMode = false),
            busy = null, error = null
        )
        val settings = JsonParser.parseString(RemoteProtocol.encodeState(state, epoch)).asJsonObject["settings"].asJsonArray
        val start = settings[1].asJsonObject
        assertEquals("introMode", start["showIf"].asJsonObject["id"].asString)
        assertEquals("TIME", start["showIf"].asJsonObject["value"].asString)
        assertFalse(settings[0].asJsonObject.has("showIf"))
        val token = settings[2].asJsonObject
        assertEquals("input", token["type"].asString)
        assertTrue(token["secret"].asBoolean)
        assertFalse(token.has("value"))
        assertEquals("action", settings[3].asJsonObject["type"].asString)
        assertEquals("https://trakt.tv/activate", settings[4].asJsonObject["link"].asString)
        assertFalse(state.settings.applyRemoteValue("refresh", JsonPrimitive(true)))
    }

    @Test
    fun portalCategoriesAreAnsweredWithData() {
        assertEquals(RemoteCommand.PortalCategories("id1"), decode("""{"t":"portalCategories","epoch":"e1","id":"id1"}"""))
        assertNull(decode("""{"t":"portalCategories","epoch":"e1"}"""))
        val categories = mapOf(
            PortalSection.LIVE to listOf(
                ProviderCategory("DE | Nachrichten", "DE", 12),
                ProviderCategory("TR | Haber", "TR", null),
                ProviderCategory("DE | Sport", "DE", 30)
            )
        )
        val data = encodeProviderCategories("id1", "Portal 1", categories)
        val result = JsonParser.parseString(RemoteProtocol.encodeResult(true, null, data)).asJsonObject
        val live = result["data"].asJsonObject["sections"].asJsonObject["LIVE"].asJsonArray
        assertEquals(3, live.size())
        assertEquals("DE | Nachrichten", live[0].asJsonObject["name"].asString)
        assertEquals(12, live[0].asJsonObject["count"].asInt)
        assertFalse(live[1].asJsonObject.has("count"))
        assertEquals("DE 2 · TR 1", countrySummary(categories.getValue(PortalSection.LIVE)) { it })
    }

    @Test
    fun settingsPinCommands() {
        assertEquals(
            RemoteCommand.SettingsPin("5678", "1234", null),
            decode("""{"t":"settingsPin","epoch":"$epoch","pin":"5678","current":"1234"}""")
        )
        // Shared: no own PIN, the Kindersicherung PIN confirms it.
        assertEquals(
            RemoteCommand.SettingsPin(null, null, "1234"),
            decode("""{"t":"settingsPin","epoch":"$epoch","shared":true,"confirm":"1234"}""")
        )
        assertNull(decode("""{"t":"settingsPin","epoch":"$epoch"}"""))
        assertEquals(RemoteCommand.SettingsPinRemove("1234"), decode("""{"t":"settingsPinRemove","epoch":"$epoch","current":"1234"}"""))
        assertEquals(RemoteCommand.PinFromSettings("1234"), decode("""{"t":"pinFromSettings","epoch":"$epoch","current":"1234"}"""))
    }

    @Test
    fun backupCommandsCarryAnOptionalPassword() {
        assertEquals(
            RemoteCommand.BackupCreate(listOf("EPG"), "geheim-123"),
            decode("""{"t":"backupCreate","epoch":"$epoch","parts":["EPG"],"password":"geheim-123"}""")
        )
        assertEquals(RemoteCommand.BackupCreate(listOf("EPG")), decode("""{"t":"backupCreate","epoch":"$epoch","parts":["EPG"]}"""))
        assertEquals(
            RemoteCommand.BackupRestore("QUJD", listOf("EPG"), "pw"),
            decode("""{"t":"backupRestore","epoch":"$epoch","file":"QUJD","parts":["EPG"],"password":"pw"}""")
        )
        // More than 64 characters: no password (the file then asks for it again).
        val long = "x".repeat(65)
        assertEquals(
            RemoteCommand.BackupInspect("QUJD"),
            decode("""{"t":"backupInspect","epoch":"$epoch","file":"QUJD","password":"$long"}""")
        )
    }
}
