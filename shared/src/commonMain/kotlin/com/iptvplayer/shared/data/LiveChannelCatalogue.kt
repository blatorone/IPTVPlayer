package com.iptvplayer.shared.data

import com.iptvplayer.shared.normalizeCompatibility
import com.iptvplayer.shared.resources.*
import kotlin.concurrent.Volatile
import org.jetbrains.compose.resources.StringResource



import com.iptvplayer.shared.normalizedLabel


enum class LiveCategory(val label: StringResource, val terms: String) {
    GENERAL(Res.string.live_category_general, "allgemein(?:es)?|general|entertainment|unterhaltung|hauptsender"),
    // Words in the languages of the selectable countries (TR, EN, FR, IT, ES, PL, NL, PT) and well-known
    // stations, so channels without a telling word are sorted too.
    NEWS(Res.string.live_category_news, "news|nachrichten|nachrichtensender|information|info|infos|haber|haberler|actualités|actualites|notizie|noticias|notícias|wiadomości|wiadomosci|nieuws|" +
        "n-?tv|welt(?![ -]?doku)|tagesschau|euronews|cnn|bbc news|sky news|cnbc|bloomberg|al jazeera|france ?24|franceinfo|bfm ?tv|lci|rainews|tgcom ?24|" +
        "habertürk|haberturk|tgrt haber|a haber|trt haber|halk tv|tvn ?24|polsat news"),
    DAZN(Res.string.live_category_dazn, "dazn"),
    MAGENTA(Res.string.live_category_magenta, "magenta[ -]?sport"),
    TENNIS(Res.string.live_category_tennis, "tennis|wimbledon|atp|wta|roland garros"),
    RACING(Res.string.live_category_racing, "motorsport|formula 1|formel 1|f1|motogp|nascar"),
    BASKETBALL(Res.string.live_category_basketball, "basketball|nba|wnba|euroleague"),
    HOCKEY(Res.string.live_category_hockey, "eishockey|ice hockey|nhl"),
    AMERICAN_FOOTBALL(Res.string.live_category_american_football, "american football|nfl"),
    FOOTBALL(Res.string.live_category_football, "fußball|fussball|football|soccer|bundesliga|champions league|premier league|la liga"),
    SPORTS(Res.string.live_category_sports, "sport|sports|sportkanäle|spor|deportes?|desporto|esportes?|sportowy|sport ?1|eurosport ?[12]?|sportdigital|bein( sports?)?|" +
        "s sport|tivibu spor|trt spor|a spor|polsat sport|canal\\+ sport|sky sport"),
    CRIME(Res.string.live_category_crime, "krimi|crime|investigation|polisiye|crimen|policier|giallo|kryminał|kryminal|misdaad|true crime|" +
        "13th street|rtl crime|sky krimi|sky crime|crime ?\\+ ?investigation|investigation discovery"),
    MOVIES(Res.string.live_category_movies, "filme?|filmes|films?|movies?|kino|cinema|cinéma|cine|sinema|serien|series|séries|serie|dizi|seriale|" +
        "sky atlantic|sky cinema|tele ?5|axn|syfy|universal|warner tv|comedy central"),
    KIDS(Res.string.live_category_kids, "kinder|kids|cartoons?|children|jugend|çocuk|cocuk|enfants|jeunesse|bambini|ragazzi|infantil|niños|ninos|dzieci|bajki|kinderen|jeugd|" +
        "kika|ki\\.ka|nickelodeon|nick( jr)?|toggo|disney( channel| junior| jr)?|cartoon network|cartoonito|boomerang|baby ?tv|junior|minika|trt çocuk|gulli|tiji|rai yoyo|rai gulp|clan|teletoon"),
    DOCUMENTARY(Res.string.live_category_documentary, "doku|dokus|dokumentation(?:en)?|documentar(?:y|ies)|documentaire|documentari|documentales|documental|dokument|belgesel|docu|wissen|sky nature|" +
        "discovery|national geographic|nat ?geo|animal planet|history|dmax|n24 doku|welt doku|spiegel ?tv|love nature|curiosity"),
    MUSIC(Res.string.live_category_music, "musik|music|radio|müzik|muzik|musique|musica|música|muzyka|muziek|mtv|vh1|viva|deluxe music|kral( pop)?|power ?türk|power ?turk|number ?one|nrj hits|mcm|trace"),
    REGIONAL(Res.string.live_category_regional, "regional|lokal|local"),
    SHOPPING(Res.string.live_category_shopping, "shopping|teleshopping"),
    RELIGION(Res.string.live_category_religion, "religion|religious|kirche|dini|religione|religión|bibel ?tv|k-tv|ewtn|hope ?tv|gospel|diyanet|god ?tv"),
    SKY(Res.string.live_category_sky, "sky");

    val words = Regex("(?:^|[^\\p{L}\\p{N}])(?:$terms)(?=$|[^\\p{L}\\p{N}])", RegexOption.IGNORE_CASE)
}

data class ChannelDescription(
    val name: String,
    val country: String,
    val category: LiveCategory,
    val qualities: List<String>
) {
    // Read several times per channel while grouping and in the guide; computed once.
    val normalizedName: String by lazy(LazyThreadSafetyMode.PUBLICATION) { normalizedLabel(name) }
    /** The name for merging: spelling variants of one station ("ProSieben", "Pro7", "PRO 7") give the same key. */
    val stationKey: String by lazy(LazyThreadSafetyMode.PUBLICATION) { stationKey(normalizedName) }
}

private val stationKeyDrop = Regex("[^\\p{L}\\p{N}+]")
/** Well-known stations written in several ways; matched against the start of the squeezed name. */
private val stationAliases = listOf(
    Regex("^prosieben") to "pro7",
    Regex("^kabeleins") to "kabel1",
    Regex("^rtl(?:ii|zwei)(?=$|[+\\d])") to "rtl2",
    Regex("^(?:ard)?daserste$") to "ard",
    Regex("^sateins") to "sat1",
    Regex("^rtlnitro") to "nitro",
    Regex("^nickelodeon") to "nick",
    Regex("^nationalgeographic") to "natgeo",
    Regex("^eurosport$") to "eurosport1",
    // "DAZN 1 Bar" (the feed for bars) is DAZN 1; "DAZN 1 Event" and "DAZN Event 1" are an event channel of their own.
    Regex("^dazn(?:(\\d+)bar|bar(\\d+))$") to "dazn",
    Regex("^dazn(?:(\\d+)event|event(\\d+))$") to "daznevent"
)
private val stationWord = Regex("[\\p{L}\\p{N}]+")
/** Single words written in several ways: number words, roman numbers, "und"/"and", a trailing "Fernsehen". */
private val stationWords = mapOf(
    "eins" to "1", "one" to "1", "zwei" to "2", "two" to "2", "ii" to "2", "drei" to "3", "iii" to "3",
    "und" to "", "and" to ""
)
/** Quality marks anywhere after the first word ("ProSieben FHD DE Backup" left of the name parsing). */
private val stationQualityWord = Regex(
    "fhd|hd|sd|uhd|qhd|fullhd|hq|lq|raw|hevc|hdr|hdr10|av1|[hx]26[45]|[248]k|(?:2160|1440|1080|720|576|480)[pi]|(?:25|30|50|60)fps"
)

private val trailingFernsehen = Regex("(?<=[\\p{L}\\p{N}])[^\\p{L}\\p{N}+]+fernsehen$")

private fun unifyStationWords(normalized: String): String {
    val first = stationWord.find(normalized) ?: return normalized
    // The first word stays ("One", "Drei" can be a name of their own).
    return normalized.replace(stationWord) { word ->
        when {
            word.range.first == first.range.first -> word.value
            stationQualityWord.matches(word.value) -> ""
            else -> stationWords[word.value] ?: word.value
        }
    }.replace(trailingFernsehen, "")
}

/**
 * [normalized] (a normalized channel name) without spaces and punctuation, with known spellings of a
 * station unified, so "Sat.1", "SAT 1" and "Sat1" or "ProSieben" and "Pro7" are one channel.
 */
fun stationKey(normalized: String): String {
    val squeezed = unifyStationWords(normalized).replace(stationKeyDrop, "")
    if (squeezed.isEmpty()) return normalized
    for ((pattern, replacement) in stationAliases) {
        val match = pattern.find(squeezed) ?: continue
        // Numbers caught by the pattern follow the replacement ("DAZN 1 Bar" -> "dazn" + "1").
        return replacement + match.groupValues.drop(1).joinToString("") + squeezed.substring(match.range.last + 1)
    }
    return squeezed
}

data class LiveStreamVariant(
    val item: SourceItem<StalkerChannel>,
    val description: ChannelDescription
)

data class LiveChannelGroup(val variants: List<LiveStreamVariant>) {
    // The guide reads description and identity for every channel on each pass (categories,
    // last channel, EPG keys); both depend only on the fixed variants and are kept.
    val description: ChannelDescription by lazy(LazyThreadSafetyMode.PUBLICATION) {
            val first = variants.first().description
            val category = if (variants.any { generalStation.matches(it.description.name) }) {
                LiveCategory.GENERAL
            } else {
                variants.firstOrNull { it.description.category != LiveCategory.GENERAL }
                    ?.description?.category ?: LiveCategory.GENERAL
            }
            first.copy(category = category)
        }
    val identity: String? by lazy(LazyThreadSafetyMode.PUBLICATION) {
        comparisonName(description) ?: channelIdentity(variants.first().item.value)
    }
}

private val whitespaceRun = Regex("\\s+")
private val editionSuffix = Regex("\\+\\s*\\d*$")
private val separatorSegments = Regex("\\s*[|¦┃│]\\s*")
private val leftMarker = Regex("^\\s*(?:[\\[({<【]([^\\])}>】]+)[\\])}>】]|[|¦┃│]\\s*([^|¦┃│]+?)\\s*[|¦┃│])\\s*")
private val rightMarker = Regex("\\s*[\\[({<【]([^\\])}>】]+)[\\])}>】]\\s*$")
private val leadingCode = Regex("^([A-Za-z]{2,3})(?:\\s*[-_:·/]+\\s*|\\s+)(?=\\S)")
// A country code after the name ("ProSieben DE", "ProSieben - DE"); upper case or after a separator mark.
private val trailingCode = Regex("(?:\\s*[-_:·/]+\\s*|\\s+)([A-Za-z]{2,3})$")
// A country written out before the name ("Germany: ProSieben", "DEUTSCHLAND - ZDF"); needs a separator mark.
private val leadingCountryWord = Regex("^(\\p{L}{4,}(?: \\p{L}{2,})?)\\s*[-_:·/]+\\s*(?=\\S)")
/**
 * A flag emoji at the start (two regional indicators, U+1F1E6..U+1F1FF) with the spaces around it:
 * the text up to its end, or null. Written by hand: iOS cannot read the regex form `\x{1F1E6}`.
 */
private fun leadingFlag(text: String): String? {
    var index = 0
    while (index < text.length && text[index].isWhitespace()) index++
    repeat(2) {
        if (index + 1 >= text.length || text[index] != '\uD83C' || text[index + 1] !in '\uDDE6'..'\uDDFF') return null
        index += 2
    }
    while (index < text.length && text[index].isWhitespace()) index++
    return text.substring(0, index)
}
private val qualityOptions =
    // "Ultra" is no quality mark: a channel with "Ultra" in its name stays a channel of its own.
    "FULL[ ._-]*HD\\+?|FHD\\+?|QHD\\+?|HD[ ._-]*PLUS|UHD\\+?|HQ|LQ|(?:25|30|50|60)[ ._-]*FPS|" +
        "(?:(?:REAL|TRUE)[ ._-]+)?[248][ ._-]*K\\+?|(?:2160|1440|1080|720|576|480)[PI](?:[256][0450])?|" +
        "RAW\\+?|HD\\+?|SD\\+?|HEVC|[HX][ ._-]*26[45]|AV1|HDR(?:10\\+?)?|DOLBY[ ._-]*VISION"
private val qualitySuffix = Regex(
    "(?:^|[\\s|_:·/-]+|[\\[(])([\\[(]?\\s*(?:$qualityOptions)\\s*[\\])]?)\\s*$",
    RegexOption.IGNORE_CASE
)
private val qualityPrefix = Regex(
    "^([\\[(]?\\s*(?:$qualityOptions)\\s*[\\])]?)\\s*(?:[|_:·/-]+\\s*|\\s+)(?=\\S)",
    RegexOption.IGNORE_CASE
)
private val trimSeparators = " \t|¦┃│:·_-"
private val generalStation = Regex(
    "pro[ ._-]?(?:sieben|7)(?:[ ._-]*(?:fun|maxx))?|" +
        "das erste|ard|zdf(?:neo)?|rtl(?:[ ._-]*(?:ii|2|up|plus))?|super[ ._-]*rtl|" +
        "sat[ ._-]?1(?:[ ._-]*gold)?|vox(?:[ ._-]*up)?|kabel[ ._-]?(?:eins|1)|" +
        "nitro|tele[ ._-]?5|sixx|3sat|arte",
    RegexOption.IGNORE_CASE
)

// The description depends only on the channel name and provider category; the same names repeat
// across portals and every regrouping (country selection, refresh) would parse them again.
// Portals with ~60 000 channels are common, so the limit lies well above that.
private const val DESCRIPTION_CACHE_LIMIT = 250_000
private val descriptionCache = HashMap<String, ChannelDescription>()
@Volatile private var descriptionCacheDirty = false

fun describeChannel(channel: StalkerChannel, providerCategory: String?): ChannelDescription {
    val key = channel.name + '\u0000' + providerCategory.orEmpty()
    synchronizedBlock(descriptionCache) { descriptionCache[key] }?.let { return it }
    val description = parseChannelDescription(channel, providerCategory)
    synchronizedBlock(descriptionCache) {
        if (descriptionCache.size > DESCRIPTION_CACHE_LIMIT) descriptionCache.clear()
        descriptionCache[key] = description
    }
    descriptionCacheDirty = true
    return description
}

/*
 * Parsing ~60 000 channel names took 45 s on a Fire TV Stick at every cold start, while the guide
 * stayed empty. The parsed descriptions are kept in a file and read back at the next start
 * (about a second). [version] (the app version) drops the file after an update, because the
 * parsing rules may have changed. The file stays in the app's own cache folder.
 */
private const val DESCRIPTION_FILE_FORMAT = "channel-descriptions 1"

/** Raise when parseChannelDescription changes its results: saved descriptions are then rebuilt. */
const val CHANNEL_DESCRIPTION_RULES = "6"

/** Whether descriptions were added since the last export. */
fun channelDescriptionsChanged(): Boolean = descriptionCacheDirty

/** Reads saved descriptions (lines of [exportChannelDescriptions]); only into an empty cache. */
fun importChannelDescriptions(lines: Sequence<String>, version: String) {
    if (synchronizedBlock(descriptionCache) { descriptionCache.isNotEmpty() }) return
    val rows = lines.iterator()
    if (!rows.hasNext() || rows.next() != "$DESCRIPTION_FILE_FORMAT $version") return
    val categories = LiveCategory.entries.associateBy { it.name }
    for (line in rows) {
        val parts = line.split('\t')
        if (parts.size != 6) continue
        val category = categories[parts[4]] ?: continue
        val key = parts[0] + '\u0000' + parts[1]
        val description = ChannelDescription(parts[2], parts[3], category, if (parts[5].isEmpty()) emptyList() else parts[5].split(','))
        synchronizedBlock(descriptionCache) { if (key !in descriptionCache) descriptionCache[key] = description }
    }
}

/** The descriptions as text lines (header first), and marks them as saved. */
fun exportChannelDescriptions(version: String): List<String> {
    descriptionCacheDirty = false
    val entries = synchronizedBlock(descriptionCache) { descriptionCache.entries.map { it.key to it.value } }
    return buildList {
        add("$DESCRIPTION_FILE_FORMAT $version")
        for ((key, description) in entries) {
            val split = key.indexOf('\u0000')
            if (split < 0) continue
            val values = listOf(
                key.substring(0, split), key.substring(split + 1), description.name, description.country,
                description.category.name, description.qualities.joinToString(",")
            )
            if (values.any { value -> value.any { it == '\t' || it == '\n' || it == '\r' } } ||
                description.qualities.any { ',' in it }
            ) continue
            add(values.joinToString("\t"))
        }
    }
}

/** Only for tests: start without remembered descriptions. */
fun clearChannelDescriptions() {
    synchronizedBlock(descriptionCache) { descriptionCache.clear() }
    descriptionCacheDirty = false
}

private fun parseChannelDescription(channel: StalkerChannel, providerCategory: String?): ChannelDescription {
    val providerLabel = providerCategory.orEmpty()
    val countryInName = categoryCountry(channel.name, nameWords = false)
    val country = if (countryInName == UNKNOWN_COUNTRY) categoryCountry(providerLabel) else countryInName
    val fullName = normalizeCompatibility(channel.name)
    val normalizedProvider = normalizeCompatibility(providerLabel).trim()
    val input = if (normalizedProvider.isNotBlank() &&
        fullName.startsWith(normalizedProvider, ignoreCase = true) &&
        fullName.getOrNull(normalizedProvider.length)?.let { it.isWhitespace() || it in trimSeparators } == true &&
        providerPrefixIsLabel(normalizedProvider, fullName.drop(normalizedProvider.length))
    ) fullName.drop(normalizedProvider.length).trimStart() else fullName
    val qualities = linkedSetOf<String>()
    val pieces = separatorSegments.split(input).map { it.trim() }.filter { it.isNotEmpty() }
    var name = pieces.dropWhile { part ->
        pieces.size > 1 && (isCountryMarker(part, country) ||
            part.equals(providerLabel, ignoreCase = true) ||
            LiveCategory.entries.any { it.words.matchEntire(part) != null })
    }.joinToString(" ").ifBlank { input }
    while (true) {
        val trimmed = name.trim { it in trimSeparators }
        val left = leftMarker.find(trimmed)?.takeIf {
            isCountryMarker(it.groupValues[1].ifBlank { it.groupValues[2] }, country)
        }
        val right = rightMarker.find(trimmed)?.takeIf { isCountryMarker(it.groupValues[1], country) }
        val tail = trailingCode.find(trimmed)?.takeIf {
            val marker = it.groupValues[1]
            it.range.first > 0 && (marker == marker.uppercase() || it.value.any { character -> character in "-_:·/" }) &&
                isCountryMarker(marker, country)
        }
        val code = leadingCode.find(trimmed)?.takeIf {
            val marker = it.groupValues[1]
            (marker == marker.uppercase() || it.value.any { character ->
                character in "-_:·/"
            }) && isCountryMarker(marker, country)
        }
        val flag = leadingFlag(trimmed)?.takeIf { isCountryMarker(it, country) }
        val word = leadingCountryWord.find(trimmed)?.takeIf { isCountryMarker(it.groupValues[1], country) }
        val suffix = qualitySuffix.find(trimmed)?.takeIf { it.range.first > 0 }
        val prefix = qualityPrefix.find(trimmed)
        name = when {
            left != null -> trimmed.drop(left.range.last + 1)
            right != null -> trimmed.take(right.range.first)
            flag != null -> trimmed.drop(flag.length)
            code != null -> trimmed.drop(code.range.last + 1)
            tail != null -> trimmed.take(tail.range.first)
            word != null -> trimmed.drop(word.range.last + 1)
            suffix != null -> {
                qualities.add(qualityName(suffix.groupValues[1]))
                trimmed.take(suffix.range.first)
            }
            prefix != null -> {
                qualities.add(qualityName(prefix.groupValues[1]))
                trimmed.drop(prefix.range.last + 1)
            }
            else -> {
                name = trimmed
                break
            }
        }
    }
    name = name.replace(whitespaceRun, " ").trim().ifBlank { channel.name.trim() }
    val category = if (generalStation.matches(name)) LiveCategory.GENERAL
    else LiveCategory.entries.drop(1).firstOrNull { it.words.containsMatchIn(name) }
        ?: LiveCategory.entries.firstOrNull { it.words.containsMatchIn(providerLabel) }
        ?: LiveCategory.GENERAL
    return ChannelDescription(name, country, category, qualities.toList())
}

/**
 * Whether the portal category [provider] at the start of a channel name is a group label to drop
 * ("DE | Unterhaltung ProSieben", "Unterhaltung: ProSieben") and not the start of the name itself
 * ("DAZN 1" in "DAZN", "Sport 1" in "Sport", "Sky Cinema" in "Sky"). Dropping those left only "1",
 * and every "1" channel of a country was merged into one.
 */
private fun providerPrefixIsLabel(provider: String, rest: String): Boolean {
    val name = rest.trimStart { it.isWhitespace() || it in trimSeparators }
    if (name.isEmpty() || name.first().isDigit() || name.first() == '+') return false
    val separated = rest.trimStart().firstOrNull()?.let { it in trimSeparators && !it.isWhitespace() } == true
    val structured = provider.any { !it.isLetter() && !it.isWhitespace() }
    return separated || structured
}

private fun isCountryMarker(value: String, country: String): Boolean =
    country != UNKNOWN_COUNTRY && categoryCountry(value, nameWords = false) == country

private fun qualityName(value: String): String {
    val token = value.uppercase().filter { it.isLetterOrDigit() || it == '+' }
    return when (token) {
        "FULLHD", "FHD+", "1080P", "1080I" -> "FHD"
        "HDPLUS" -> "HD+"
        "720P", "720I" -> "HD"
        "ULTRAHD", "2160P", "4K" -> "UHD"
        "576P", "576I", "480P", "480I" -> "SD"
        else -> token
    }
}

private fun comparisonName(description: ChannelDescription): String? =
    description.stationKey.takeIf { it.isNotEmpty() && description.country != UNKNOWN_COUNTRY }
        ?.let { "station:${description.country}:$it" }

fun buildLiveChannelGroups(
    sources: List<SavedPortal>,
    combine: Boolean,
    mergeWithinSource: Boolean = true,
    countries: Set<String> = emptySet()
): List<LiveChannelGroup> {
    val variants = sources.flatMap { source ->
        val channels = if (!combine && !mergeWithinSource) source.channels
        else source.channels.sortedBy { it.number ?: Long.MAX_VALUE }
        channels.map { channel ->
            val category = channel.genreName ?: source.genres[channel.genreId]
            LiveStreamVariant(SourceItem(source, channel), describeChannel(channel, category))
        }
    }
    if (!combine && !mergeWithinSource) return variants
        .asSequence()
        .filter { countries.isEmpty() || it.description.country in countries }
        .map { LiveChannelGroup(listOf(it)) }
        .toList()
    val known = variants.filter { it.description.country != UNKNOWN_COUNTRY }
        .groupBy({ it.description.stationKey }, { it.description.country })
        .mapValues { (_, countries) -> countries.distinct().singleOrNull() }
    val normalized = variants.map { item ->
        val description = item.description
        val inferred = if (description.country == UNKNOWN_COUNTRY) known[description.stationKey] else null
        if (inferred == null) item else item.copy(description = description.copy(country = inferred))
    }
    val selected = if (countries.isEmpty()) normalized else
        normalized.filter { it.description.country in countries }
    if (selected.isEmpty()) return emptyList()
    val parent = IntArray(selected.size) { it }
    fun root(index: Int): Int {
        var next = index
        while (parent[next] != next) {
            parent[next] = parent[parent[next]]
            next = parent[next]
        }
        return next
    }
    val knownKeys = mutableMapOf<String, Int>()
    selected.forEachIndexed { index, item ->
        val description = item.description
        val name = comparisonName(description)
        val epg = channelIdentity(item.item.value)?.let {
            val edition = editionSuffix.find(description.normalizedName)?.value.orEmpty()
            "$it:${description.country}:${description.stationKey}:$edition"
        }
        for (key in listOfNotNull(name, epg)) {
            val scoped = if (combine) key else "${item.item.source.identity}:$key"
            val older = knownKeys.putIfAbsent(scoped, index) ?: continue
            val priorRoot = root(older)
            val itemRoot = root(index)
            parent[maxOf(priorRoot, itemRoot)] = minOf(priorRoot, itemRoot)
        }
    }
    val groups = selected.indices.groupBy({ root(it) }, { selected[it] })
    return groups.values.map { entries ->
        LiveChannelGroup(entries.distinctBy { it.item.source.identity to it.item.value.command })
    }
}

/** One entry of a merged channel (a channel of one source), stable across reloads. */
fun variantKey(sourceIdentity: String, command: String): String = "$sourceIdentity|$command"

/**
 * The key of an entry: by the channel id of its source, else by its stream command. Some portals put a
 * fresh token into the command at every load, so a key by command was lost after a restart.
 */
fun variantKey(variant: LiveStreamVariant): String {
    val channel = variant.item.value
    val id = channel.id?.takeIf { it.isNotBlank() } ?: return legacyVariantKey(variant)
    return "${variant.item.source.identity}|#$id"
}

/** The key entries had up to 2.0.7 (by stream command). */
fun legacyVariantKey(variant: LiveStreamVariant): String = variantKey(variant.item.source.identity, variant.item.value.command)

/**
 * The stored entry edits ([homes], [names]) with keys of the old form (by command) turned into the current
 * ones for the entries in [groups]; null when nothing changes.
 */
fun migrateVariantKeys(
    groups: List<LiveChannelGroup>, homes: Map<String, String>, names: Map<String, String>
): Pair<Map<String, String>, Map<String, String>>? {
    if (homes.isEmpty() && names.isEmpty()) return null
    val targets = homes.values.toHashSet()
    val renamed = HashMap<String, String>()
    for (group in groups) for (variant in group.variants) {
        val old = legacyVariantKey(variant)
        if (old in homes || old in names || old in targets) {
            val new = variantKey(variant)
            if (new != old) renamed[old] = new
        }
    }
    if (renamed.isEmpty()) return null
    val newHomes = homes.entries.associate { (key, value) -> (renamed[key] ?: key) to (renamed[value] ?: value) }
    val newNames = names.entries.associate { (key, value) -> (renamed[key] ?: key) to value }
    return newHomes to newNames
}

/**
 * Entries put into another channel by hand ("Zusammengeführte Quellen"): entry key -> key of an entry of
 * the channel it belongs to, or "" for a channel of its own. Applied after the automatic merging; an
 * entry whose target is gone stays on its own.
 */
fun applyVariantHomes(groups: List<LiveChannelGroup>, homes: Map<String, String>): List<LiveChannelGroup> {
    if (homes.isEmpty()) return groups
    val moved = groups.flatMap { it.variants }.filter { variantKey(it) in homes }
    if (moved.isEmpty()) return groups
    val movedKeys = moved.mapTo(HashSet()) { variantKey(it) }
    val kept = groups.map { group -> group to group.variants.filterNot { variantKey(it) in movedKeys } }
    val lists = kept.map { it.second }.toMutableList()
    val alone = mutableListOf<List<LiveStreamVariant>>()
    // An entry may point to another moved entry (several entries form a new channel together), so the
    // entries are placed in rounds until nothing changes; what is left (target gone, a loop) stands alone.
    val pending = moved.toMutableList()
    var placedOne = true
    while (pending.isNotEmpty() && placedOne) {
        placedOne = false
        val iterator = pending.iterator()
        while (iterator.hasNext()) {
            val variant = iterator.next()
            val target = homes.getValue(variantKey(variant))
            val own = target.isEmpty() || target !in movedKeys && lists.none { list -> list.any { variantKey(it) == target } }
            if (own) {
                alone += listOf(variant)
            } else {
                val index = lists.indexOfFirst { list -> list.any { variantKey(it) == target } }
                val aloneIndex = alone.indexOfFirst { list -> list.any { variantKey(it) == target } }
                when {
                    index >= 0 -> lists[index] = lists[index] + variant
                    aloneIndex >= 0 -> alone[aloneIndex] = alone[aloneIndex] + variant
                    else -> continue
                }
            }
            iterator.remove()
            placedOne = true
        }
    }
    pending.forEach { alone += listOf(it) }
    // Unchanged channels keep their group (and its computed name and identity).
    val result = lists.mapIndexedNotNull { index, list ->
        val original = kept[index].first
        when {
            list.isEmpty() -> null
            list == original.variants -> original
            else -> LiveChannelGroup(list)
        }
    }
    return result + alone.map { LiveChannelGroup(it) }
}
