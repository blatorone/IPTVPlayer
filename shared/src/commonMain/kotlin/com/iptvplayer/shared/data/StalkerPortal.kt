@file:OptIn(kotlin.time.ExperimentalTime::class)

package com.iptvplayer.shared.data

import com.iptvplayer.shared.resources.Res
import com.iptvplayer.shared.resources.destination_live
import com.iptvplayer.shared.resources.destination_movies
import com.iptvplayer.shared.resources.destination_series
import kotlin.concurrent.Volatile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.datetime.LocalDate
import org.jetbrains.compose.resources.StringResource

// The Stalker portal client of StreamWatch, shared by Android and iOS (moved unchanged from the
// Android app's StalkerPortal.kt). Network, addresses and JSON come from PortalPlatform.

enum class PortalSection(val type: String, val label: StringResource) {
    LIVE("itv", Res.string.destination_live),
    MOVIES("vod", Res.string.destination_movies),
    SERIES("series", Res.string.destination_series)
}

class StalkerPortal(address: String, macAddress: String) {
    /** Stalker portal, Xtream account or M3U playlist (see OtherSources.kt). */
    val kind = sourceKind(address)
    private val sourceAddress = address
    private val m3uUrl = if (kind == SourceKind.M3U) sourceTarget(address) else null
    /** M3U: the guide address the playlist names (url-tvg), known after its channels were loaded. */
    var guideUrl: String? = null
        private set
    // The playlist text, loaded once per refresh (categories and channels both come from it).
    @Volatile private var m3uText: String? = null
    @Volatile private var m3uLoadedAt = 0L
    // Kept for ten minutes: channels, films and series of one refresh come from one download.
    private suspend fun playlist(): String {
        m3uText?.takeIf { currentTimeMillis() - m3uLoadedAt < 600_000L }?.let { return it }
        return sourceText(requireNotNull(m3uUrl)).also { m3uText = it; m3uLoadedAt = currentTimeMillis() }
    }

    // Xtream: user name and password from the optional access data (read each time, they can change).
    private val xtream: XtreamSource?
        get() = if (kind != SourceKind.XTREAM) null else PortalLogins.of(sourceAddress, mac).let { login ->
            XtreamSource(sourceTarget(sourceAddress).trim().trimEnd('/'), login?.login.orEmpty(), login?.password.orEmpty())
        }
    private data class ProgrammeCache(
        val periodHours: Int,
        val fetchedAt: Long,
        val byChannelId: Map<String, List<PortalProgramme>>,
        /** The bulk request failed or came back empty: kept only briefly, then asked again. */
        val incomplete: Boolean = false
    )

    private val mac = normalizePortalMac(macAddress)
    /** Address as given, for the optional access data (PortalLogins, by address and MAC). */
    private val loginAddress = address
    private val endpoints = endpointsFor(if (kind == SourceKind.STALKER) address.trim() else "http://127.0.0.1/c/")
    val sourceLabel: String = if (kind != SourceKind.STALKER) {
        runCatching { portalUriOrNull(sourceTarget(address))?.host }.getOrNull()?.takeIf { it.isNotBlank() } ?: kind.name
    } else endpoints.first().let {
        if (it.port == -1) it.host!! else "${it.host}:${it.port}"
    }
    private var endpoint = endpoints.first()
    private val sessionMutex = Mutex()
    private var sessionToken: String? = null
    private val programmeMutex = Mutex()
    @Volatile private var programmeCache: ProgrammeCache? = null
    /** When the cached guide of this portal was fetched (the age that counts for refreshing), or null. */
    val programmeFetchedAt: Long? get() = programmeCache?.fetchedAt

    /** The User-Agent of this source (its own, empty: the general one is used). */
    private fun agent(): String? = PortalLogins.of(sourceAddress, mac)?.userAgent?.takeIf { it.isNotBlank() }

    suspend fun openSession(): String = sessionMutex.withLock {
        UserAgents.register(if (kind == SourceKind.STALKER) sourceAddress else sourceTarget(sourceAddress), agent())
        sessionToken ?: withContext(Dispatchers.IO) {
            when (kind) {
                SourceKind.STALKER -> authenticate()
                SourceKind.XTREAM -> { subscriptionExpiry = requireNotNull(xtream).signIn(); "xtream" }
                SourceKind.M3U -> "m3u"
            }
        }.also { sessionToken = it }
    }

    @Volatile
    var subscriptionExpiry: LocalDate? = null
        private set

    suspend fun loadSubscriptionExpiry(token: String): LocalDate? = withContext(Dispatchers.IO) {
        if (kind != SourceKind.STALKER) return@withContext subscriptionExpiry
        subscriptionExpiry ?: sequenceOf("account_info" to "get_main_info", "stb" to "get_main_info")
            .firstNotNullOfOrNull { (type, action) ->
                val account = try {
                    request(type, action, token) as? JSONObject
                } catch (error: kotlinx.coroutines.CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
                account?.let { subscriptionDate(it, allowDateInPhoneField = true) }
            }?.also { subscriptionExpiry = it }
    }

    suspend fun loadCatalog(
        section: PortalSection,
        token: String,
        page: Int = 1,
        previous: PortalCatalog? = null,
        category: String = "*",
        search: String? = null
    ): PortalCatalog = withContext(Dispatchers.IO) {
        require(section != PortalSection.LIVE)
        when (kind) {
            SourceKind.XTREAM -> return@withContext requireNotNull(xtream).catalog(section, category).let { catalog ->
                if (search.isNullOrBlank()) catalog else catalog.copy(titles = catalog.titles.filter { it.name.contains(search, ignoreCase = true) })
            }
            SourceKind.M3U -> return@withContext M3uSource.titles(playlist(), section)
                .filter { category == "*" || it.categoryId == category }
                .filter { search.isNullOrBlank() || it.name.contains(search, ignoreCase = true) }
                .let { PortalCatalog(it, it.size, null) }
            SourceKind.STALKER -> Unit
        }
        val response = request(
            section.type, "get_ordered_list", token,
            buildMap {
                put("category", category)
                put("p", page.toString())
                if (search != null) put("search", search)
            }
        )
        val entries = entriesFrom(response)
        val newTitles = buildList {
            for (index in 0 until entries.length()) {
                val entry = entries.optJSONObject(index) ?: continue
                val title = entry.text("name", "title") ?: continue
                add(PortalTitle(
                    name = title,
                    id = entry.text("id", "movie_id", "stream_id"),
                    command = entry.text("cmd", "command"),
                    categoryId = entry.text("category_id", "genre_id"),
                    categoryName = entry.text("category_name", "group_title", "genre_name"),
                    poster = entry.text("screenshot_uri", "cover", "movie_image", "stream_icon", "logo")
                        ?.let(::resolveLogo),
                    year = entry.text("year", "release_year")?.toIntOrNull()
                        ?: entry.text("release_date", "releasedate")?.take(4)?.toIntOrNull(),
                    addedAt = entry.text("added", "added_at", "created_at", "date_added", "upload_date")
                        ?.let(::catalogTimestamp),
                    description = entry.text("description", "plot", "about", "overview"),
                    imdbId = entry.text("imdb_id", "imdb"),
                    tmdbId = entry.text("tmdb_id", "tmdb"),
                    popularity = entry.text("popularity", "views", "view_count", "votes", "rating_count", "imdb_votes")
                        ?.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0 },
                    service = entry.text("platform", "provider", "service", "network", "studio")
                ))
            }
        }
        check(entries.length() == 0 || newTitles.isNotEmpty())
        val total = (response as? JSONObject)?.optInt("total_items", -1)
            ?.takeIf { it >= entries.length() } ?: previous?.total
        val titles = previous?.titles.orEmpty() + newTitles
        val hasMore = newTitles.isNotEmpty() && (total == null || titles.size < total)
        PortalCatalog(titles, total, if (hasMore) page + 1 else null, previous?.groups.orEmpty())
    }

    suspend fun loadCatalogGroups(section: PortalSection, token: String): List<PortalGroup> =
        withContext(Dispatchers.IO) {
            if (kind == SourceKind.XTREAM) return@withContext requireNotNull(xtream).groups(section)
            if (kind == SourceKind.M3U) return@withContext M3uSource.titles(playlist(), section)
                .map { PortalGroup(it.categoryId ?: "-", it.categoryName ?: "Ohne Kategorie") }.distinctBy { it.id }
            val entries = entriesFrom(request(section.type, "get_categories", token))
            buildList {
                for (index in 0 until entries.length()) {
                    val row = entries.optJSONObject(index) ?: continue
                    val id = row.text("id", "category_id") ?: continue
                    val name = row.text("title", "name") ?: continue
                    if (id != "*") add(PortalGroup(id, name, row.text("country_code", "country")))
                }
            }.distinctBy { it.id }
        }

    suspend fun loadSeasons(series: PortalTitle, token: String): List<PortalSeason> =
        withContext(Dispatchers.IO) {
            if (kind == SourceKind.XTREAM) return@withContext requireNotNull(xtream).seasons(series)
            if (kind == SourceKind.M3U) return@withContext M3uSource.seasons(playlist(), series)
            val id = series.id ?: return@withContext emptyList()
            val result = linkedMapOf<String, PortalSeason>()
            var rows = 0
            for (page in 1..50) {
                coroutineContext.ensureActive()
                val response = request(
                    "series", "get_ordered_list", token,
                    mapOf("movie_id" to id, "p" to page.toString())
                )
                val entries = entriesFrom(response)
                if (entries.length() == 0) break
                val previousSize = result.values.sumOf { it.episodes.size }
                for (index in 0 until entries.length()) {
                    val entry = entries.optJSONObject(index) ?: continue
                    val seasonTitle = entry.text("season_name", "name", "title") ?: series.name
                    val seasonNumber = entry.text("season_number", "season_num", "season")?.toIntOrNull()
                        ?: seasonNumberPattern.find(seasonTitle)?.groupValues?.get(1)?.toIntOrNull()
                    val key = seasonNumber?.toString() ?: entry.text("season_id") ?: seasonTitle
                    val command = entry.text("cmd", "command")
                    val episodeRows = entry.optJSONArray("series") ?: entry.optJSONArray("episodes")
                    val episodes = buildList {
                        if (episodeRows == null) {
                            if (command != null) add(PortalTitle(
                                seasonTitle,
                                id = entry.text("id", "episode_id"),
                                command = command,
                                episode = entry.text("episode", "episode_number"),
                                poster = entry.text("screenshot_uri", "screenshot", "cover", "movie_image", "stream_icon", "logo")?.let(::resolveLogo),
                                description = entry.text("description", "plot", "about", "overview"),
                                timing = entry.episodeTiming()
                            ))
                        } else for (offset in 0 until episodeRows.length()) {
                            val episodeRow = episodeRows.optJSONObject(offset)
                            if (episodeRow != null) {
                                val link = episodeRow.text("cmd", "command") ?: command ?: continue
                                add(PortalTitle(
                                    episodeRow.text("name", "title") ?: seasonTitle,
                                    id = episodeRow.text("id", "episode_id"),
                                    command = link,
                                    episode = episodeRow.text("episode", "episode_number", "number")
                                        ?: (offset + 1).toString(),
                                    poster = episodeRow.text("screenshot_uri", "screenshot", "cover", "movie_image", "stream_icon", "logo")?.let(::resolveLogo),
                                    description = episodeRow.text("description", "plot", "about", "overview"),
                                    timing = episodeRow.episodeTiming()
                                ))
                            } else if (command != null) {
                                val episode = episodeRows.optString(offset)
                                if (episode.isNotBlank()) add(PortalTitle(
                                    seasonTitle, command = command, episode = episode
                                ))
                            }
                        }
                    }
                    if (episodes.isEmpty()) continue
                    val previous = result[key]
                    val title = previous?.title ?: PortalTitle(
                        name = seasonTitle,
                        poster = entry.text("screenshot_uri", "cover", "movie_image", "logo")
                            ?.let(::resolveLogo) ?: series.poster,
                        year = entry.text("year", "release_year")?.toIntOrNull(),
                        description = entry.text("description", "plot", "about", "overview")
                    )
                    result[key] = PortalSeason(
                        seasonNumber, title, (previous?.episodes.orEmpty() + episodes).distinct()
                    )
                }
                rows += entries.length()
                val total = (response as? JSONObject)?.optInt("total_items", -1) ?: -1
                if (result.values.sumOf { it.episodes.size } == previousSize || (total >= 0 && rows >= total)) break
            }
            result.values.sortedBy { it.number ?: Int.MAX_VALUE }
        }

    suspend fun loadGenres(token: String): Map<String, String> = withContext(Dispatchers.IO) {
        if (kind == SourceKind.XTREAM) return@withContext requireNotNull(xtream).genres()
        if (kind == SourceKind.M3U) return@withContext M3uSource.parse(playlist()).second
        val entries = entriesFrom(request("itv", "get_genres", token))
        buildMap {
            for (index in 0 until entries.length()) {
                val genre = entries.optJSONObject(index) ?: continue
                val id = genre.optString("id")
                val title = genre.optString("title")
                if (id.isNotBlank() && id != "*" && title.isNotBlank()) put(id, title)
            }
        }
    }

    suspend fun loadChannels(
        token: String,
        onProgress: suspend (Int, Int?) -> Unit
    ): ChannelImport = withContext(Dispatchers.IO) {
        if (kind == SourceKind.XTREAM) return@withContext ChannelImport(requireNotNull(xtream).channels())
        if (kind == SourceKind.M3U) {
            val text = playlist()
            guideUrl = M3uSource.guideUrl(text)
            return@withContext ChannelImport(M3uSource.parse(text).first)
        }
        val allChannels = try {
            streamChannels(token, onProgress)
        } catch (error: Exception) {
            if (error is PortalRequestException && error.status in listOf(401, 403) || error is PortalUnreachableException) throw error
            emptyList()
        }
        if (allChannels.isNotEmpty()) return@withContext ChannelImport(allChannels)

        var emptyConfirmed = false
        for (genre in listOf("*", "0", null)) {
            coroutineContext.ensureActive()
            val result = try {
                loadChannelPages(token, genre, onProgress)
            } catch (error: PortalRequestException) {
                if (error.status in listOf(401, 403)) throw error
                null
            } catch (error: PortalUnreachableException) {
                // The server stopped answering: the other loading ways would only wait again.
                throw error
            } catch (_: Exception) {
                coroutineContext.ensureActive()
                null
            } ?: continue
            if (result.channels.isNotEmpty()) return@withContext result
            emptyConfirmed = true
        }
        if (emptyConfirmed) ChannelImport(emptyList()) else throw PortalChannelListException()
    }

    private suspend fun loadChannelPages(
        token: String,
        genre: String?,
        onProgress: suspend (Int, Int?) -> Unit
    ): ChannelImport {
        val channels = mutableListOf<StalkerChannel>()
        var scanned = 0
        val seenPages = mutableSetOf<List<Pair<String, String>>>()
        try {
            for (page in 1..10_000) {
                kotlin.coroutines.coroutineContext.ensureActive()
                val parameters = mutableMapOf("p" to page.toString(), "fav" to "0")
                if (genre != null) parameters["genre"] = genre
                val response = request("itv", "get_ordered_list", token, parameters)
                val entries = entriesFrom(response)
                val total = (response as? JSONObject)?.optInt("total_items", -1) ?: -1
                if (entries.length() == 0) {
                    check(total <= scanned && (scanned > 0 || total == 0))
                    check(scanned == 0 || channels.isNotEmpty())
                    return ChannelImport(channels)
                }
                val parsed = parseChannels(entries)
                check(parsed.isNotEmpty())
                check(seenPages.add(parsed.map { it.name to it.command }))
                scanned += entries.length()
                channels += parsed
                onProgress(channels.size, total.takeIf { it >= scanned })
                if (total >= 0 && scanned >= total) return ChannelImport(channels)
            }
        } catch (error: Exception) {
            kotlin.coroutines.coroutineContext.ensureActive()
            if (channels.isEmpty()) throw error
        }
        return ChannelImport(channels, partial = true)
    }

    private suspend fun streamChannels(
        token: String,
        onProgress: suspend (Int, Int?) -> Unit
    ): List<StalkerChannel> {
        val channels = mutableListOf<StalkerChannel>()
        portalChannelStream(requestUrl("itv", "get_all_channels"), mac, token) { row ->
            val channel = parseChannel(row)
            if (channel != null) {
                channels.add(channel)
                if (channels.size % 250 == 0) onProgress(channels.size, null)
            }
        }
        return channels
    }

    private fun entriesFrom(response: Any): JSONArray = when (response) {
        is JSONArray -> response
        is JSONObject -> {
            if (response.has("data")) returnEntries(response.get("data"))
            else returnEntries(response)
        }
        else -> error("Invalid channel list")
    }

    private fun returnEntries(value: Any): JSONArray = when (value) {
        is JSONArray -> value
        is JSONObject -> JSONArray().apply {
            for (key in value.keys()) {
                if (key.toLongOrNull() != null) put(value.get(key))
            }
            check(length() > 0 || value.length() == 0)
        }
        else -> error("Invalid channel list")
    }

    private fun parseChannels(entries: JSONArray): List<StalkerChannel> = buildList {
        for (index in 0 until entries.length()) {
            val entry = entries.optJSONObject(index) ?: continue
            parseChannel(entry)?.let { add(it) }
        }
    }

    private fun parseChannel(entry: JSONObject): StalkerChannel? {
        val name = entry.text("name", "title") ?: return null
        val command = entry.text("cmd", "command")
            ?: entry.optJSONObject("cmds")?.text("cmd")
            ?: entry.optJSONArray("cmds")?.optJSONObject(0)?.text("cmd")
            ?: return null
        return StalkerChannel(
            name = name,
            command = command,
            genreId = entry.text("tv_genre_id", "genre_id", "category_id"),
            genreName = entry.text("group_title", "genre_name"),
            id = entry.text("id", "ch_id", "stream_id"),
            logo = entry.text("logo", "logo_url", "stream_icon")?.let(::resolveLogo),
            direct = entry.text("use_http_tmp_link") == "0" &&
                listOf("wowza_tmp_link", "use_load_balancing", "nginx_secure_link").all {
                    entry.text(it) in listOf(null, "0")
                },
            epgIdentity = entry.text("tvg_id", "tvg-id", "xmltv_id"),
            number = entry.text("number", "num", "channel_number")?.toLongOrNull()?.takeIf { it > 0 }
        )
    }

    private fun resolveLogo(value: String): String? {
        if (value.isBlank()) return null
        val uri = try {
            endpoint.resolve(value.trim().replace(" ", "%20"))
        } catch (_: IllegalArgumentException) {
            return null
        }
        return uri.takeIf {
            it.scheme in listOf("http", "https") && it.host != null && it.userInfo == null
        }?.toString()
    }

    suspend fun invalidateProgrammeCache() = programmeMutex.withLock { programmeCache = null }

    suspend fun loadProgramme(
        channel: StalkerChannel,
        token: String,
        periodHours: Int = 24,
        refreshHours: Int = 6
    ): List<PortalProgramme> =
        withContext(Dispatchers.IO) {
            if (kind == SourceKind.XTREAM) return@withContext runCatching { requireNotNull(xtream).programme(channel) }.getOrDefault(emptyList())
            if (kind == SourceKind.M3U) return@withContext emptyList()
            val id = channel.id ?: return@withContext emptyList()
            val cached = bulkSchedules(token, periodHours, refreshHours)
            cached.byChannelId[id]?.takeIf { it.isNotEmpty() }?.let { return@withContext it }

            // Some Stalker installations do not implement get_epg_info. Keep
            // their short guide as a compatibility fallback.
            parseProgrammeRows(entriesFrom(
                request("itv", "get_short_epg", token, mapOf("ch_id" to id, "size" to "100"))
            ))
        }

    /** The whole guide of the portal (channel id to programmes), cached like [loadProgramme]. */
    suspend fun allProgrammes(token: String, periodHours: Int = 24, refreshHours: Int = 6): Map<String, List<PortalProgramme>> =
        withContext(Dispatchers.IO) { if (kind != SourceKind.STALKER) emptyMap() else bulkSchedules(token, periodHours, refreshHours).byChannelId }

    private suspend fun bulkSchedules(token: String, periodHours: Int, refreshHours: Int): ProgrammeCache {
        val now = currentTimeMillis()
        val maxAge = if (refreshHours > 0) refreshHours * 3_600_000L else Long.MAX_VALUE
        return programmeMutex.withLock {
            // A failed or empty answer was kept for the whole refresh interval (6 h): the guide then
            // stayed thin until it was refreshed by hand. Now it is asked again after 10 minutes.
            programmeCache?.takeIf {
                it.periodHours == periodHours && now - it.fetchedAt in 0..(if (it.incomplete) minOf(maxAge, INCOMPLETE_EPG_RETRY_MS) else maxAge)
            } ?: run {
                var failed = false
                val schedules = try {
                    parseProgrammeSchedules(request(
                        "itv", "get_epg_info", token, mapOf("period" to periodHours.toString())
                    ))
                } catch (error: kotlinx.coroutines.CancellationException) {
                    throw error
                } catch (_: Exception) {
                    failed = true
                    emptyMap()
                }
                ProgrammeCache(periodHours, now, schedules, failed || schedules.isEmpty()).also { programmeCache = it }
            }
        }
    }

    private fun parseProgrammeSchedules(response: Any): Map<String, List<PortalProgramme>> {
        val root = response as? JSONObject ?: return emptyMap()
        val channels = root.optJSONObject("data") ?: root
        val result = linkedMapOf<String, List<PortalProgramme>>()
        val keys = channels.keys()
        while (keys.hasNext()) {
            val channelId = keys.next()
            val value = channels.opt(channelId)
            val rows = (value as? JSONArray) ?: (value as? JSONObject)?.optJSONArray("data") ?: continue
            val programmes = parseProgrammeRows(rows)
            if (programmes.isNotEmpty()) result[channelId] = programmes
        }
        return result
    }

    private fun parseProgrammeRows(entries: JSONArray): List<PortalProgramme> = buildList {
        for (index in 0 until entries.length()) {
            val entry = entries.optJSONObject(index) ?: continue
            val title = entry.text("name", "title") ?: continue
            add(PortalProgramme(
                decodeProgrammeText(title),
                portalProgrammeTime(entry.text("start_timestamp", "start", "time")),
                portalProgrammeTime(entry.text("stop_timestamp", "end_timestamp", "stop", "time_to")),
                entry.text("descr", "description", "plot")?.let(::decodeProgrammeText)
            ))
        }
    }

    // The stream host gets the source's User-Agent too (streams often come from another server).
    suspend fun resolve(channel: StalkerChannel, token: String): String =
        resolveStream(channel, token).also { UserAgents.register(it, agent()) }

    private suspend fun resolveStream(channel: StalkerChannel, token: String): String {
        if (channel.direct) {
            val direct = runCatching { portalUriOrNull(cleanPlaybackCommand(channel.command)) }.getOrNull()
            if (direct?.scheme in listOf("http", "https") && direct?.host != null &&
                direct.host!!.lowercase() !in setOf("localhost", "127.0.0.1", "0.0.0.0", "[::1]")
            ) return direct.toASCIIString()
        }
        return resolveLink("itv", channel.command, "", token)
    }

    suspend fun resolveVod(title: PortalTitle, token: String): String = resolveVodLink(title, token).also { UserAgents.register(it, agent()) }

    private suspend fun resolveVodLink(title: PortalTitle, token: String): String =
        // Xtream films and episodes have their link already.
        if (kind != SourceKind.STALKER) requireNotNull(title.command)
        else resolveLink("vod", requireNotNull(title.command), title.episode.orEmpty(), token)

    private suspend fun resolveLink(
        type: String,
        command: String,
        episode: String,
        token: String
    ): String = withContext(Dispatchers.IO) {
        val response = request(
            type, "create_link", token,
            mapOf(
                "cmd" to command,
                "series" to episode,
                "forced_storage" to "",
                "disable_ad" to "0",
                "download" to "0"
            )
        )
        val link = when (response) {
            is JSONObject -> {
                val error = response.opt("error")
                check(error == null || error == JSON_NULL ||
                    error.toString() in setOf("", "0", "false"))
                response.text("cmd", "command", "url") ?: error("Missing playback link")
            }
            is String -> response
            else -> error("Missing playback link")
        }
        val stream = cleanPlaybackCommand(link)
        require(stream.startsWith("/") || stream.startsWith("http://", ignoreCase = true) ||
            stream.startsWith("https://", ignoreCase = true))
        val uri = endpoint.resolve(stream)
        require(uri.scheme in listOf("http", "https") && uri.host != null)
        uri.toASCIIString()
    }

    private suspend fun authenticate(): String {
        var lastFailure: Exception? = null
        for (candidate in (listOf(endpoint) + endpoints).distinct()) {
            try {
                val response = request(
                    "stb", "handshake", parameters = mapOf("token" to "", "prehash" to "false"),
                    target = candidate
                ) as? JSONObject ?: throw PortalHandshakeException()
                val token = response.optString("token")
                if (token.isBlank() || token.any { it.isISOControl() }) {
                    throw PortalHandshakeException()
                }
                // Optional access data (only what is filled in is sent): an account ("do_auth") and the
                // serial number and device ids of the box the subscription is bound to.
                val access = PortalLogins.of(loginAddress, mac)
                if (access != null && access.login.isNotBlank()) {
                    val auth = request(
                        "stb", "do_auth", token, mapOf(
                            "login" to access.login, "password" to access.password,
                            "device_id" to access.deviceId, "device_id2" to access.deviceId2
                        ).filterValues { it.isNotBlank() }, target = candidate
                    )
                    if (auth == false) throw PortalAuthenticationException()
                }
                val profileParameters = if (access == null) emptyMap() else mapOf(
                    "sn" to access.serial, "device_id" to access.deviceId, "device_id2" to access.deviceId2
                ).filterValues { it.isNotBlank() }
                val profile = request("stb", "get_profile", token, profileParameters, target = candidate) as? JSONObject
                if (profile?.optInt("blocked", 0) == 1 || profile?.optBoolean("blocked") == true) {
                    throw PortalAuthenticationException()
                }
                subscriptionExpiry = profile?.let(::subscriptionDate)
                endpoint = candidate
                return token
            } catch (error: Exception) {
                if (error is PortalAuthenticationException || error is PortalUnreachableException) throw error
                if (lastFailure is PortalHandshakeException && error is PortalRequestException &&
                    error.status == 404
                ) continue
                lastFailure = error
            }
        }
        val failure = lastFailure ?: throw PortalHandshakeException()
        if (failure is PortalRequestException && failure.status in listOf(401, 403)) {
            throw PortalAuthenticationException()
        }
        throw failure
    }

    private fun requestUrl(
        type: String,
        action: String,
        parameters: Map<String, String> = emptyMap(),
        target: PortalUri = endpoint
    ): String {
        val query = (mapOf("type" to type, "action" to action, "JsHttpRequest" to "1-xml") +
            parameters).entries.joinToString("&") { (key, value) -> "$key=${formEncode(value)}" }
        return "$target?$query"
    }

    private suspend fun request(
        type: String,
        action: String,
        token: String? = null,
        parameters: Map<String, String> = emptyMap(),
        target: PortalUri = endpoint
    ): Any {
        val answer = portalHttpRequest(requestUrl(type, action, parameters, target), mac, token)
        val status = answer.status
        if (action == "create_link" && status in listOf(301, 302, 303, 307, 308)) {
            val location = answer.location ?: throw PortalRequestException(status)
            return target.resolve(location).toASCIIString()
        }
        if (status != 200) throw PortalRequestException(status)
        val response = JSONObject(answer.body.orEmpty())
        return if (response.has("js")) response.get("js") else response
    }

    private fun endpointsFor(address: String): List<PortalUri> {
        val uri = portalUriOrNull(address) ?: throw InvalidPortalAddressException()
        if (uri.scheme !in listOf("http", "https") || uri.host == null ||
            uri.userInfo != null || uri.query != null || uri.fragment != null
        ) throw InvalidPortalAddressException()
        val path = uri.path.orEmpty().trimEnd('/').removeSuffix("/index.html").removeSuffix("/c")
        val paths = when {
            path.endsWith(".php") -> listOf(path)
            path.endsWith("/stalker_portal") -> listOf("$path/server/load.php", "$path/portal.php")
            else -> listOf("$path/portal.php", "$path/server/load.php", "$path/stalker_portal/server/load.php")
        }
        return paths.map { portalUriOf(uri.scheme, uri.authority, it) }
    }
}

internal fun subscriptionDate(data: JSONObject, allowDateInPhoneField: Boolean = false): LocalDate? {
    val fields = listOf(
        "expire_billing_date", "end_date", "expiration_date", "exp_date", "expire_date", "expires_at",
        "expired_at", "valid_until", "subscription_end", "subscription_expiration", "expiration", "expires"
    )
    val sections = listOf(data) + listOf("account", "subscription", "user_info").mapNotNull(data::optJSONObject)
    return sections.firstNotNullOfOrNull { section ->
        val phoneDate = if (allowDateInPhoneField) {
            parseSparklePortalDate(section.optString("phone"))
                ?: section.optString("phone").trim().takeIf { it.isNotEmpty() }?.let(::parsePortalExpiry)
        } else null
        phoneDate ?: fields.firstNotNullOfOrNull { parsePortalExpiry(section.optString(it)) }
    }
}

internal fun cleanPlaybackCommand(command: String): String = command.trim()
    .replaceFirst(Regex("^(?:ffmpeg|ffrt|auto|ffplay)\\s+", RegexOption.IGNORE_CASE), "")
    .removeSurrounding("\"")
    .removeSurrounding("'")

internal fun JSONObject.text(vararg names: String): String? = names.firstNotNullOfOrNull { name ->
    opt(name)?.takeUnless { it == JSON_NULL }?.toString()?.trim()?.takeIf { it.isNotEmpty() }
}

internal val channelTextFields = setOf(
    "name", "title", "cmd", "command", "tv_genre_id", "genre_id", "category_id",
    "group_title", "genre_name", "id", "ch_id", "stream_id", "logo", "logo_url", "stream_icon",
    "use_http_tmp_link", "wowza_tmp_link", "use_load_balancing", "nginx_secure_link",
    "tvg_id", "tvg-id", "xmltv_id", "number", "num", "channel_number"
)
private val seasonNumberPattern =
    Regex("(?i)\\b(?:staffel|season|saison|temporada|seizoen|s)[ ._-]*0*(\\d{1,4})\\b")

/** A failed or empty guide answer is asked for again after this long (not after the full interval). */
const val INCOMPLETE_EPG_RETRY_MS = 10 * 60_000L

/** Intro and credits marks some portals send with an episode. */
fun JSONObject.episodeTiming(): EpisodeTiming {
    fun position(vararg fields: String): Long? {
        val containers = listOfNotNull(optJSONObject("markers"), this, optJSONObject("info"))
        for (field in fields) for (container in containers) {
            val ms = container.optDouble("${field}_ms")
            if (ms.isFinite() && ms in 0.0..86_400_000.0) return ms.toLong()
            val seconds = container.optDouble(field)
            if (seconds.isFinite() && seconds in 0.0..86_400.0) return (seconds * 1_000).toLong()
        }
        return null
    }
    return EpisodeTiming(
        position("intro_start", "intro_start_seconds"),
        position("intro_end", "intro_end_seconds"),
        position("credits_start", "outro_start")
    )
}
