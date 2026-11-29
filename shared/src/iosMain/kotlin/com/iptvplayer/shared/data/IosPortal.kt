package com.iptvplayer.shared.data

import kotlinx.coroutines.CancellationException

// The shared portal client for the Swift parts of the iOS app: suspend functions become Swift
// "async throws"; failures arrive with a readable (German) message, like the iOS app showed before.

class IosPortal @Throws(Exception::class) constructor(address: String, mac: String) {
    private val portal = guardedNow { StalkerPortal(address, mac) }

    @Throws(Exception::class)
    suspend fun genres(): List<PortalGroup> = guarded {
        portal.loadGenres(portal.openSession()).map { (id, name) -> PortalGroup(id, name) }
    }

    @Throws(Exception::class)
    suspend fun channels(): List<StalkerChannel> = guarded { portal.loadChannels(portal.openSession()) { _, _ -> }.channels }

    @Throws(Exception::class)
    suspend fun channelUrl(channel: StalkerChannel): String = guarded { portal.resolve(channel, portal.openSession()) }

    @Throws(Exception::class)
    suspend fun groups(movies: Boolean): List<PortalGroup> =
        guarded { portal.loadCatalogGroups(section(movies), portal.openSession()) }

    @Throws(Exception::class)
    suspend fun titles(movies: Boolean, category: String, page: Int): PortalCatalog =
        guarded { portal.loadCatalog(section(movies), portal.openSession(), page = page, category = category) }

    @Throws(Exception::class)
    suspend fun seasons(series: PortalTitle): List<PortalSeason> = guarded { portal.loadSeasons(series, portal.openSession()) }

    @Throws(Exception::class)
    suspend fun titleUrl(title: PortalTitle): String = guarded { portal.resolveVod(title, portal.openSession()) }

    @Throws(Exception::class)
    suspend fun allProgrammes(): Map<String, List<PortalProgramme>> = guarded { portal.allProgrammes(portal.openSession()) }

    @Throws(Exception::class)
    suspend fun programmes(channel: StalkerChannel): List<PortalProgramme> =
        guarded { portal.loadProgramme(channel, portal.openSession()) }

    private fun section(movies: Boolean) = if (movies) PortalSection.MOVIES else PortalSection.SERIES
}

/** A channel built from the iOS app's saved fields (for links and guides). */
fun portalChannel(name: String, command: String, genreId: String?, id: String?, logo: String?, direct: Boolean, number: Long?): StalkerChannel =
    StalkerChannel(name, command, genreId, null, id, logo, direct, null, number)

/** A film or episode built from the iOS app's saved fields (for links and seasons). */
fun portalTitle(name: String, id: String?, command: String?, episode: String?, poster: String?): PortalTitle =
    PortalTitle(name = name, id = id, command = command, episode = episode, poster = poster)

private fun readable(error: Throwable): Exception = when (error) {
    is PortalAuthenticationException -> Exception("Das Portal hat den Zugang gesperrt (MAC nicht freigeschaltet oder abgelaufen).")
    is PortalRequestException -> Exception("Das Portal meldet HTTP ${error.status}.")
    is PortalHandshakeException -> Exception("Das Portal antwortet nicht wie erwartet.")
    is InvalidPortalAddressException -> Exception("Die Portaladresse ist ungültig.")
    is PortalChannelListException -> Exception("Das Portal liefert keine Sender.")
    else -> Exception(error.message ?: "Das Portal antwortet nicht.")
}

private suspend fun <T> guarded(block: suspend () -> T): T = try {
    block()
} catch (error: CancellationException) {
    throw error
} catch (error: Throwable) {
    throw readable(error)
}

private fun <T> guardedNow(block: () -> T): T = try { block() } catch (error: Throwable) { throw readable(error) }
