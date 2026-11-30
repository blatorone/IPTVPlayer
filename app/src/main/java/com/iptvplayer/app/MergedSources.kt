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
import androidx.compose.ui.res.stringResource
import com.iptvplayer.shared.data.StalkerChannel
import com.iptvplayer.shared.ui.ChannelEdits
import com.iptvplayer.shared.ui.MenuButton
import com.iptvplayer.shared.ui.SettingRow
import com.iptvplayer.shared.ui.SettingsDialog

/**
 * Einstellungen > Quellen > "Zusammengeführte Quellen": the categories of the merged list and their
 * channels. A channel shows where it comes from (portal, its name there, country), so a wrong match
 * can be seen. A long press moves it into another category in front of a chosen channel (asked first);
 * that stays after reloading.
 */
@Composable
internal fun MergedSourcesPage(
    categories: Map<String, List<StalkerChannel>>,
    origins: (StalkerChannel) -> List<String>,
    onDismiss: () -> Unit
) {
    var category by remember { mutableStateOf<String?>(null) }
    var channel by remember { mutableStateOf<StalkerChannel?>(null) }
    var moving by remember { mutableStateOf<StalkerChannel?>(null) }
    var target by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf<Pair<String, StalkerChannel?>?>(null) }
    val back: () -> Unit = {
        when {
            target != null -> target = null
            moving != null -> moving = null
            channel != null -> channel = null
            category != null -> category = null
            else -> onDismiss()
        }
    }
    // Back goes one step at a time (position, category choice, origin, channel list), then out of the page.
    androidx.activity.compose.BackHandler(enabled = category != null || channel != null || moving != null) { back() }
    val title = when {
        moving != null -> ChannelEdits.label(moving!!)
        channel != null -> ChannelEdits.label(channel!!)
        category != null -> ChannelEdits.categoryLabel(category!!, category!!)
        else -> stringResource(R.string.merged_sources_title)
    }
    SettingsDialog(title, back) {
        val movingChannel = moving
        val shownCategory = category
        val shownChannel = channel
        when {
            movingChannel != null && target != null -> {
                val into = target!!
                Text(stringResource(R.string.merged_move_choose_position), style = MaterialTheme.typography.bodySmall)
                categories[into].orEmpty().filter { it != movingChannel }.forEach { before ->
                    SettingRow(ChannelEdits.label(before)) { confirm = into to before }
                }
                SettingRow(stringResource(R.string.merged_move_at_end)) { confirm = into to null }
            }
            movingChannel != null -> {
                Text(stringResource(R.string.merged_move_choose_category), style = MaterialTheme.typography.bodySmall)
                categories.keys.forEach { name -> SettingRow(ChannelEdits.categoryLabel(name, name)) { target = name } }
            }
            shownChannel != null -> origins(shownChannel).forEach { Text(it) }
            shownCategory != null -> {
                Text(stringResource(R.string.merged_sources_channel_hint), style = MaterialTheme.typography.bodySmall)
                categories[shownCategory].orEmpty().forEach { item ->
                    MenuButton(ChannelEdits.label(item), Modifier.fillMaxWidth(), onLongPress = { moving = item }) { channel = item }
                }
            }
            else -> {
                Text(stringResource(R.string.merged_sources_hint), style = MaterialTheme.typography.bodySmall)
                categories.forEach { (name, items) ->
                    SettingRow("${ChannelEdits.categoryLabel(name, name)}: ${items.size}") { category = name }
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
