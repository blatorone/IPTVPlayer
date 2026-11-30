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
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.iptvplayer.shared.data.StalkerChannel
import com.iptvplayer.shared.ui.ChannelEdits
import com.iptvplayer.shared.ui.MenuButton
import com.iptvplayer.shared.ui.SettingRow
import com.iptvplayer.shared.ui.SettingsDialog

/** One source entry of a merged channel: what is shown, its key, and whether it was matched by hand. */
internal class MergedEntry(val label: String, val key: String, val manual: Boolean)

/** Marks an entry split off as a channel of its own into a chosen category (no entry key starts so). */
internal const val OWN_IN_CATEGORY = "category:"

/** Where a wrongly merged entry goes: a channel of the same category, or of another one. */
private enum class EntryMove { SAME, OTHER }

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
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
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
            pickCategory != null -> pickCategory = null
            entryMove != null -> entryMove = null
            entry != null -> entry = null
            channel != null -> channel = null
            category != null -> category = null
            else -> onDismiss()
        }
    }
    // Back goes one step at a time, then out of the page.
    androidx.activity.compose.BackHandler(enabled = category != null || moving != null) { back() }
    val title = when {
        moving != null -> ChannelEdits.label(moving!!)
        entry != null -> entry!!.label
        channel != null -> ChannelEdits.label(channel!!)
        category != null -> ChannelEdits.categoryLabel(category!!, category!!)
        else -> stringResource(R.string.merged_sources_title)
    }
    // The row that gets the focus on each step (not "Zurück", not the search).
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(category, channel, entry, entryMove, pickCategory, moving, target) {
        androidx.compose.runtime.withFrameNanos { }
        runCatching { focus.requestFocus() }
    }
    fun Modifier.focusHere(here: Boolean) = if (here) then(Modifier.focusRequester(focus)) else this
    fun entryDone() {
        android.widget.Toast.makeText(context, R.string.merged_variant_done, android.widget.Toast.LENGTH_SHORT).show()
        entryTarget = null
        pickCategory = null
        entryMove = null
        entry = null
        channel = null
    }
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
                if (move == EntryMove.OTHER && from != null) SettingRow(stringResource(R.string.merged_variant_own_here)) { ownInto = from }
                JumpChannelList(choices, lastPick?.takeIf { it in choices } ?: choices.firstOrNull(), focus) {
                    lastPick = it
                    entryTarget = it
                }
            }
            shownEntry != null -> {
                val options = listOfNotNull(
                    stringResource(R.string.merged_variant_same) to { lastPick = null; entryMove = EntryMove.SAME },
                    stringResource(R.string.merged_variant_other) to { entryMove = EntryMove.OTHER },
                    stringResource(R.string.merged_variant_own) to { ChannelEdits.setVariantHome(shownEntry.key, ""); entryDone() },
                    if (shownEntry.manual) stringResource(R.string.merged_variant_auto) to {
                        ChannelEdits.setVariantHome(shownEntry.key, null); entryDone()
                    } else null
                )
                options.forEachIndexed { index, (label, action) ->
                    SettingRow(label, Modifier.focusHere(index == lastOption.coerceAtMost(options.size - 1))) {
                        lastOption = index
                        action()
                    }
                }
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
            text = { Text(stringResource(R.string.merged_variant_confirm, pickedEntry.label, ChannelEdits.label(into))) },
            confirmButton = {
                TextButton(onClick = {
                    anchor(into)?.let { ChannelEdits.setVariantHome(pickedEntry.key, it) }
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
