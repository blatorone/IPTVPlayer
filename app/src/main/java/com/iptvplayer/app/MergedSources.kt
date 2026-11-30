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

/**
 * Einstellungen > Quellen > "Zusammengeführte Quellen": the categories of the merged list and their
 * channels. A channel shows the entries it was merged from (source, its name there, country); a wrongly
 * matched entry can be put into another channel or kept on its own (stays after reloading). A long press
 * on a channel moves it into another category in front of a chosen channel (asked first).
 * The focus comes back to the category or channel opened last (the first one before that).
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
    var moving by remember { mutableStateOf<StalkerChannel?>(null) }
    var target by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Pair<String, StalkerChannel?>?>(null) }
    var lastCategory by remember { mutableStateOf<String?>(null) }
    var lastChannel by remember { mutableStateOf<StalkerChannel?>(null) }
    var lastEntry by remember { mutableStateOf<String?>(null) }
    val back: () -> Unit = {
        when {
            target != null -> target = null
            moving != null -> moving = null
            entry != null -> entry = null
            channel != null -> channel = null
            category != null -> category = null
            else -> onDismiss()
        }
    }
    // Back goes one step at a time (position, category choice, entry, channel, channel list), then out of the page.
    androidx.activity.compose.BackHandler(enabled = category != null || channel != null || moving != null || entry != null) { back() }
    val title = when {
        moving != null -> ChannelEdits.label(moving!!)
        entry != null -> entry!!.label
        channel != null -> ChannelEdits.label(channel!!)
        category != null -> ChannelEdits.categoryLabel(category!!, category!!)
        else -> stringResource(R.string.merged_sources_title)
    }
    // The row that gets the focus on each page (not "Zurück").
    val focus = remember { androidx.compose.ui.focus.FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(category, channel, entry, moving, target) {
        androidx.compose.runtime.withFrameNanos { }
        runCatching { focus.requestFocus() }
    }
    fun Modifier.focusHere(here: Boolean) = if (here) then(Modifier.focusRequester(focus)) else this
    fun matched() {
        android.widget.Toast.makeText(context, R.string.merged_variant_done, android.widget.Toast.LENGTH_SHORT).show()
        entry = null
        channel = null
    }
    SettingsDialog(title, back) {
        val movingChannel = moving
        val shownCategory = category
        val shownChannel = channel
        val shownEntry = entry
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
            shownChannel != null && shownEntry != null -> {
                // A wrongly merged entry: into another channel, on its own, or back to the automatic match.
                var filter by remember { mutableStateOf("") }
                Text(stringResource(R.string.merged_variant_choose, shownEntry.label), style = MaterialTheme.typography.bodySmall)
                SettingRow(stringResource(R.string.merged_variant_own), Modifier.focusHere(true)) {
                    ChannelEdits.setVariantHome(shownEntry.key, "")
                    matched()
                }
                if (shownEntry.manual) SettingRow(stringResource(R.string.merged_variant_auto)) {
                    ChannelEdits.setVariantHome(shownEntry.key, null)
                    matched()
                }
                TvTyping(Modifier.fillMaxWidth()) {
                    androidx.compose.material3.OutlinedTextField(
                        value = filter, onValueChange = { filter = it }, singleLine = true,
                        label = { Text(stringResource(R.string.epg_name_filter)) },
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions { finish() },
                        modifier = fieldModifier
                    )
                }
                categories.filterKeys { it != ChannelEdits.favoritesCategory }.values.flatten().distinct()
                    .filter { it != shownChannel && (filter.isBlank() || com.iptvplayer.shared.matchesSearch(ChannelEdits.label(it), filter)) }
                    .take(200)
                    .forEach { other ->
                        SettingRow(ChannelEdits.label(other)) {
                            anchor(other)?.let { ChannelEdits.setVariantHome(shownEntry.key, it) }
                            matched()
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
                        lastEntry = item.key
                        entry = item
                    }
                }
            }
            shownCategory != null -> {
                Text(stringResource(R.string.merged_sources_channel_hint), style = MaterialTheme.typography.bodySmall)
                val shown = categories[shownCategory].orEmpty()
                val focused = lastChannel?.takeIf { it in shown } ?: shown.firstOrNull()
                shown.forEach { item ->
                    MenuButton(ChannelEdits.label(item), Modifier.fillMaxWidth().focusHere(item == focused), onLongPress = { moving = item }) {
                        lastChannel = item
                        lastEntry = null
                        channel = item
                    }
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
        ChannelEdits.channelHomes[channel.name] ?: if (combine) categoryNames.getValue(group.description.category) else {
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
