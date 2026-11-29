package com.iptvplayer.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import com.iptvplayer.shared.data.PortalCatalog
import com.iptvplayer.shared.data.PortalGroup
import com.iptvplayer.shared.data.PortalSeason
import com.iptvplayer.shared.data.PortalSection
import com.iptvplayer.shared.data.PortalTitle
import com.iptvplayer.shared.data.StalkerPortal
import com.iptvplayer.shared.data.playbackTime
import com.iptvplayer.shared.resources.Res
import com.iptvplayer.shared.resources.trakt_resume_progress
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import platform.UIKit.UIViewController

/** What the iOS app does for the shared film and series pages: playing and the saved positions. */
interface IosVodHost {
    /** Plays [title] (link already resolved) from [startAt] seconds. */
    fun play(title: PortalTitle, url: String, startAt: Double)
    /** Watched share 0–100, or -1 when not started. */
    fun percent(title: PortalTitle): Int
    /** Saved position in seconds (0 when none). */
    fun position(title: PortalTitle): Double
    /** Whether the film or episode was watched to the end. */
    fun completed(title: PortalTitle): Boolean
    /** A readable message (e.g. a failed link). */
    fun message(text: String)
}

/**
 * Films or series of one portal with the pages of the Android app: category row, title grid with
 * shelves, details with "Fortsetzen", seasons and episodes (TitleBrowser).
 */
class IosCatalog(address: String, mac: String, private val movies: Boolean, private val host: IosVodHost) {
    private val portal = runCatching { StalkerPortal(address, mac) }.getOrNull()
    private val section = if (movies) PortalSection.MOVIES else PortalSection.SERIES
    private var groups by mutableStateOf<List<PortalGroup>>(emptyList())
    private var group by mutableStateOf<PortalGroup?>(null)
    private var catalog by mutableStateOf<PortalCatalog?>(null)
    private var loading by mutableStateOf(false)
    private var detail by mutableStateOf<PortalTitle?>(null)
    private var seasons by mutableStateOf<List<PortalSeason>?>(null)
    private var season by mutableStateOf<PortalSeason?>(null)
    private var seasonsFailed by mutableStateOf(false)
    private var error by mutableStateOf<String?>(null)
    /** Changes after playing, so the progress is read again. */
    private var progressVersion by mutableStateOf(0)

    /** Called by the iOS app when the player closed. */
    fun refreshProgress() {
        progressVersion++
    }

    fun controller(accentKey: String?): UIViewController = ComposeUIViewController {
        StreamWatchTheme(accentKey) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) { Page() }
        }
    }

    @Composable
    private fun Page() {
        val scope = rememberCoroutineScope()
        LaunchedEffect(Unit) { loadGroups() }
        Column(Modifier.fillMaxSize().padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(groups, key = { it.id }) { entry ->
                    MenuButton(entry.name, Modifier, selected = entry.id == group?.id) {
                        detail = null
                        scope.launch { open(entry) }
                    }
                }
            }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            val opened = detail
            when {
                opened == null -> Column(Modifier.fillMaxSize()) {
                    TitleGrid(
                        titles = catalog?.titles.orEmpty(),
                        categoryTitle = group?.name.orEmpty(),
                        isFavorite = { false },
                        isSaved = { false },
                        preferPopularity = false,
                        newEpisodes = { 0 },
                        returnTitle = null,
                        focusFirstTitle = false,
                        onTitleFocusRestored = {},
                        onSelect = { title ->
                            detail = title
                            if (!movies) scope.launch { loadSeasons(title) }
                        }
                    )
                }
                movies -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { Details(opened, scope) }
                else -> SeriesSeasons(
                    modifier = Modifier.fillMaxSize(),
                    scroll = rememberLazyListState(),
                    series = opened,
                    seasons = seasons,
                    selected = season,
                    failed = seasonsFailed,
                    unseen = emptySet(),
                    onSeason = { season = it },
                    onSeasonWatchStatus = {},
                    onEpisodeWatchStatus = { _, _ -> },
                    episodeProgress = { _, episode -> progressOf(episode) },
                    metadata = emptyMap(),
                    onEpisode = { _, episode -> scope.launch { play(episode, resume = true) } },
                    onRetry = { scope.launch { loadSeasons(opened) } },
                    onBack = { detail = null }
                ) { Details(opened, scope) }
            }
        }
    }

    @Composable
    private fun Details(title: PortalTitle, scope: kotlinx.coroutines.CoroutineScope) {
        progressVersion.let { }
        val percent = if (movies) host.percent(title) else -1
        val position = if (movies) host.position(title) else 0.0
        TitleDetails(
            title = title,
            section = section,
            metadataRating = null,
            metadataProvider = null,
            favorite = false,
            saved = false,
            newEpisodes = 0,
            upcomingEpisode = null,
            resumeLabel = when {
                percent > 0 -> stringResource(Res.string.trakt_resume_progress, percent).substringBefore(" (")
                position > 0 -> playbackTime((position * 1000).toLong())
                else -> null
            },
            onResume = if (movies && position > 0) {
                { scope.launch { play(title, resume = true) } }
            } else null,
            resumePercent = percent.takeIf { it > 0 },
            firstEpisodeAction = null,
            firstEpisodeLabel = null,
            focusPrimary = false,
            onPrimaryFocused = {},
            compact = true,
            onBack = { detail = null },
            onPlay = { scope.launch { play(title, resume = false) } },
            watchProgress = if (movies) progressOf(title) else null,
            onWatchStatus = null,
            onFavorite = {},
            onWatch = {}
        )
    }

    private fun progressOf(title: PortalTitle): EpisodeCardProgress {
        progressVersion.let { }
        val percent = host.percent(title)
        return EpisodeCardProgress(host.completed(title), percent.coerceAtLeast(0).toLong(), 100L)
    }

    private suspend fun loadGroups() {
        val client = portal ?: return
        try {
            groups = client.loadCatalogGroups(section, client.openSession())
            groups.firstOrNull()?.let { open(it) }
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            error = failure.message ?: "Das Portal antwortet nicht."
        }
    }

    /** A category: its pages one after the other, so the grid fills while loading. */
    private suspend fun open(entry: PortalGroup) {
        val client = portal ?: return
        group = entry
        catalog = null
        loading = true
        try {
            var page: PortalCatalog? = null
            var next: Int? = 1
            while (next != null && group?.id == entry.id && (page?.titles?.size ?: 0) < 3_000) {
                page = client.loadCatalog(section, client.openSession(), page = next, previous = page, category = entry.id)
                if (group?.id == entry.id) catalog = page
                next = page.nextPage
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
        } finally {
            loading = false
        }
    }

    private suspend fun loadSeasons(series: PortalTitle) {
        val client = portal ?: return
        seasons = null
        season = null
        seasonsFailed = false
        try {
            val list = client.loadSeasons(series, client.openSession())
            seasons = list
            season = list.firstOrNull()
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            seasonsFailed = true
        }
    }

    private suspend fun play(title: PortalTitle, resume: Boolean) {
        val client = portal ?: return
        try {
            val url = client.resolveVod(title, client.openSession())
            host.play(title, url, if (resume) host.position(title) else 0.0)
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            host.message(failure.message ?: "Dieser Titel lässt sich nicht abspielen.")
        }
    }
}
