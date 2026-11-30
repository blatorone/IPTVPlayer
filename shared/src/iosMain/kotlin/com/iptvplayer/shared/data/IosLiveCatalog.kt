package com.iptvplayer.shared.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.compose.resources.getString
import com.iptvplayer.shared.ui.ChannelEdits

/** The channels and categories of one portal, as the iOS app has them (cached lists). */
class IosLiveSource(val address: String, val mac: String, val channels: List<StalkerChannel>, val genres: Map<String, String>)

/** One stream of a merged channel: the portal (index in the sources) and its channel there. */
class IosLiveVariant(val sourceIndex: Int, val channel: StalkerChannel)

/** A channel of the Live-TV list after merging: its name, logo and all its streams, best first. */
class IosLiveChannel(val name: String, val logo: String?, val number: Long?, val qualities: String, val variants: List<IosLiveVariant>)

/** A category: its shown channels (own order, hidden ones left out) and the names of all of them. */
class IosLiveCategory(val name: String, val channels: List<IosLiveChannel>, val allNames: List<String>)

/** A country found in the channel lists (code as on Android, name in German). */
class IosLiveCountry(val code: String, val name: String)

/**
 * Live-TV for the iOS app with the rules of the Android app (LiveChannelCatalogue): the same
 * channel of several portals becomes one entry with all its streams, and with more than one
 * portal the channels are sorted into the same categories as on Android (Allgemeines, Sport, …).
 */
object IosLiveCatalog {
    @Throws(Exception::class)
    suspend fun build(sources: List<IosLiveSource>, countries: Set<String>, mergeWithin: Boolean): List<IosLiveCategory> = withContext(Dispatchers.Default) {
        prepareEdits()
        val saved = sources.map { SavedPortal(it.address, it.mac, it.channels, it.genres, emptyMap()) }
        // Like Android with several portals switched on: merged and sorted into the shared categories.
        val combine = saved.size > 1
        // Like Android: several portals are always merged; a single one only with "Sendervarianten … zusammenführen".
        val groups = buildLiveChannelGroups(saved, combine, mergeWithinSource = combine || mergeWithin, countries = countries)
        val sourceIndex = saved.withIndex().associate { (index, source) -> source.identity to index }
        fun channelOf(group: LiveChannelGroup): IosLiveChannel {
            val first = group.variants.first().item.value
            return IosLiveChannel(
                group.description.name, first.logo, first.number,
                group.description.qualities.joinToString(" / "),
                group.variants.map { IosLiveVariant(sourceIndex[it.item.source.identity] ?: 0, it.item.value) }
            )
        }
        val categories = if (combine) {
            LiveCategory.entries.mapNotNull { category ->
                val members = groups.filter { it.description.category == category }
                if (members.isEmpty()) null else getString(category.label) to members
            }
        } else {
            groups.groupBy { group ->
                val first = group.variants.first().item
                first.value.genreName?.takeIf(String::isNotBlank) ?: first.source.genres[first.value.genreId] ?: "Ohne Kategorie"
            }.toList()
        }
        // The viewer's own order and hidden channels, like Android (ChannelEdits, by channel name).
        fun category(name: String, members: List<LiveChannelGroup>): IosLiveCategory {
            val byChannel = LinkedHashMap<StalkerChannel, LiveChannelGroup>()
            members.forEach { byChannel[named(it.description.name)] = it }
            val shown = ChannelEdits.arrange(name, byChannel.keys.toList(), false)
            return IosLiveCategory(name, shown.mapNotNull { byChannel[it]?.let(::channelOf) }, members.map { it.description.name })
        }
        listOf(category("Alle Sender", groups)) + categories.map { (name, members) -> category(name, members) }
    }

    /** The countries of all channels (like the country choice of the Android app), sorted by name. */
    @Throws(Exception::class)
    suspend fun countries(sources: List<IosLiveSource>): List<IosLiveCountry> = withContext(Dispatchers.Default) {
        sources.flatMap { source ->
            source.channels.map { channel -> categoryCountry(channel.name, channel.genreName ?: source.genres[channel.genreId]) }
        }.toSet().map { code ->
            IosLiveCountry(code, if (code == UNKNOWN_COUNTRY) "Ohne Länderangabe" else runCatching { countryLabel(code) }.getOrDefault(code))
        }.sortedWith(compareBy({ it.code == UNKNOWN_COUNTRY }, { it.name }))
    }

    private fun named(name: String) = StalkerChannel(name, "", null, null, null, null, false, null, null)

    /** The edits are stored like on Android ("catalog_visibility"). */
    fun prepareEdits() = ChannelEdits.init(KeyValueStore("catalog_visibility"))

    fun isHidden(name: String): Boolean { prepareEdits(); return name in ChannelEdits.hidden }

    fun setHidden(name: String, hide: Boolean) { prepareEdits(); ChannelEdits.setHidden(named(name), hide) }

    fun hiddenNames(): List<String> { prepareEdits(); return ChannelEdits.hidden.sorted() }

    /** One step up or down among the [shown] channels of [category] ([all]: also the hidden ones). */
    fun move(category: String, all: List<String>, shown: List<String>, name: String, up: Boolean) {
        prepareEdits()
        ChannelEdits.move(category, all.map(::named), shown.map(::named), named(name), up)
    }
}
