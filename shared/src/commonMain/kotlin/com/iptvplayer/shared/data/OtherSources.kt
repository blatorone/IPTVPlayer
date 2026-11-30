package com.iptvplayer.shared.data

import kotlinx.datetime.LocalDate

/*
 * Sources besides the Stalker portals. They are saved like a portal (SavedPortal) with an address
 * that names their kind: "xtream+http://host:port" (user name and password in PortalLogins) and
 * "m3u+https://…" or "m3u+file://…" (a playlist kept on the device). Their channels play straight
 * from their links (StalkerChannel.direct), so merging, categories, stream choice and the switch to
 * another source work as for the portals.
 */

enum class SourceKind { STALKER, XTREAM, M3U }

fun sourceKind(address: String): SourceKind = when {
    address.startsWith("xtream+", ignoreCase = true) -> SourceKind.XTREAM
    address.startsWith("m3u+", ignoreCase = true) -> SourceKind.M3U
    else -> SourceKind.STALKER
}

/** The real address of a source (without the kind in front). */
fun sourceTarget(address: String): String =
    if (sourceKind(address) == SourceKind.STALKER) address else address.substringAfter('+')

/**
 * Xtream and M3U have no MAC; a fixed, locally administered one keeps the portal identity working
 * (Xtream: one per user name, so two accounts on one server stay apart).
 */
fun sourcePseudoMac(seed: String): String {
    val hash = sha256Hex(seed.encodeToByteArray())
    return "02:" + (0 until 5).joinToString(":") { hash.substring(it * 2, it * 2 + 2).uppercase() }
}

/** An Xtream Codes account: player_api.php, streams as fixed links. */
class XtreamSource(private val base: String, private val user: String, private val password: String) {
    private fun api(action: String? = null, extra: String = ""): String =
        "$base/player_api.php?username=${formEncode(user)}&password=${formEncode(password)}" +
            (action?.let { "&action=$it" } ?: "") + extra

    private suspend fun json(url: String): Any {
        val text = sourceText(url).trim()
        return if (text.startsWith("[")) JSONObject("{\"list\":$text}").getJSONArray("list") else JSONObject(text)
    }

    private fun rows(answer: Any): List<JSONObject> = when (answer) {
        is JSONArray -> (0 until answer.length()).mapNotNull { answer.optJSONObject(it) }
        else -> emptyList()
    }

    /** Signs in; the account's end date when given. Throws PortalAuthenticationException when refused. */
    suspend fun signIn(): LocalDate? {
        val info = (json(api()) as? JSONObject)?.optJSONObject("user_info") ?: throw PortalHandshakeException()
        if (info.optInt("auth", 1) == 0 || info.optString("status").equals("Disabled", true) ||
            info.optString("status").equals("Banned", true)
        ) throw PortalAuthenticationException()
        val end = info.optString("exp_date").toLongOrNull() ?: return null
        return runCatching { LocalDate.fromEpochDays((end / 86_400).toInt()) }.getOrNull()
    }

    suspend fun genres(): Map<String, String> = rows(json(api("get_live_categories")))
        .mapNotNull { row -> row.text("category_id")?.let { it to (row.text("category_name") ?: it) } }.toMap()

    suspend fun channels(): List<StalkerChannel> {
        val genres = genres()
        return rows(json(api("get_live_streams"))).mapIndexedNotNull { index, row ->
            val id = row.text("stream_id") ?: return@mapIndexedNotNull null
            val category = row.text("category_id")
            StalkerChannel(
                name = row.text("name") ?: return@mapIndexedNotNull null,
                command = "$base/live/${pathPart(user)}/${pathPart(password)}/$id.ts",
                genreId = category, genreName = category?.let(genres::get),
                id = id, logo = row.text("stream_icon"), direct = true,
                epgIdentity = row.text("epg_channel_id"),
                number = row.text("num")?.toLongOrNull() ?: (index + 1L)
            )
        }
    }

    suspend fun groups(section: PortalSection): List<PortalGroup> = rows(json(api(
        if (section == PortalSection.SERIES) "get_series_categories" else "get_vod_categories"
    ))).mapNotNull { row -> row.text("category_id")?.let { PortalGroup(it, row.text("category_name") ?: it) } }

    suspend fun catalog(section: PortalSection, category: String): PortalCatalog {
        val filter = if (category == "*" || category.isBlank()) "" else "&category_id=${formEncode(category)}"
        val titles = if (section == PortalSection.SERIES) {
            rows(json(api("get_series", filter))).mapNotNull { row ->
                PortalTitle(
                    name = row.text("name") ?: return@mapNotNull null,
                    id = row.text("series_id"), command = row.text("series_id"),
                    categoryId = row.text("category_id"), poster = row.text("cover"),
                    year = row.text("releaseDate", "release_date", "year")?.take(4)?.toIntOrNull(),
                    description = row.text("plot"), tmdbId = row.text("tmdb", "tmdb_id"),
                    popularity = row.text("rating")?.toDoubleOrNull()
                )
            }
        } else {
            rows(json(api("get_vod_streams", filter))).mapNotNull { row ->
                val id = row.text("stream_id") ?: return@mapNotNull null
                val extension = row.text("container_extension") ?: "mp4"
                PortalTitle(
                    name = row.text("name") ?: return@mapNotNull null,
                    id = id, command = "$base/movie/${pathPart(user)}/${pathPart(password)}/$id.$extension",
                    categoryId = row.text("category_id"), poster = row.text("stream_icon"),
                    year = row.text("year", "releaseDate")?.take(4)?.toIntOrNull(),
                    addedAt = row.text("added")?.toLongOrNull()?.times(1000),
                    tmdbId = row.text("tmdb", "tmdb_id"), popularity = row.text("rating")?.toDoubleOrNull()
                )
            }
        }
        return PortalCatalog(titles, titles.size, null)
    }

    suspend fun seasons(series: PortalTitle): List<PortalSeason> {
        val id = series.id ?: return emptyList()
        val answer = json(api("get_series_info", "&series_id=${formEncode(id)}")) as? JSONObject ?: return emptyList()
        val episodes = answer.optJSONObject("episodes") ?: return emptyList()
        return episodes.keys().asSequence().toList().sortedBy { it.toIntOrNull() ?: Int.MAX_VALUE }.map { season ->
            val list = episodes.optJSONArray(season)
            val items = (0 until (list?.length() ?: 0)).mapNotNull { list?.optJSONObject(it) }.mapNotNull { row ->
                val episodeId = row.text("id") ?: return@mapNotNull null
                val extension = row.text("container_extension") ?: "mp4"
                val info = row.optJSONObject("info")
                PortalTitle(
                    name = row.text("title") ?: "${series.name} $season",
                    id = episodeId, command = "$base/series/${pathPart(user)}/${pathPart(password)}/$episodeId.$extension",
                    episode = row.text("episode_num"), poster = info?.text("movie_image") ?: series.poster,
                    description = info?.text("plot")
                )
            }
            PortalSeason(season.toIntOrNull(), PortalTitle("${series.name} – $season", id = "${series.id}:$season", poster = series.poster), items)
        }
    }

    /** The short guide of one channel (titles and descriptions come base64-encoded). */
    suspend fun programme(channel: StalkerChannel): List<PortalProgramme> {
        val id = channel.id ?: return emptyList()
        val answer = json(api("get_short_epg", "&stream_id=${formEncode(id)}&limit=50")) as? JSONObject ?: return emptyList()
        val listings = answer.optJSONArray("epg_listings") ?: return emptyList()
        return (0 until listings.length()).mapNotNull { listings.optJSONObject(it) }.mapNotNull { row ->
            PortalProgramme(
                decodeBase64Text(row.text("title")) ?: return@mapNotNull null,
                row.text("start_timestamp")?.toLongOrNull(), row.text("stop_timestamp")?.toLongOrNull(),
                decodeBase64Text(row.text("description"))
            )
        }
    }
}

/** An M3U playlist: channels with group (category), logo and guide id. */
object M3uSource {
    /** Where an entry belongs: films and episodes by their link (…/movie/…, …/series/…, video files), else Live-TV. */
    fun sectionOf(link: String): PortalSection {
        val path = link.substringBefore('?').lowercase()
        return when {
            "/series/" in path -> PortalSection.SERIES
            "/movie/" in path || "/movies/" in path -> PortalSection.MOVIES
            path.substringAfterLast('.', "") in setOf("mp4", "mkv", "avi", "mov", "m4v", "wmv") -> PortalSection.MOVIES
            else -> PortalSection.LIVE
        }
    }

    /** The films or episodes of a playlist as titles (category = group). */
    fun titles(text: String, section: PortalSection): List<PortalTitle> {
        val items = entries(text).filter { sectionOf(it.command) == section }
        if (section != PortalSection.SERIES) return items.map {
            PortalTitle(it.name, id = it.id, command = it.command, categoryId = it.genreId ?: "-", categoryName = it.genreName, poster = it.logo)
        }
        // Every episode is an entry of its own ("Serie S01E02"): one title per series, its episodes as seasons.
        return items.groupBy { episodeOf(it.name).first }.map { (name, episodes) ->
            val first = episodes.first()
            PortalTitle(name, id = "m3useries:$name", categoryId = first.genreId ?: "-", categoryName = first.genreName, poster = first.logo)
        }
    }

    /** The seasons of a series of a playlist (see [titles]). */
    fun seasons(text: String, series: PortalTitle): List<PortalSeason> = entries(text)
        .filter { sectionOf(it.command) == PortalSection.SERIES && episodeOf(it.name).first == series.name }
        .groupBy { episodeOf(it.name).second }
        .entries.sortedBy { it.key }
        .map { (season, episodes) ->
            PortalSeason(season, PortalTitle("${series.name} – $season", id = "${series.id}:$season", poster = series.poster),
                episodes.sortedBy { episodeOf(it.name).third }.map {
                    PortalTitle(it.name, id = it.id, command = it.command, episode = episodeOf(it.name).third.toString(), poster = it.logo ?: series.poster)
                })
        }

    /** Series name, season and episode of "Name S01E02" (without that: the name, season 1, episode 0). */
    fun episodeOf(name: String): Triple<String, Int, Int> {
        val match = Regex("""^(.*?)[\s._-]*[Ss](\d{1,2})\s*[Ee](\d{1,3})""").find(name)
            ?: return Triple(name.trim(), 1, 0)
        return Triple(match.groupValues[1].trim().ifEmpty { name.trim() }, match.groupValues[2].toInt(), match.groupValues[3].toInt())
    }

    /** The guide address a playlist names in its first line (url-tvg or x-tvg-url), if any. */
    fun guideUrl(text: String): String? {
        val header = text.lineSequence().firstOrNull { it.trim().startsWith("#EXTM3U", ignoreCase = true) } ?: return null
        return Regex("""(?:url-tvg|x-tvg-url)="([^"]+)"""", RegexOption.IGNORE_CASE).find(header)?.groupValues?.get(1)
            ?.split(',')?.firstOrNull()?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }
    }

    suspend fun load(url: String): Pair<List<StalkerChannel>, Map<String, String>> = parse(sourceText(url))

    fun parse(text: String): Pair<List<StalkerChannel>, Map<String, String>> {
        val channels = entries(text).filter { sectionOf(it.command) == PortalSection.LIVE }
        return channels to channels.mapNotNull { it.genreId }.distinct().associateWith { it }
    }

    /** Every entry of the playlist (channels, films, episodes). */
    fun entries(text: String): List<StalkerChannel> {
        val channels = mutableListOf<StalkerChannel>()
        var info: String? = null
        for (raw in text.lineSequence()) {
            val line = raw.trim()
            when {
                line.startsWith("#EXTINF", ignoreCase = true) -> info = line
                line.isEmpty() || line.startsWith("#") -> Unit
                info != null -> {
                    val attributes = Regex("""([A-Za-z0-9_-]+)="([^"]*)"""").findAll(info).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    val name = info.substringAfterLast(',').trim().ifEmpty { attributes["tvg-name"].orEmpty() }
                    val group = attributes["group-title"]?.takeIf { it.isNotBlank() }
                    if (name.isNotEmpty()) channels += StalkerChannel(
                        name = name, command = line, genreId = group, genreName = group,
                        id = sha256Hex(line.encodeToByteArray()).take(16), logo = attributes["tvg-logo"]?.takeIf { it.isNotBlank() },
                        direct = true, epgIdentity = attributes["tvg-id"]?.takeIf { it.isNotBlank() },
                        number = attributes["tvg-chno"]?.toLongOrNull() ?: (channels.size + 1L)
                    )
                    info = null
                }
            }
        }
        return channels
    }
}

private fun pathPart(value: String): String = formEncode(value).replace("+", "%20")

private fun decodeBase64Text(value: String?): String? = value?.let {
    runCatching {
        @OptIn(kotlin.io.encoding.ExperimentalEncodingApi::class)
        kotlin.io.encoding.Base64.decode(it).decodeToString()
    }.getOrDefault(it).trim().takeIf(String::isNotEmpty)
}

/** Server, user name and password of an Xtream account. */
class XtreamAccess(val server: String, val user: String, val password: String)

/**
 * A link with the access in it, as providers often send it ("…/get.php?username=…&password=…&type=m3u_plus",
 * "…/player_api.php?username=…", "…/live/user/password/123.ts"): server, user name and password, or null.
 */
fun xtreamAccessOf(link: String): XtreamAccess? {
    val text = link.trim()
    val uri = runCatching { portalUriOrNull(text) }.getOrNull() ?: return null
    val scheme = uri.scheme?.lowercase() ?: return null
    if (scheme != "http" && scheme != "https") return null
    val host = uri.host ?: return null
    val server = "$scheme://$host" + (if (uri.port != -1) ":${uri.port}" else "")
    val query = text.substringAfter('?', "").substringBefore('#')
    val parameters = query.split('&').mapNotNull { part ->
        val key = part.substringBefore('=', "").lowercase()
        if (key.isEmpty()) null else key to decodeQueryPart(part.substringAfter('=', ""))
    }.toMap()
    val user = parameters["username"]
    val password = parameters["password"]
    if (!user.isNullOrBlank() && !password.isNullOrBlank()) return XtreamAccess(server, user, password)
    // A stream link: /live/user/password/123.ts (also /movie/ and /series/).
    val parts = (uri.path ?: "").trim('/').split('/')
    if (parts.size >= 4 && parts[0] in setOf("live", "movie", "series")) return XtreamAccess(server, parts[1], parts[2])
    return null
}

private fun decodeQueryPart(value: String): String = buildString {
    var index = 0
    val bytes = mutableListOf<Byte>()
    fun flush() { if (bytes.isNotEmpty()) { append(bytes.toByteArray().decodeToString()); bytes.clear() } }
    while (index < value.length) {
        val char = value[index]
        if (char == '%' && index + 2 < value.length) {
            val byte = value.substring(index + 1, index + 3).toIntOrNull(16)
            if (byte != null) { bytes += byte.toByte(); index += 3; continue }
        }
        flush()
        append(if (char == '+') ' ' else char)
        index++
    }
    flush()
}
