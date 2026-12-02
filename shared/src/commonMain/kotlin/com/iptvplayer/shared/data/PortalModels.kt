package com.iptvplayer.shared.data

// Portal data of StreamWatch (channels, programmes, titles, seasons, categories), shared by Android
// and iOS. Moved unchanged from StalkerPortal.kt and EpisodeTiming.kt.

class StalkerChannel(
    val name: String,
    val command: String,
    val genreId: String?,
    val genreName: String?,
    val id: String? = null,
    val logo: String? = null,
    val direct: Boolean = false,
    val epgIdentity: String? = null,
    val number: Long? = null
)

data class PortalProgramme(
    val title: String,
    val startSeconds: Long?,
    val endSeconds: Long? = null,
    val description: String? = null
)

class PortalRequestException(val status: Int) : IllegalStateException()
class PortalAuthenticationException : IllegalStateException()
class PortalHandshakeException : IllegalStateException()
/** The server did not answer at all (no connection or nothing within the timeout). */
class PortalUnreachableException(cause: Throwable? = null) : IllegalStateException(cause)
class InvalidPortalAddressException : IllegalArgumentException()
class PortalChannelListException : IllegalStateException()
class ChannelImport(val channels: List<StalkerChannel>, val partial: Boolean = false)
data class PortalTitle(
    val name: String,
    val id: String? = null,
    val command: String? = null,
    val episode: String? = null,
    val categoryId: String? = null,
    val categoryName: String? = null,
    val poster: String? = null,
    val year: Int? = null,
    val addedAt: Long? = null,
    val description: String? = null,
    val imdbId: String? = null,
    val tmdbId: String? = null,
    val popularity: Double? = null,
    val service: String? = null,
    val timing: EpisodeTiming = EpisodeTiming()
)

data class PortalGroup(val id: String, val name: String, val country: String? = null)
data class PortalSeason(val number: Int?, val title: PortalTitle, val episodes: List<PortalTitle>)

data class PortalCatalog(
    val titles: List<PortalTitle>,
    val total: Int?,
    val nextPage: Int?,
    val groups: List<PortalGroup> = emptyList()
)

fun normalizePortalMac(address: String): String {
    val value = address.trim().uppercase()
    val hexPair = "[0-9A-F]{2}"
    require(
        value.matches(Regex("[0-9A-F]{12}")) ||
            value.matches(Regex("(?:$hexPair:){5}$hexPair")) ||
            value.matches(Regex("(?:$hexPair-){5}$hexPair"))
    )
    return value.filter { it != ':' && it != '-' }.chunked(2).joinToString(":")
}

data class EpisodeTiming(
    val introStartMs: Long? = null,
    val introEndMs: Long? = null,
    val creditsStartMs: Long? = null,
    /** End credits that are followed by more footage (for example a post-credits scene). */
    val outroStartMs: Long? = null,
    val outroEndMs: Long? = null
) {
    fun outro(duration: Long): LongRange? {
        val from = outroStartMs ?: return null
        val to = outroEndMs ?: return null
        return (from until to).takeIf { from >= 0 && from < to && to < duration }
    }

    fun intro(duration: Long): LongRange? {
        val from = introStartMs ?: return null
        val to = introEndMs ?: return null
        return (from until to).takeIf { from >= 0 && from < to && to < duration }
    }

    fun nextAt(duration: Long): Long =
        creditsStartMs?.takeIf { it > 0 && it < duration } ?: duration
}

fun futureIntroSkipTarget(intro: LongRange?, positionMs: Long): Long? =
    intro?.last?.plus(1)?.takeIf { it > positionMs }

fun followingEpisode(
    seasons: List<PortalSeason>, season: PortalSeason, episode: PortalTitle
): Pair<PortalSeason, PortalTitle>? {
    fun ordered(items: List<PortalTitle>): List<PortalTitle> =
        if (items.all { it.episode?.toIntOrNull() != null }) items.sortedBy { it.episode?.toIntOrNull() } else items
    val episodes = ordered(season.episodes)
    val index = episodes.indexOf(episode)
    if (index < 0) return null
    episodes.getOrNull(index + 1)?.let { return season to it }
    val seasonIndex = seasons.indexOf(season)
    if (seasonIndex < 0) return null
    return seasons.drop(seasonIndex + 1).firstOrNull { it.episodes.isNotEmpty() }?.let {
        it to ordered(it.episodes).first()
    }
}

fun precedingEpisode(
    seasons: List<PortalSeason>, season: PortalSeason, episode: PortalTitle
): Pair<PortalSeason, PortalTitle>? {
    val orderedSeasons = seasons.map { current ->
        current to if (current.episodes.all { it.episode?.toIntOrNull() != null }) {
            current.episodes.sortedBy { it.episode?.toIntOrNull() }
        } else current.episodes
    }
    val seasonIndex = orderedSeasons.indexOfFirst { it.first == season }
    if (seasonIndex < 0) return null
    val episodes = orderedSeasons[seasonIndex].second
    val episodeIndex = episodes.indexOf(episode)
    if (episodeIndex < 0) return null
    episodes.getOrNull(episodeIndex - 1)?.let { return season to it }
    val previousSeason = orderedSeasons.take(seasonIndex).lastOrNull { it.second.isNotEmpty() } ?: return null
    return previousSeason.first to previousSeason.second.last()
}
