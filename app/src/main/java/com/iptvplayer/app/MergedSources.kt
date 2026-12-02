package com.iptvplayer.app

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.iptvplayer.shared.data.StalkerChannel
import com.iptvplayer.shared.ui.ChannelEdits
import com.iptvplayer.shared.ui.MenuButton
import com.iptvplayer.shared.ui.SettingRow
import com.iptvplayer.shared.ui.SettingsDialog

/** One source entry of a merged channel: what is shown, its key, and whether it was matched by hand. */
internal class MergedEntry(val label: String, val key: String, val manual: Boolean, val name: String = label)

/**
 * The entries put into other channels by hand applied to [groups]. Edits stored with the old key form
 * (by stream command, lost when a portal changes its token) are moved to the current keys and saved.
 */
internal suspend fun applyStoredVariantHomes(
    groups: List<com.iptvplayer.shared.data.LiveChannelGroup>, homes: Map<String, String>, names: Map<String, String>
): List<com.iptvplayer.shared.data.LiveChannelGroup> {
    val migrated = com.iptvplayer.shared.data.migrateVariantKeys(groups, homes, names)
        ?: return com.iptvplayer.shared.data.applyVariantHomes(groups, homes)
    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
        ChannelEdits.replaceVariantEdits(migrated.first, migrated.second)
    }
    return com.iptvplayer.shared.data.applyVariantHomes(groups, migrated.first)
}

/** Marks an entry split off as a channel of its own into a chosen category (no entry key starts so). */
internal const val OWN_IN_CATEGORY = "category:"

/** Where a wrongly merged entry goes: a channel of the same category, or of another one. */
private enum class EntryMove { SAME, OTHER }

/** "Alle Sender zeigen": one source with its channels as the source lists them. */
internal class SourceEntries(val source: String, val rows: List<SourceRow>)

/** A channel as the source lists it, the merged channel it is in, and that channel's category. */
internal class SourceRow(val entry: MergedEntry, val channel: StalkerChannel, val category: String?)

/** How many rows "Alle Sender zeigen" builds at once (the page is not a lazy list). */
private const val ALL_ROWS_STEP = 300

/** A channel of a source with where it is now (category: channel) in green brackets. */
@Composable
private fun AssignedEntryRow(name: String, assigned: String, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val colors = MaterialTheme.colorScheme
    androidx.compose.material3.Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().onFocusChanged { focused = it.isFocused },
        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
        color = if (focused) colors.surfaceContainerHighest else colors.surfaceContainerHigh,
        border = if (focused) androidx.compose.foundation.BorderStroke(2.dp, colors.primary) else null
    ) {
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                append(name)
                if (assigned.isNotEmpty()) {
                    append("  ")
                    withStyle(androidx.compose.ui.text.SpanStyle(color = androidx.compose.ui.graphics.Color(0xFF4CAF50))) {
                        append("($assigned)")
                    }
                }
            },
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/**
 * Einstellungen > Quellen > "Zusammengeführte Quellen", step by step:
 * categories (with their channel count) > channels of a category (search jumps to a channel) > the
 * entries of a channel (source, its name there, country) > what to do with an entry: into a channel of
 * this category or of another one (asked first), on its own, or back to the automatic match.
 * A long press on a channel moves the whole channel into another category (asked first).
 * The focus never starts on the search: it is on the entry chosen last there, else the first one.
 */
@Composable
internal fun MergedSourcesPage(
    categories: Map<String, List<StalkerChannel>>,
    entries: (StalkerChannel) -> List<MergedEntry>,
    anchor: (StalkerChannel) -> String?,
    allEntries: () -> List<SourceEntries>,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    // "Alle Sender zeigen": every channel of the chosen countries per source, without the merging.
    var showAll by remember { mutableStateOf(false) }
    var fromAll by remember { mutableStateOf(false) }
    var allSearch by remember { mutableStateOf("") }
    var allLimit by remember { mutableStateOf(ALL_ROWS_STEP) }
    var lastAll by remember { mutableStateOf<String?>(null) }
    var newCategory by remember { mutableStateOf(false) }
    // Several channels chosen in "Alle Sender zeigen" are assigned together.
    var picking by remember { mutableStateOf(false) }
    val picked = remember { androidx.compose.runtime.mutableStateListOf<SourceRow>() }
    // A new channel of its own is being named; the value is where it goes ("" = its category).
    var naming by remember { mutableStateOf<String?>(null) }
    var category by remember { mutableStateOf<String?>(null) }
    var channel by remember { mutableStateOf<StalkerChannel?>(null) }
    var entry by remember { mutableStateOf<MergedEntry?>(null) }
    var entryMove by remember { mutableStateOf<EntryMove?>(null) }
    var pickCategory by remember { mutableStateOf<String?>(null) }
    var entryTarget by remember { mutableStateOf<StalkerChannel?>(null) }
    var ownInto by remember { mutableStateOf<String?>(null) }
    var moving by remember { mutableStateOf<StalkerChannel?>(null) }
    var target by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Pair<String, StalkerChannel?>?>(null) }
    // What was chosen last on each step: the focus comes back there.
    var lastCategory by remember { mutableStateOf<String?>(null) }
    var lastChannel by remember { mutableStateOf<StalkerChannel?>(null) }
    var lastEntry by remember { mutableStateOf<String?>(null) }
    var lastOption by remember { mutableStateOf(0) }
    var lastPickCategory by remember { mutableStateOf<String?>(null) }
    var lastPick by remember { mutableStateOf<StalkerChannel?>(null) }
    val back: () -> Unit = {
        when {
            target != null -> target = null
            moving != null -> moving = null
            naming != null -> naming = null
            newCategory -> newCategory = false
            pickCategory != null -> pickCategory = null
            entryMove != null -> entryMove = null
            entry != null && fromAll -> {
                // Opened from "Alle Sender zeigen": back to that list.
                entry = null
                channel = null
                category = null
                fromAll = false
            }
            entry != null -> entry = null
            channel != null -> channel = null
            category != null -> category = null
            picking -> {
                picking = false
                picked.clear()
            }
            showAll -> showAll = false
            else -> onDismiss()
        }
    }
    // Back goes one step at a time, then out of the page.
    androidx.activity.compose.BackHandler(enabled = category != null || moving != null || showAll) { back() }
    val title = when {
        moving != null -> ChannelEdits.label(moving!!)
        entry != null -> if (picked.size > 1) stringResource(R.string.merged_picked_title, picked.size) else entry!!.label
        showAll -> stringResource(R.string.merged_show_all)
        channel != null -> ChannelEdits.label(channel!!)
        category != null -> ChannelEdits.categoryLabel(category!!, category!!)
        else -> stringResource(R.string.merged_sources_title)
    }
    // The row that gets the focus on each step (not "Zurück", not the search).
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(category, channel, entry, entryMove, pickCategory, moving, target, showAll, newCategory, naming, picking) {
        androidx.compose.runtime.withFrameNanos { }
        runCatching { focus.requestFocus() }
    }
    fun Modifier.focusHere(here: Boolean) = if (here) then(Modifier.focusRequester(focus)) else this
    fun entryDone() {
        android.widget.Toast.makeText(context, R.string.merged_variant_done, android.widget.Toast.LENGTH_SHORT).show()
        entryTarget = null
        pickCategory = null
        entryMove = null
        newCategory = false
        naming = null
        picked.clear()
        picking = false
        entry = null
        channel = null
        if (fromAll) {
            category = null
            fromAll = false
        }
    }
    // The entries an action applies to: the chosen ones, else the one entry.
    fun acting(): List<String> = picked.map { it.entry.key }.ifEmpty { listOfNotNull(entry?.key) }
    val ownCategories = categories.filterKeys { it != ChannelEdits.favoritesCategory }
    SettingsDialog(title, back) {
        val movingChannel = moving
        val shownCategory = category
        val shownChannel = channel
        val shownEntry = entry
        val move = entryMove
        when {
            movingChannel != null && target != null -> {
                val into = target!!
                val others = categories[into].orEmpty().filter { it != movingChannel }
                Text(stringResource(R.string.merged_move_choose_position), style = MaterialTheme.typography.bodySmall)
                others.forEachIndexed { index, before ->
                    SettingRow(ChannelEdits.label(before), Modifier.focusHere(index == 0)) { confirm = into to before }
                }
                SettingRow(stringResource(R.string.merged_move_at_end), Modifier.focusHere(others.isEmpty())) { confirm = into to null }
            }
            movingChannel != null -> {
                Text(stringResource(R.string.merged_move_choose_category), style = MaterialTheme.typography.bodySmall)
                categories.keys.forEachIndexed { index, name ->
                    SettingRow(ChannelEdits.categoryLabel(name, name), Modifier.focusHere(index == 0)) { target = name }
                }
            }
            shownEntry != null && naming != null -> {
                // The new channel's name (the cleaned name of the first entry, can be changed); the other
                // chosen entries join it.
                NamePage(shownEntry.name, stringResource(R.string.merged_channel_name), focus, onReset = null) { name ->
                    val keys = acting()
                    ChannelEdits.setVariantHome(keys.first(), naming!!)
                    keys.drop(1).forEach { ChannelEdits.setVariantHome(it, keys.first()) }
                    ChannelEdits.setVariantName(keys.first(), name.takeIf { it.trim() != shownEntry.name })
                    entryDone()
                }
            }
            shownEntry != null && newCategory -> {
                // A new category with this entry as a channel of its own in it.
                NamePage("", stringResource(R.string.new_category_name), focus, onReset = null) { name ->
                    ChannelEdits.addCategory(name)?.let { naming = OWN_IN_CATEGORY + it }
                    newCategory = false
                }
            }
            shownEntry != null && move == EntryMove.OTHER && pickCategory == null -> {
                // Another category: the categories with their channel count, like at the start.
                Text(stringResource(R.string.merged_move_choose_category), style = MaterialTheme.typography.bodySmall)
                val focused = lastPickCategory?.takeIf { it in ownCategories } ?: ownCategories.keys.firstOrNull()
                ownCategories.forEach { (name, items) ->
                    SettingRow("${ChannelEdits.categoryLabel(name, name)}: ${items.size}", Modifier.focusHere(name == focused)) {
                        if (lastPickCategory != name) lastPick = null
                        lastPickCategory = name
                        pickCategory = name
                    }
                }
            }
            shownEntry != null && move != null -> {
                // A channel of this category (or of the chosen one): asked before the entry moves there.
                Text(stringResource(R.string.merged_variant_choose, shownEntry.label), style = MaterialTheme.typography.bodySmall)
                val from = if (move == EntryMove.SAME) shownCategory else pickCategory
                val choices = categories[from].orEmpty().filter { it != shownChannel }
                if (move == EntryMove.OTHER && from != null) SettingRow(stringResource(R.string.merged_variant_own_here)) { naming = OWN_IN_CATEGORY + from }
                JumpChannelList(choices, lastPick?.takeIf { it in choices } ?: choices.firstOrNull(), focus) {
                    lastPick = it
                    entryTarget = it
                }
            }
            shownEntry != null -> {
                val options = listOfNotNull(
                    stringResource(R.string.merged_variant_same) to { lastPick = null; entryMove = EntryMove.SAME },
                    stringResource(R.string.merged_variant_other) to { entryMove = EntryMove.OTHER },
                    stringResource(R.string.merged_variant_new_category) to { newCategory = true },
                    stringResource(R.string.merged_variant_own) to { naming = "" },
                    if (shownEntry.manual || picked.any { it.entry.manual }) stringResource(R.string.merged_variant_auto) to {
                        acting().forEach { ChannelEdits.setVariantHome(it, null) }; entryDone()
                    } else null
                )
                options.forEachIndexed { index, (label, action) ->
                    SettingRow(label, Modifier.focusHere(index == lastOption.coerceAtMost(options.size - 1))) {
                        lastOption = index
                        action()
                    }
                }
            }
            showAll -> {
                // Every channel as its source lists it (only the chosen countries), per source; in green
                // where it is now. The search filters here.
                Text(stringResource(R.string.merged_all_hint), style = MaterialTheme.typography.bodySmall)
                TvTyping(Modifier.fillMaxWidth()) {
                    androidx.compose.material3.OutlinedTextField(
                        value = allSearch, onValueChange = { allSearch = it; allLimit = ALL_ROWS_STEP }, singleLine = true,
                        label = { Text(stringResource(R.string.merged_search_filter)) },
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions { finish() },
                        modifier = fieldModifier
                    )
                }
                if (!picking) SettingRow(stringResource(R.string.merged_pick_several)) { picking = true } else {
                    SettingRow(stringResource(R.string.merged_pick_assign, picked.size), enabled = picked.isNotEmpty()) {
                        val first = picked.first()
                        lastOption = 0
                        fromAll = true
                        category = first.category
                        channel = first.channel
                        entry = first.entry
                    }
                    SettingRow(stringResource(R.string.merged_pick_cancel)) { picking = false; picked.clear() }
                }
                val sources = remember(categories, ChannelEdits.variantHomes) { allEntries() }
                val shown = sources.map { source ->
                    source.source to source.rows.filter { allSearch.isBlank() || com.iptvplayer.shared.matchesSearch(it.entry.label, allSearch) }
                }.filter { it.second.isNotEmpty() }
                val total = shown.sumOf { it.second.size }
                val focused = shown.flatMap { it.second }.firstOrNull { it.entry.key == lastAll }?.entry?.key
                    ?: shown.firstOrNull()?.second?.firstOrNull()?.entry?.key
                var budget = allLimit
                for ((source, rows) in shown) {
                    if (budget <= 0) break
                    Text(source, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp))
                    rows.take(budget).forEach { row ->
                        val assigned = row.category?.let { ChannelEdits.categoryLabel(it, it) + ": " }.orEmpty() + ChannelEdits.label(row.channel)
                        val chosen = picking && picked.any { it.entry.key == row.entry.key }
                        AssignedEntryRow((if (chosen) "✓ " else "") + row.entry.label, assigned, Modifier.focusHere(row.entry.key == focused)) {
                            lastAll = row.entry.key
                            if (picking) {
                                if (chosen) picked.removeAll { it.entry.key == row.entry.key } else picked += row
                                return@AssignedEntryRow
                            }
                            lastOption = 0
                            fromAll = true
                            category = row.category
                            channel = row.channel
                            entry = row.entry
                        }
                    }
                    budget -= rows.size
                }
                if (total > allLimit) SettingRow(stringResource(R.string.merged_more, total - allLimit)) { allLimit += ALL_ROWS_STEP }
            }
            shownChannel != null -> {
                Text(stringResource(R.string.merged_variant_hint), style = MaterialTheme.typography.bodySmall)
                val shown = entries(shownChannel)
                val focused = shown.firstOrNull { it.key == lastEntry } ?: shown.firstOrNull()
                val manualNote = stringResource(R.string.merged_variant_manual)
                shown.forEach { item ->
                    SettingRow(if (item.manual) item.label + " " + manualNote else item.label, Modifier.focusHere(item === focused)) {
                        if (lastEntry != item.key) lastOption = 0
                        lastEntry = item.key
                        entry = item
                    }
                }
            }
            shownCategory != null -> {
                Text(stringResource(R.string.merged_sources_channel_hint), style = MaterialTheme.typography.bodySmall)
                val shown = categories[shownCategory].orEmpty()
                JumpChannelList(shown, lastChannel?.takeIf { it in shown } ?: shown.firstOrNull(), focus, onLongPress = { moving = it }) {
                    if (lastChannel != it) lastEntry = null
                    lastChannel = it
                    channel = it
                }
            }
            else -> {
                Text(stringResource(R.string.merged_sources_hint), style = MaterialTheme.typography.bodySmall)
                SettingRow(stringResource(R.string.merged_show_all)) { showAll = true }
                val focused = lastCategory?.takeIf { it in categories } ?: categories.keys.firstOrNull()
                categories.forEach { (name, items) ->
                    SettingRow("${ChannelEdits.categoryLabel(name, name)}: ${items.size}", Modifier.focusHere(name == focused)) {
                        if (lastCategory != name) lastChannel = null
                        lastCategory = name
                        category = name
                    }
                }
            }
        }
    }
    val pickedEntry = entry
    entryTarget?.let { into ->
        if (pickedEntry == null) return@let
        AlertDialog(
            onDismissRequest = { entryTarget = null },
            text = { Text(stringResource(R.string.merged_variant_confirm, if (picked.size > 1) stringResource(R.string.merged_picked_title, picked.size) else pickedEntry.label, ChannelEdits.label(into))) },
            confirmButton = {
                TextButton(onClick = {
                    anchor(into)?.let { target -> acting().forEach { ChannelEdits.setVariantHome(it, target) } }
                    entryDone()
                }) { Text(stringResource(R.string.merged_move_yes)) }
            },
            dismissButton = { TextButton(onClick = { entryTarget = null }) { Text(stringResource(android.R.string.cancel)) } }
        )
    }
    ownInto?.let { into ->
        if (pickedEntry == null) return@let
        AlertDialog(
            onDismissRequest = { ownInto = null },
            text = { Text(stringResource(R.string.merged_variant_own_confirm, pickedEntry.label, ChannelEdits.categoryLabel(into, into))) },
            confirmButton = {
                TextButton(onClick = {
                    ChannelEdits.setVariantHome(pickedEntry.key, OWN_IN_CATEGORY + into)
                    ownInto = null
                    entryDone()
                }) { Text(stringResource(R.string.merged_move_yes)) }
            },
            dismissButton = { TextButton(onClick = { ownInto = null }) { Text(stringResource(android.R.string.cancel)) } }
        )
    }
    confirm?.let { (into, before) ->
        val movingChannel = moving ?: return@let
        AlertDialog(
            onDismissRequest = { confirm = null },
            text = { Text(stringResource(R.string.merged_move_confirm, ChannelEdits.label(movingChannel), ChannelEdits.categoryLabel(into, into))) },
            confirmButton = {
                TextButton(onClick = {
                    // Into the favourites only a copy; elsewhere the channel moves.
                    if (into == ChannelEdits.favoritesCategory) ChannelEdits.addFavorite(movingChannel, into)
                    else ChannelEdits.moveToCategory(movingChannel, into, categories[into].orEmpty(), before)
                    confirm = null
                    target = null
                    moving = null
                    channel = null
                    lastCategory = into
                    lastChannel = movingChannel
                    category = into
                }) { Text(stringResource(R.string.merged_move_yes)) }
            },
            dismissButton = { TextButton(onClick = { confirm = null }) { Text(stringResource(android.R.string.cancel)) } }
        )
    }
}

/**
 * A list of channels with a search above it. The search does not filter: "Fertig" jumps to the first
 * channel whose name matches and focuses it. [focused] gets the page's focus (never the search).
 */
@Composable
private fun JumpChannelList(
    channels: List<StalkerChannel>,
    focused: StalkerChannel?,
    focus: androidx.compose.ui.focus.FocusRequester,
    onLongPress: ((StalkerChannel) -> Unit)? = null,
    onPick: (StalkerChannel) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var jumpTo by remember { mutableStateOf<StalkerChannel?>(null) }
    var jumps by remember { mutableStateOf(0) }
    val jump = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(jumps) {
        if (jumps == 0) return@LaunchedEffect
        androidx.compose.runtime.withFrameNanos { }
        runCatching { jump.requestFocus() }
    }
    TvTyping(Modifier.fillMaxWidth()) {
        androidx.compose.material3.OutlinedTextField(
            value = search, onValueChange = { search = it }, singleLine = true,
            label = { Text(stringResource(R.string.merged_search_channel)) },
            keyboardActions = androidx.compose.foundation.text.KeyboardActions {
                val match = channels.firstOrNull { com.iptvplayer.shared.matchesSearch(ChannelEdits.label(it), search) }
                if (match == null) {
                    finish()
                } else {
                    stop()
                    jumpTo = match
                    jumps++
                }
            },
            modifier = fieldModifier
        )
    }
    channels.forEach { item ->
        var modifier = Modifier.fillMaxWidth()
        if (item == focused) modifier = modifier.focusRequester(focus)
        if (item == jumpTo) modifier = modifier.focusRequester(jump)
        MenuButton(ChannelEdits.label(item), modifier, onLongPress = onLongPress?.let { { it(item) } }) { onPick(item) }
    }
}

/**
 * An own category without channels: only "+ Sender hinzufügen". It lists all channels (with a filter);
 * the chosen one goes into the category (kept after reloading).
 */
@Composable
internal fun AddChannelButton(category: String, all: List<StalkerChannel>) {
    var open by remember { mutableStateOf(false) }
    MenuButton("+  " + stringResource(R.string.category_add_channel), Modifier.fillMaxWidth()) { open = true }
    if (!open) return
    var filter by remember { mutableStateOf("") }
    SettingsDialog(ChannelEdits.categoryLabel(category, category), { open = false }) {
        TvTyping(Modifier.fillMaxWidth()) {
            androidx.compose.material3.OutlinedTextField(
                value = filter, onValueChange = { filter = it }, singleLine = true,
                label = { Text(stringResource(R.string.epg_name_filter)) },
                keyboardActions = androidx.compose.foundation.text.KeyboardActions { finish() },
                modifier = fieldModifier
            )
        }
        all.filter { filter.isBlank() || com.iptvplayer.shared.matchesSearch(ChannelEdits.label(it), filter) }.take(200).forEach { channel ->
            SettingRow(ChannelEdits.label(channel)) {
                if (category == ChannelEdits.favoritesCategory) ChannelEdits.addFavorite(channel, category)
                else ChannelEdits.moveToCategory(channel, category, emptyList(), null)
                open = false
            }
        }
    }
}

/**
 * The Live-TV categories: a channel put into another category by hand stays there; the favourites come
 * first (copies, the channels stay in their own categories too); own categories also while empty.
 */
internal fun groupLiveCategories(
    liveGroups: Map<StalkerChannel, com.iptvplayer.shared.data.LiveChannelGroup>,
    combine: Boolean,
    categoryNames: Map<com.iptvplayer.shared.data.LiveCategory, String>,
    uncategorized: String
): Map<String, List<StalkerChannel>> {
    val grouped = liveGroups.keys.groupBy { channel ->
        val group = liveGroups.getValue(channel)
        // An entry split off into another category ("Zusammengeführte Quellen") goes there.
        group.variants.singleOrNull()?.let { ChannelEdits.variantHomes[com.iptvplayer.shared.data.variantKey(it)] }
            ?.takeIf { it.startsWith(OWN_IN_CATEGORY) }?.removePrefix(OWN_IN_CATEGORY)
            ?: ChannelEdits.channelHomes[channel.name] ?: if (combine) categoryNames.getValue(group.description.category) else {
            val first = group.variants.first().item
            first.value.genreName?.takeIf(String::isNotBlank)
                ?: first.source.genres[first.value.genreId] ?: uncategorized
        }
    }
    val favorites = ChannelEdits.favoritesCategory?.let { name ->
        val byName = liveGroups.keys.associateBy { it.name }
        mapOf(name to ChannelEdits.favorites.mapNotNull { byName[it] })
    }.orEmpty()
    return favorites + grouped + ChannelEdits.customCategories.filter { it !in grouped }.associateWith { emptyList() }
}

/** With the viewer's own channel order, hidden channels and the chosen countries. */
internal fun arrangeLiveCategories(
    all: Map<String, List<StalkerChannel>>,
    liveGroups: Map<StalkerChannel, com.iptvplayer.shared.data.LiveChannelGroup>,
    countries: Set<String>,
    showHidden: Boolean
): Map<String, List<StalkerChannel>> = all.mapValues { (category, items) ->
    ChannelEdits.arrange(category, if (countries.isEmpty()) items else items.filter {
        liveGroups.getValue(it).description.country in countries
    }, showHidden)
}.filter { (name, items) -> items.isNotEmpty() || name in ChannelEdits.customCategories || name == ChannelEdits.favoritesCategory }

/**
 * "Alle Sender zeigen": every entry of the merged list (only the chosen countries are in it) per source,
 * as the source names it, with the merged channel it is in and that channel's category.
 */
internal fun mergedSourceEntries(
    liveGroups: Map<StalkerChannel, com.iptvplayer.shared.data.LiveChannelGroup>,
    categories: Map<String, List<StalkerChannel>>,
    sourceName: (com.iptvplayer.shared.data.SavedPortal) -> String
): List<SourceEntries> {
    val homeOf = HashMap<StalkerChannel, String>()
    categories.forEach { (category, channels) ->
        if (category != ChannelEdits.favoritesCategory) channels.forEach { homeOf.putIfAbsent(it, category) }
    }
    val bySource = LinkedHashMap<String, Pair<com.iptvplayer.shared.data.SavedPortal, MutableList<SourceRow>>>()
    liveGroups.forEach { (channel, group) ->
        group.variants.forEach { variant ->
            val source = variant.item.source
            val key = com.iptvplayer.shared.data.variantKey(variant)
            bySource.getOrPut(source.identity) { source to mutableListOf() }.second +=
                SourceRow(MergedEntry(variant.item.value.name, key, key in ChannelEdits.variantHomes, variant.description.name), channel, homeOf[channel])
        }
    }
    return bySource.values.map { (source, rows) -> SourceEntries(sourceName(source), rows) }
}
