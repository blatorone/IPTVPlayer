package com.iptvplayer.shared.ui

import com.iptvplayer.shared.data.*
import com.iptvplayer.shared.resources.*
import androidx.compose.foundation.border
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.shadow


import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState

import androidx.compose.foundation.background
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusRestorer
import androidx.compose.ui.focus.onFocusChanged
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

enum class TitleSort(val label: org.jetbrains.compose.resources.StringResource) {
    NAME(Res.string.sort_title),
    YEAR(Res.string.sort_year),
    UPLOADED(Res.string.sort_uploaded),
    POPULARITY(Res.string.vod_category_popular)
}

enum class TitleFilter(val label: org.jetbrains.compose.resources.StringResource) {
    ALL(Res.string.all_titles),
    WATCHLIST(Res.string.watchlist)
}

// Saved by name: iOS can only keep simple values in saved state; an enum itself crashes there.
val TitleSortSaver = Saver<TitleSort, String>({ it.name }, { TitleSort.valueOf(it) })
val TitleFilterSaver = Saver<TitleFilter, String>({ it.name }, { TitleFilter.valueOf(it) })

/** Sorting shared by catalogue lists and a person's filmography. */
fun <T> sortTitles(items: List<T>, sort: TitleSort, title: (T) -> PortalTitle): List<T> {
    val names = items.associateWith { displayVodTitle(title(it)).lowercase() }
    val byName = compareBy<T> { names.getValue(it) }
    return when (sort) {
        TitleSort.NAME -> items.sortedWith(byName)
        TitleSort.YEAR -> {
            val years = items.associateWith { vodReleaseYear(title(it)) }
            items.sortedWith(compareByDescending<T> { years[it] ?: Int.MIN_VALUE }.then(byName))
        }
        TitleSort.UPLOADED -> items.sortedWith(compareByDescending<T> { title(it).addedAt ?: Long.MIN_VALUE }.then(byName))
        TitleSort.POPULARITY -> items.sortedByDescending { title(it).popularity ?: Double.NEGATIVE_INFINITY }
    }
}

@Composable
fun TitleSortButton(sort: TitleSort, onChange: (TitleSort) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        MenuButton(stringResource(Res.string.sort_by, stringResource(sort.label)), Modifier) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            TitleSort.entries.forEach {
                DropdownMenuItem(text = { Text(stringResource(it.label)) }, onClick = { onChange(it); open = false })
            }
        }
    }
}

@Composable
fun TitleFilterButton(filter: TitleFilter, onChange: (TitleFilter) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        MenuButton(stringResource(filter.label), Modifier) { open = true }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            TitleFilter.entries.forEach {
                DropdownMenuItem(text = { Text(stringResource(it.label)) }, onClick = { onChange(it); open = false })
            }
        }
    }
}

@Composable
fun ColumnScope.TitleGrid(
    titles: List<PortalTitle>,
    categoryTitle: String,
    isFavorite: (PortalTitle) -> Boolean,
    isSaved: (PortalTitle) -> Boolean,
    preferPopularity: Boolean,
    newEpisodes: (PortalTitle) -> Int,
    returnTitle: PortalTitle?,
    focusFirstTitle: Boolean,
    onTitleFocusRestored: () -> Unit,
    onSelect: (PortalTitle) -> Unit,
    /** OK held (or a long touch) on a title, e.g. the menu with "Zur Merkliste"; null: none. */
    onLongPress: ((PortalTitle) -> Unit)? = null,
    /** The portal has more titles of the category; [onLoadMore] fetches them (near the end of the row). */
    hasMore: Boolean = false,
    onLoadMore: (() -> Unit)? = null
) {
    var sort by rememberSaveable(preferPopularity, stateSaver = TitleSortSaver) {
        mutableStateOf(if (preferPopularity) TitleSort.POPULARITY else TitleSort.NAME)
    }
    var filter by rememberSaveable(stateSaver = TitleFilterSaver) { mutableStateOf(TitleFilter.ALL) }
    var yearFrom by rememberSaveable { mutableStateOf<Int?>(null) }
    var yearTo by rememberSaveable { mutableStateOf<Int?>(null) }
    val yearSpan = yearFrom?.let { from -> YearSpan(from, yearTo ?: from) }
    val years = remember(titles) { titles.mapNotNull(::vodReleaseYear).distinct().sortedDescending() }
    val matches = titles.filter {
        (yearSpan == null || yearSpan.contains(vodReleaseYear(it))) && when (filter) {
            TitleFilter.ALL -> true
            TitleFilter.WATCHLIST -> isSaved(it)
        }
    }
    val sorted = remember(matches, sort) { sortTitles(matches, sort) { it } }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        TitleSortButton(sort) { sort = it }
        TitleFilterButton(filter) { filter = it }
        if (years.isNotEmpty()) YearFilterButton(years, yearSpan) { span ->
            yearFrom = span?.from
            yearTo = span?.to
        }
    }
    val allRow = rememberLazyListState()
    // Which row the title was opened from ("hero", "all", "new"): Back returns there, one step back.
    var lastShelf by rememberSaveable { mutableStateOf("all") }
    val returnIndex = returnTitle?.let { target -> sorted.indexOfFirst { it == target } } ?: -1
    val returnFocus = remember { FocusRequester() }
    LaunchedEffect(returnTitle, returnIndex, focusFirstTitle) {
        if (returnIndex >= 0 && lastShelf != "all") return@LaunchedEffect
        if (returnIndex >= 0) {
            if (allRow.layoutInfo.visibleItemsInfo.none { it.index == returnIndex }) allRow.scrollToItem(returnIndex)
        } else if (returnTitle != null) onTitleFocusRestored()
    }
    BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
        val compact = maxWidth < 600.dp || maxHeight < 430.dp
        val cardWidth = if (compact) 112.dp else 150.dp
        val popular = sorted.filter { it.popularity != null }.sortedByDescending { it.popularity }
            .ifEmpty { sorted }.take(2)
        val heroHeight = (maxHeight * if (compact) 0.30f else 0.36f).coerceIn(150.dp, 300.dp)
        val heroWidth = maxWidth * 0.86f
        LazyColumn(
            Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp)
        ) {
            if (matches.isEmpty()) item { Text(stringResource(Res.string.no_matching_titles)) }
            if (sorted.isNotEmpty()) item(key = "shelf-all") {
                TitleShelf(
                    title = categoryTitle,
                    titles = sorted, cardWidth = cardWidth, state = allRow,
                    focusIndex = returnIndex.takeIf { it >= 0 && lastShelf == "all" } ?: if (focusFirstTitle) 0 else -1,
                    focusRequester = returnFocus,
                    newEpisodes = newEpisodes, onFocusRestored = onTitleFocusRestored,
                    isSaved = isSaved,
                    onLongPress = onLongPress,
                    hasMore = hasMore, onEndReached = onLoadMore,
                    onSelect = { lastShelf = "all"; onSelect(it) }
                )
            }
            val withNewEpisodes = sorted.filter { newEpisodes(it) > 0 }
            if (withNewEpisodes.isNotEmpty()) item(key = "shelf-new-episodes") {
                TitleShelf(
                    title = stringResource(Res.string.catalog_shelf_new_episodes),
                    titles = withNewEpisodes, cardWidth = cardWidth,
                    focusIndex = if (lastShelf == "new" && returnTitle != null) withNewEpisodes.indexOf(returnTitle) else -1,
                    focusRequester = returnFocus,
                    newEpisodes = newEpisodes, onFocusRestored = onTitleFocusRestored,
                    isSaved = isSaved,
                    onLongPress = onLongPress,
                    onSelect = { lastShelf = "new"; onSelect(it) }
                )
            }
            if (popular.isNotEmpty()) item(key = "hero-popular") {
                // Below the titles, with its heading, so it is clear what the two big cards are.
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stringResource(Res.string.vod_category_popular), style = MaterialTheme.typography.titleMedium)
                LazyRow(
                    Modifier.fillMaxWidth().height(heroHeight).focusRestorer(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(popular, key = { _, title -> "hero-${posterShelfKey(title)}" }) { index, title ->
                        val restoreHere = lastShelf == "hero" && returnTitle != null && title == returnTitle
                        if (restoreHere) LaunchedEffect(title) {
                            if (requestFocusSoon(returnFocus)) onTitleFocusRestored()
                        }
                        FeaturedTitle(
                            title = title,
                            height = heroHeight,
                            modifier = Modifier.width(heroWidth)
                                .then(if (restoreHere) Modifier.focusRequester(returnFocus) else Modifier),
                            onSelect = { lastShelf = "hero"; onSelect(title) },
                            saved = isSaved(title),
                            onLongPress = onLongPress?.let { press -> { press(title) } }
                        )
                    }
                }
                }
            }
        }
    }
}

@Composable
private fun FeaturedTitle(
    title: PortalTitle,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    saved: Boolean = false,
    onSelect: () -> Unit,
    onLongPress: (() -> Unit)? = null
) {
    var focused by remember { mutableStateOf(false) }
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = if (focused || hovered) BorderStroke(3.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = modifier.fillMaxWidth().height(height).onFocusChanged { focused = it.isFocused }
            .hoverable(interactions, enabled = true)
            .combinedClickable(interactionSource = interactions, indication = null, onLongClick = onLongPress) { onSelect() }
    ) {
        Box(Modifier.fillMaxSize()) {
            Text(title.name.take(1), Modifier.align(Alignment.Center), style = MaterialTheme.typography.displayLarge)
            PortalImage(titlePoster(title), Modifier.fillMaxSize())
            Box(
                Modifier.fillMaxSize().background(
                    Brush.horizontalGradient(
                        0f to Color(0xF2080C12), 0.48f to Color(0xA8080C12), 1f to Color(0x18080C12)
                    )
                )
            )
            if (saved) WatchlistMark(Modifier.align(Alignment.TopEnd).padding(10.dp))
            Column(
                Modifier.align(Alignment.BottomStart).fillMaxWidth(0.78f).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(displayVodTitle(title), style = MaterialTheme.typography.headlineSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val details = listOfNotNull(vodReleaseYear(title)?.toString(), title.description?.takeIf { it.isNotBlank() })
                if (details.isNotEmpty()) Text(
                    details.joinToString(" · "), style = MaterialTheme.typography.bodySmall,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                Text(stringResource(Res.string.catalog_featured_action), color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun TitleShelf(
    title: String,
    titles: List<PortalTitle>,
    cardWidth: androidx.compose.ui.unit.Dp,
    state: LazyListState = rememberLazyListState(),
    focusIndex: Int = -1,
    focusRequester: FocusRequester? = null,
    newEpisodes: (PortalTitle) -> Int,
    onFocusRestored: () -> Unit = {},
    isSaved: (PortalTitle) -> Boolean = { false },
    onLongPress: ((PortalTitle) -> Unit)? = null,
    /** The portal has more titles: an arrow after the last one, and they load when the end comes near. */
    hasMore: Boolean = false,
    onEndReached: (() -> Unit)? = null,
    onSelect: (PortalTitle) -> Unit
) {
    if (hasMore && onEndReached != null) LaunchedEffect(state, titles.size) {
        androidx.compose.runtime.snapshotFlow { state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { last -> if (last >= titles.size - 4) onEndReached() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (title.isNotBlank()) Text(title, style = MaterialTheme.typography.titleMedium)
        LazyRow(
            // Coming back into the row (e.g. Up from "Beliebt") lands on the title that had the focus last.
            Modifier.fillMaxWidth().height(cardWidth * 1.67f + 48.dp).focusRestorer(),
            state = state,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(titles, key = { index, item -> "${posterShelfKey(item)}-$index" }) { index, item ->
                val shouldRestore = index == focusIndex && focusRequester != null
                if (shouldRestore) LaunchedEffect(item) {
                    if (requestFocusSoon(focusRequester)) onFocusRestored()
                }
                PosterShelfCard(
                    item, cardWidth, newEpisodes(item),
                    modifier = if (shouldRestore) Modifier.focusRequester(focusRequester) else Modifier,
                    onFocused = if (shouldRestore) onFocusRestored else null,
                    onLongPress = onLongPress?.let { press -> { press(item) } },
                    saved = isSaved(item),
                    onSelect = { onSelect(item) }
                )
            }
            // More titles follow (they load by themselves): an arrow after the last one; gone when there are no more.
            if (hasMore) item(key = "more-titles") {
                Box(Modifier.width(cardWidth * 0.45f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Text("›", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/**
 * Back from a title: the card may not be laid out in the first frame, and a single failed try
 * left the focus on the categories. Tries for a few frames until the card takes the focus.
 */
private suspend fun requestFocusSoon(requester: FocusRequester): Boolean {
    repeat(12) {
        withFrameNanos { }
        if (runCatching { requester.requestFocus() }.getOrDefault(false)) return true
    }
    return false
}

private fun posterShelfKey(title: PortalTitle): String = listOfNotNull(
    title.imdbId, title.tmdbId, title.id, title.year?.toString(), displayVodTitle(title)
).joinToString("|")

@Composable
fun PosterShelfCard(
    title: PortalTitle,
    width: androidx.compose.ui.unit.Dp,
    unseen: Int,
    modifier: Modifier = Modifier,
    onFocused: (() -> Unit)? = null,
    caption: String? = null,
    onLongPress: (() -> Unit)? = null,
    /** On the watchlist: a small mark in the top right corner. */
    saved: Boolean = false,
    onSelect: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val highlighted = focused || hovered
    Surface(
        modifier = modifier.width(width).fillMaxHeight().onFocusChanged {
            focused = it.isFocused
            if (it.isFocused) onFocused?.invoke()
        }.hoverable(interactions, enabled = true)
            .combinedClickable(interactionSource = interactions, indication = null, onLongClick = onLongPress) { onSelect() },
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
        border = if (highlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
    ) {
        Column {
            Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))) {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.secondaryContainer), contentAlignment = Alignment.Center) {
                    Text(title.name.take(1), style = MaterialTheme.typography.headlineMedium)
                }
                PortalImage(titlePoster(title), Modifier.fillMaxSize())
                if (unseen > 0) Surface(
                    Modifier.align(Alignment.TopStart).padding(5.dp),
                    color = MaterialTheme.colorScheme.primary, shape = RoundedCornerShape(6.dp)
                ) { Text(stringResource(Res.string.new_episode_count, unseen), Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary, maxLines = 1) }
                if (saved) WatchlistMark(Modifier.align(Alignment.TopEnd).padding(6.dp))
            }
            Text(
                displayVodTitle(title), Modifier.fillMaxWidth().padding(horizontal = 7.dp, vertical = 6.dp),
                style = MaterialTheme.typography.labelMedium, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            // For example the resume position or the air date of the next episode.
            if (caption != null) Text(
                caption, Modifier.fillMaxWidth().padding(start = 7.dp, end = 7.dp, bottom = 6.dp),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary,
                maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun Poster(title: PortalTitle, modifier: Modifier) {
    Box(
        modifier.aspectRatio(2f / 3).background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(title.name.take(1), style = MaterialTheme.typography.headlineLarge)
        PortalImage(titlePoster(title), Modifier.fillMaxSize())
    }
}

@Composable
fun TitleDetails(
    title: PortalTitle,
    section: PortalSection,
    metadataRating: Double?,
    ageRating: Int? = null,
    metadataProvider: String?,
    favorite: Boolean,
    saved: Boolean,
    newEpisodes: Int,
    upcomingEpisode: String?,
    resumeLabel: String?,
    onResume: (() -> Unit)?,
    /** Watched share of what "Fortsetzen" continues, shown on the button. */
    resumePercent: Int? = null,
    firstEpisodeAction: (() -> Unit)?,
    firstEpisodeLabel: String?,
    focusPrimary: Boolean,
    onPrimaryFocused: () -> Unit,
    compact: Boolean,
    onBack: () -> Unit,
    onPlay: () -> Unit,
    watchProgress: EpisodeCardProgress?,
    onWatchStatus: (() -> Unit)?,
    onFavorite: () -> Unit,
    onWatch: () -> Unit,
    onCast: (() -> Unit)? = null,
    /** Opens the choice of the portal to play from (shown when the title is on several portals). */
    portalLabel: String? = null,
    onPortal: (() -> Unit)? = null,
    /** Up from the buttons: true when it was used (e.g. to scroll the description back into view first). */
    onUpFromActions: (() -> Boolean)? = null
) {
    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        // On the watchlist: the same mark as on the cards, top right on the poster.
        Box(Modifier.width(if (compact) 72.dp else 116.dp)) {
            Poster(title, Modifier.fillMaxWidth().clip(MaterialTheme.shapes.medium))
            if (saved) WatchlistMark(Modifier.align(Alignment.TopEnd).padding(if (compact) 4.dp else 6.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(if (compact) 3.dp else 8.dp)) {
            Text(
                displayVodTitle(title), style = if (compact) MaterialTheme.typography.titleMedium else MaterialTheme.typography.headlineSmall,
                maxLines = if (compact) 1 else 2, overflow = TextOverflow.Ellipsis
            )
            vodReleaseYear(title)?.let { Text(stringResource(Res.string.title_year, it)) }
            ageRating?.let { Text(stringResource(Res.string.kids_age_value, it), color = MaterialTheme.colorScheme.primary) }
            if (metadataProvider != null) {
                Text(metadataRating?.let { stringResource(Res.string.metadata_rating, metadataProvider, ratingText(it.toDouble())) }
                    ?: stringResource(Res.string.metadata_details_source, metadataProvider),
                    color = MaterialTheme.colorScheme.primary)
            }
            if (newEpisodes > 0) Text(
                stringResource(Res.string.new_episode_count, newEpisodes),
                color = MaterialTheme.colorScheme.primary
            )
            upcomingEpisode?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
            title.addedAt?.let {
                val date = formatLocalTime(it, "dd.MM.yyyy")
                Text(stringResource(Res.string.title_added, date))
            }
            resumeLabel?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            val leftEdge = Modifier.onHorizontalRemote(allowRight = false) { onBack() }
            val primaryFocus = remember { FocusRequester() }
            val primaryAction = onResume ?: firstEpisodeAction
                ?: onPlay.takeIf { section == PortalSection.MOVIES }
            LaunchedEffect(focusPrimary, primaryAction != null) {
                if (focusPrimary && primaryAction != null) {
                    withFrameNanos { }
                    if (primaryFocus.requestFocus()) onPrimaryFocused()
                }
            }
            Row(Modifier.onPreviewKeyEvent { event ->
                event.type == androidx.compose.ui.input.key.KeyEventType.KeyDown &&
                    event.key == androidx.compose.ui.input.key.Key.DirectionUp && onUpFromActions?.invoke() == true
            }.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (primaryAction != null) MenuButton(
                    when {
                        onResume != null -> stringResource(Res.string.resume_playback) +
                            (resumePercent?.takeIf { it > 0 }?.let { " · " + stringResource(Res.string.percent_value, it) } ?: "")
                        firstEpisodeAction != null -> firstEpisodeLabel.orEmpty()
                        else -> stringResource(Res.string.play_movie)
                    },
                    leftEdge.focusRequester(primaryFocus),
                    onClick = primaryAction
                )
                if (section == PortalSection.MOVIES && onResume != null) {
                    MenuButton(stringResource(Res.string.play_movie), Modifier, onClick = onPlay)
                }
                // Favourites and watchlist are one list ("Merkliste"), synchronised with Trakt when connected.
                val watchlistModifier = if (section == PortalSection.SERIES && primaryAction == null) leftEdge else Modifier
                MenuButton(stringResource(Res.string.watchlist), watchlistModifier, selected = saved, onClick = onWatch)
                onCast?.let { MenuButton(stringResource(Res.string.cast), Modifier, onClick = it) }
                onWatchStatus?.let { MenuButton(stringResource(Res.string.watched_status), Modifier, onClick = it) }
                onPortal?.let { MenuButton(portalLabel ?: stringResource(Res.string.title_portal_auto), Modifier, onClick = it) }
            }
            watchProgress?.let { WatchProgress(it) }
            Text(
                germanDescription(title.description) ?: stringResource(Res.string.no_german_description),
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
                maxLines = if (section == PortalSection.SERIES) Int.MAX_VALUE else 5,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class EpisodeCardProgress(val completed: Boolean, val position: Long, val duration: Long) {
    /** Watched share 0..1: a finished episode counts fully, a started one by its position. */
    val share: Float get() = when {
        completed -> 1f
        duration > 0L -> (position.toFloat() / duration).coerceIn(0f, 1f)
        else -> 0f
    }
}

/** Watched share of several episodes in percent (0 for none). */
fun watchedPercent(progress: List<EpisodeCardProgress>): Int =
    if (progress.isEmpty()) 0 else (progress.sumOf { it.share.toDouble() } * 100 / progress.size).toInt()

@Composable
private fun WatchProgress(progress: EpisodeCardProgress) {
    // A started episode or film also shows how much of it is watched ("Angefangen · 42 %").
    val started = !progress.completed && progress.position > 0
    val percent = (progress.share * 100).toInt().takeIf { started && progress.duration > 0 && it > 0 }
    Text(stringResource(when {
        progress.completed -> Res.string.episode_watched
        started -> Res.string.episode_in_progress
        else -> Res.string.episode_unwatched
    }) + (percent?.let { " · " + stringResource(Res.string.percent_value, it) } ?: ""), style = MaterialTheme.typography.labelSmall)
    if (progress.completed || progress.duration > 0) {
        LinearProgressIndicator(
            progress = { if (progress.completed) 1f else (progress.position.toFloat() / progress.duration).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
fun SeriesSeasons(
    modifier: Modifier,
    scroll: LazyListState,
    series: PortalTitle,
    seasons: List<PortalSeason>?,
    selected: PortalSeason?,
    failed: Boolean,
    unseen: Set<String>,
    onSeason: (PortalSeason) -> Unit,
    onSeasonWatchStatus: (PortalSeason) -> Unit,
    onEpisodeWatchStatus: (PortalSeason, PortalTitle) -> Unit,
    episodeProgress: (PortalSeason, PortalTitle) -> EpisodeCardProgress,
    metadata: Map<Pair<Int, Int>, TmdbEpisodeDetails>,
    onEpisode: (PortalSeason, PortalTitle) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    /** A started episode from its beginning ("Von vorne"); null: only "Fortsetzen". */
    onEpisodeFromStart: ((PortalSeason, PortalTitle) -> Unit)? = null,
    header: @Composable () -> Unit
) {
    val leftEdge = Modifier.onHorizontalRemote(allowRight = false) { onBack() }
    LazyColumn(modifier.fillMaxWidth(), state = scroll, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "overview") { header() }
        item(key = "seasons") {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Watched share of the whole series, once all seasons have their episodes.
                val seriesPercent = seasons?.takeIf { list -> list.isNotEmpty() && list.all { it.episodes.isNotEmpty() } }
                    ?.let { list -> watchedPercent(list.flatMap { season -> season.episodes.map { episodeProgress(season, it) } }) }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.seasons), style = MaterialTheme.typography.titleMedium)
                    seriesPercent?.takeIf { it > 0 }?.let {
                        Text(stringResource(Res.string.watched_percent, it), style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary)
                    }
                }
                if (seasons == null && !failed) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (failed || seasons?.isEmpty() == true) {
                    Text(stringResource(Res.string.no_episodes))
                    MenuButton(stringResource(Res.string.series_retry_seasons), leftEdge, onClick = onRetry)
                }
                if (!seasons.isNullOrEmpty()) {
                    LazyRow(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(seasons) { index, season ->
                            MenuButton(seasonLabel(season, series), if (index == 0) leftEdge else Modifier, selected = selected == season) {
                                onSeason(season)
                            }
                        }
                    }
                }
            }
        }
        for (season in selected?.let(::listOf) ?: seasons.orEmpty()) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(seasonLabel(season, series), style = MaterialTheme.typography.titleMedium)
                    if (season.episodes.isNotEmpty()) {
                        MenuButton(stringResource(Res.string.season_watched_status), Modifier) { onSeasonWatchStatus(season) }
                        // Next to the season status: how much of this season is watched.
                        Text(stringResource(Res.string.watched_percent, watchedPercent(season.episodes.map { episodeProgress(season, it) })),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            items(season.episodes) { episode ->
                val label = episode.episode?.let { number ->
                    if (episode.name == season.title.name || episode.name == series.name) {
                        stringResource(Res.string.episode_number, number)
                    } else stringResource(Res.string.episode_title, episode.name, number)
                } ?: episode.name
                val progress = episodeProgress(season, episode)
                val details = season.number?.let { number ->
                    episode.episode?.toIntOrNull()?.let { metadata[number to it] }
                }
                // One tile per episode: picture, title, description and progress belong together.
                // Not started: the tile itself plays. Started: "Fortsetzen" and "Von vorne".
                val started = !progress.completed && progress.position > 0
                val entry = if (seriesEpisodeKey(season, episode) in unseen) {
                    stringResource(Res.string.new_episode_entry, label)
                } else label
                var focused by remember { mutableStateOf(false) }
                val tileModifier = if (started) Modifier else leftEdge.onFocusChanged { focused = it.isFocused }
                    .clickable { onEpisode(season, episode) }
                Surface(
                    tileModifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = if (focused) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.surfaceContainer,
                    border = if (focused) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                ) {
                    Row(Modifier.padding(8.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            Modifier.width(112.dp).aspectRatio(16f / 9f).clip(MaterialTheme.shapes.medium)
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(label, Modifier.padding(4.dp), style = MaterialTheme.typography.labelSmall, maxLines = 2)
                            PortalImage(details?.picture ?: episode.poster ?: series.poster ?: season.title.poster, Modifier.fillMaxSize())
                        }
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(entry, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall,
                                    maxLines = 1, overflow = TextOverflow.Ellipsis)
                                MenuButton(stringResource(Res.string.watched_status), Modifier) { onEpisodeWatchStatus(season, episode) }
                            }
                            val description = germanDescription(details?.description) ?: germanDescription(episode.description)
                            Text(
                                description ?: stringResource(Res.string.no_german_episode_description),
                                style = MaterialTheme.typography.bodySmall, maxLines = 3, overflow = TextOverflow.Ellipsis
                            )
                            WatchProgress(progress)
                            if (started) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                MenuButton(stringResource(Res.string.episode_resume), leftEdge) { onEpisode(season, episode) }
                                if (onEpisodeFromStart != null) MenuButton(stringResource(Res.string.episode_from_start), Modifier) {
                                    onEpisodeFromStart(season, episode)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun seasonLabel(season: PortalSeason, series: PortalTitle): String = when {
    season.number != null -> stringResource(Res.string.season_number, season.number!!)
    season.title.name != series.name -> season.title.name
    else -> stringResource(Res.string.unnumbered_season)
}

/** The watchlist mark of a card: a bookmark on a small circle in the accent colour, top right. */
@Composable
fun WatchlistMark(modifier: Modifier = Modifier) {
    Box(
        modifier.size(26.dp)
            .shadow(4.dp, androidx.compose.foundation.shape.CircleShape)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(accentBrush())
            .border(1.dp, Color.White.copy(alpha = 0.35f), androidx.compose.foundation.shape.CircleShape),
        contentAlignment = Alignment.Center
    ) {
        androidx.compose.material3.Icon(
            org.jetbrains.compose.resources.painterResource(Res.drawable.ic_watchlist_mark),
            contentDescription = stringResource(Res.string.watchlist),
            tint = Color.White,
            modifier = Modifier.size(14.dp)
        )
    }
}

/**
 * A rating with one decimal ("7,5"; "7.5" in English): the shared texts only fill in plain values,
 * a "%.1f" in a text was shown as it is.
 */
private fun ratingText(value: Double): String {
    val tenths = kotlin.math.round(value * 10).toLong()
    val text = "${tenths / 10}.${kotlin.math.abs(tenths % 10)}"
    return if (androidx.compose.ui.text.intl.Locale.current.language == "en") text else text.replace('.', ',')
}

/**
 * The poster a film or series card shows. By default the portal's; the Android app puts in its order
 * TMDB, then Trakt, then TVmaze, the portal's only last (the same picture on every device).
 */
val LocalTitlePoster = androidx.compose.runtime.staticCompositionLocalOf<@Composable (PortalTitle) -> String?> { { it.poster } }

@Composable
fun titlePoster(title: PortalTitle): String? = LocalTitlePoster.current(title)
