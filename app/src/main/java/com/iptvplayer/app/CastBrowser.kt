package com.iptvplayer.app

import com.iptvplayer.shared.data.*

import com.iptvplayer.shared.ui.*
import com.iptvplayer.shared.normalizedLabel

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.sync.withPermit

/** An actor or actress of a film or series. IDs are kept to load their other work. */
internal data class CastMember(
    val name: String,
    val role: String?,
    val photo: String?,
    val tmdbId: Long?,
    val traktId: Long?
)

/** A film or series a person appeared in, as reported by TMDB or Trakt. */
internal data class PersonCredit(
    val section: PortalSection,
    val title: String,
    val originalTitle: String?,
    val year: Int?,
    val imdbId: String?,
    val tmdbId: String?
)

/**
 * The person's work that is available in the portals, newest first. Only titles found in
 * the stored catalogues are listed, so everything shown can be played.
 */
internal fun matchPersonCredits(
    credits: List<PersonCredit>,
    sources: List<SavedPortal>,
    allowed: (PortalSection, List<SourceItem<PortalTitle>>) -> List<SourceItem<PortalTitle>>
): List<Pair<PortalSection, PortalTitle>> {
    val matchers = HashMap<Pair<String, PortalSection>, CatalogueMatcher>()
    fun matcher(source: SavedPortal, section: PortalSection) = matchers.getOrPut(source.identity to section) {
        CatalogueMatcher(source.catalogs[section]?.titles.orEmpty())
    }
    return credits.sortedByDescending { it.year ?: 0 }.mapNotNull { credit ->
        val names = listOfNotNull(credit.title, credit.originalTitle).distinct()
        val found = sources.mapNotNull { source ->
            names.firstNotNullOfOrNull { name ->
                matcher(source, credit.section).find(
                    PortalTitle(name, year = credit.year, imdbId = credit.imdbId, tmdbId = credit.tmdbId),
                    requireVerifiedIdentity = false
                )
            }?.let { SourceItem(source, it) }
        }
        allowed(credit.section, found).firstOrNull()?.let { credit.section to it.value }
    }.distinctBy { (section, title) -> "$section:${normalizedLabel(displayVodTitle(title))}:${vodReleaseYear(title)}" }
}

/**
 * Checks the person's work (from TMDB or Trakt) against the portals: first the stored
 * catalogues, then, because those only hold the pages loaded so far, a targeted portal
 * lookup for each remaining title (bounded in number and concurrency).
 */
internal suspend fun resolvePersonCredits(
    credits: List<PersonCredit>,
    sources: List<SavedPortal>,
    allowed: (PortalSection, List<SourceItem<PortalTitle>>) -> List<SourceItem<PortalTitle>>,
    lookup: suspend (SavedPortal, PortalSection, PortalTitle) -> PortalTitle?,
    maxLookups: Int = 60
): List<Pair<PortalSection, PortalTitle>> = kotlinx.coroutines.coroutineScope {
    val local = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
        matchPersonCredits(credits, sources, allowed)
    }
    val found = local.map { (section, title) -> section to normalizedLabel(displayVodTitle(title)) }.toSet()
    val missing = credits.sortedByDescending { it.year ?: 0 }
        .filter { (it.section to normalizedLabel(it.title)) !in found }
        .distinctBy { "${it.section}:${normalizedLabel(it.title)}:${it.year}" }
        .take(maxLookups)
    val limiter = kotlinx.coroutines.sync.Semaphore(4)
    val remote = missing.map { credit ->
        async {
            val reference = PortalTitle(credit.title, year = credit.year, imdbId = credit.imdbId, tmdbId = credit.tmdbId)
            val hits = sources.mapNotNull { source ->
                try {
                    limiter.withPermit { lookup(source, credit.section, reference) }?.let { SourceItem(source, it) }
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            }
            allowed(credit.section, hits).firstOrNull()?.let { credit to (credit.section to it.value) }
        }
    }.mapNotNull { it.await() }
    val order = credits.withIndex().associate { (index, credit) -> credit to index }
    (local + remote.sortedBy { order[it.first] ?: Int.MAX_VALUE }.map { it.second })
        .distinctBy { (section, title) -> "$section:${normalizedLabel(displayVodTitle(title))}:${vodReleaseYear(title)}" }
        .sortedByDescending { vodReleaseYear(it.second) ?: 0 }
}

@Composable
private fun ScreenDialog(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                content()
            }
        }
    }
}

@Composable
private fun FocusCard(
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    content: @Composable () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    Surface(
        modifier = modifier.onFocusChanged { focused = it.isFocused }.clickable { onSelect() },
        shape = RoundedCornerShape(12.dp),
        color = if (focused) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = if (focused) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) { content() }
}

/** Cast of a film or series with photos; selecting a person opens their work. */
@Composable
internal fun CastDialog(
    title: String,
    load: suspend () -> List<CastMember>,
    onPerson: (CastMember) -> Unit,
    onDismiss: () -> Unit
) {
    val cast by produceState<List<CastMember>?>(null, title) {
        value = try {
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            emptyList()
        }
    }
    ScreenDialog(onDismiss) {
        Text(stringResource(R.string.cast_title, title), style = MaterialTheme.typography.headlineSmall)
        val members = cast
        when {
            members == null -> {
                Text(stringResource(R.string.cast_loading))
                LinearProgressIndicator(Modifier.fillMaxWidth())
            }
            members.isEmpty() -> Text(stringResource(R.string.cast_empty))
            else -> {
                val first = remember { FocusRequester() }
                LaunchedEffect(members) { runCatching { first.requestFocus() } }
                LazyVerticalGrid(GridCells.Adaptive(150.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(members, key = { it.tmdbId ?: it.traktId ?: it.name.hashCode().toLong() }) { member ->
                        FocusCard(
                            if (member == members.first()) Modifier.focusRequester(first) else Modifier,
                            onSelect = { onPerson(member) }
                        ) {
                            Column {
                                Box(
                                    Modifier.fillMaxWidth().aspectRatio(2f / 3f)
                                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                                        .background(MaterialTheme.colorScheme.secondaryContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(member.name.take(1), style = MaterialTheme.typography.headlineMedium)
                                    PortalImage(member.photo, Modifier.fillMaxSize())
                                }
                                Text(member.name, Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                member.role?.let {
                                    Text(it, Modifier.padding(start = 8.dp, end = 8.dp, bottom = 8.dp),
                                        style = MaterialTheme.typography.labelSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Films and series of one person that are available in the portals, with tabs and the year filter. */
@Composable
internal fun PersonDialog(
    person: CastMember,
    load: suspend () -> List<Pair<PortalSection, PortalTitle>>,
    isSaved: (PortalSection, PortalTitle) -> Boolean,
    onOpen: (PortalSection, PortalTitle) -> Unit,
    onDismiss: () -> Unit
) {
    val works by produceState<List<Pair<PortalSection, PortalTitle>>?>(null, person) {
        value = try {
            load()
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            emptyList()
        }
    }
    // Filmography view: movies or series, sorting and filters like the catalogue lists.
    var section by rememberSaveable(person.name) { mutableStateOf(PortalSection.MOVIES) }
    var yearFrom by rememberSaveable(person.name) { mutableStateOf<Int?>(null) }
    var yearTo by rememberSaveable(person.name) { mutableStateOf<Int?>(null) }
    val span = yearFrom?.let { YearSpan(it, yearTo ?: it) }
    fun setSpan(value: YearSpan?) {
        yearFrom = value?.from
        yearTo = value?.to
    }
    var sort by rememberSaveable(person.name) { mutableStateOf(TitleSort.YEAR) }
    var filter by rememberSaveable(person.name) { mutableStateOf(TitleFilter.ALL) }
    ScreenDialog(onDismiss) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.width(96.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(person.name.take(1), style = MaterialTheme.typography.headlineMedium)
                PortalImage(person.photo, Modifier.fillMaxSize())
            }
            Column {
                Text(person.name, style = MaterialTheme.typography.headlineSmall)
                person.role?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            }
        }
        val all = works
        if (all == null) {
            Text(stringResource(R.string.person_loading))
            LinearProgressIndicator(Modifier.fillMaxWidth())
            return@ScreenDialog
        }
        val movies = all.filter { it.first == PortalSection.MOVIES }
        val series = all.filter { it.first == PortalSection.SERIES }
        val shown = (if (section == PortalSection.MOVIES) movies else series)
        val years = shown.mapNotNull { vodReleaseYear(it.second) }.distinct().sortedDescending()
        val filtered = sortTitles(shown.filter { (kind, title) ->
            (span == null || span.contains(vodReleaseYear(title))) &&
                (filter == TitleFilter.ALL || isSaved(kind, title))
        }, sort) { it.second }
        val firstTab = remember { FocusRequester() }
        LaunchedEffect(Unit) { runCatching { firstTab.requestFocus() } }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MenuButton(stringResource(R.string.person_movies, movies.size), Modifier.focusRequester(firstTab),
                selected = section == PortalSection.MOVIES) {
                section = PortalSection.MOVIES
                setSpan(null)
            }
            MenuButton(stringResource(R.string.person_series, series.size), Modifier,
                selected = section == PortalSection.SERIES) {
                section = PortalSection.SERIES
                setSpan(null)
            }
            TitleSortButton(sort) { sort = it }
            TitleFilterButton(filter) { filter = it }
            if (years.isNotEmpty()) YearFilterButton(years, span, ::setSpan)
        }
        if (filtered.isEmpty()) Text(stringResource(R.string.person_empty))
        LazyVerticalGrid(GridCells.Adaptive(140.dp), horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(filtered, key = { (kind, title) -> "$kind:${title.id ?: title.name}" }) { (kind, title) ->
                FocusCard(onSelect = { onOpen(kind, title) }) {
                    Column {
                        Poster(title, Modifier.fillMaxWidth().clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)))
                        Text(displayVodTitle(title), Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        vodReleaseYear(title)?.let {
                            Text(it.toString(), Modifier.padding(start = 8.dp, bottom = 8.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
