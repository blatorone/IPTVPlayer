package com.iptvplayer.app

import kotlinx.coroutines.launch
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.relocation.bringIntoViewRequester
import com.iptvplayer.shared.data.*

import com.iptvplayer.shared.ui.*

import android.content.Context
import android.content.SharedPreferences
import android.view.KeyEvent as AndroidKeyEvent
import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.edit
import org.json.JSONArray
import org.json.JSONObject

/*
 * Per-channel edits of the Live-TV list (long press OK on a channel): its own order inside the
 * category, hidden channels and the name the XMLTV guide is searched with. Categories get the
 * same move mode. Stored by channel name, so a portal refresh keeps them.
 */



internal fun showMoveHint(context: Context, vertical: Boolean) {
    Toast.makeText(
        context, context.getString(if (vertical) R.string.move_hint_vertical else R.string.move_hint_horizontal),
        Toast.LENGTH_LONG
    ).show()
}

/** The menu of a channel: move, visibility, the XMLTV name. [guideName]: the name the guide uses without a change. */
@Composable
internal fun ChannelMenuDialog(
    channel: StalkerChannel, guideName: String, categoryChannels: List<StalkerChannel>,
    suggestions: suspend () -> List<EpgSuggestion> = { emptyList() }, 
    /** Loads the guide anew (like "Jetzt aktualisieren" in the settings), or null when not offered. */
    onRefreshEpg: (() -> Unit)? = null, 
    /** The Live-TV categories (also own ones) and the channels of one, for "In Kategorie verschieben". */
    categories: List<String> = emptyList(), channelsOf: (String) -> List<StalkerChannel> = { emptyList() },
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var page by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val first = remember(page) { FocusRequester() }
    SettingsDialog(channel.name, onDismiss) {
    FreshPressOnly {
        when (page) {
            0 -> {
                SettingRow(stringResource(R.string.edit_move), Modifier.focusRequester(first)) {
                    onDismiss()
                    ChannelEdits.moving = channel.name
                    showMoveHint(context, true)
                }
                SettingRow(stringResource(R.string.edit_visibility)) { page = 1 }
                val favoritesName = stringResource(R.string.channel_favorites)
                if (channel.name in ChannelEdits.favorites) SettingRow(stringResource(R.string.favorites_remove)) {
                    ChannelEdits.removeFavorite(channel)
                    onDismiss()
                } else SettingRow(stringResource(R.string.favorites_add)) {
                    ChannelEdits.addFavorite(channel, favoritesName)
                    onDismiss()
                }
                SettingRow(stringResource(R.string.rename)) { page = 6 }
                if (categories.isNotEmpty()) SettingRow(stringResource(R.string.move_to_category)) { page = 7 }
                SettingRow(stringResource(R.string.epg_name_edit)) { page = 2 }
                if (onRefreshEpg != null) SettingRow(stringResource(R.string.channel_epg_refresh)) {
                    onRefreshEpg()
                    onDismiss()
                }
            }
            1 -> {
                SettingRow(stringResource(R.string.visibility_only_channel), Modifier.focusRequester(first)) { page = 3 }
                SettingRow(stringResource(R.string.visibility_all_channels)) { page = 4 }
            }
            4 -> VisibilityList(
                categoryChannels.map { it.name }.distinct().map { it to it }, first,
                isShown = { it !in ChannelEdits.hidden }
            ) { names, show -> ChannelEdits.setHiddenNames(names, !show) }
            3 -> {
                val hidden = ChannelEdits.isHidden(channel)
                SettingRow(stringResource(R.string.show_categories), Modifier.focusRequester(first), selected = !hidden) {
                    ChannelEdits.setHidden(channel, false)
                    onDismiss()
                }
                SettingRow(stringResource(R.string.hide_categories), selected = hidden) {
                    ChannelEdits.setHidden(channel, true)
                    onDismiss()
                }
            }
            2 -> {
                var name by remember { mutableStateOf(ChannelEdits.epgName(channel)?.let(::epgPickLabel) ?: guideName) }
                Text(stringResource(R.string.epg_name_hint), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                // With "Tastatur automatisch öffnen" the first focus is on "Speichern" (the keyboard would open at once).
                TvTyping(Modifier.fillMaxWidth().then(if (KeyboardSetting.automatic) Modifier else Modifier.focusRequester(first))) {
                    OutlinedTextField(
                        value = name, onValueChange = { name = it }, singleLine = true,
                        label = { Text(stringResource(R.string.epg_name_edit)) },
                        keyboardActions = KeyboardActions { finish() },
                        modifier = fieldModifier
                    )
                }
                SettingRow(stringResource(R.string.epg_name_save), if (KeyboardSetting.automatic) Modifier.focusRequester(first) else Modifier) {
                    // An unchanged name keeps a guide picked from a portal.
                    val saved = ChannelEdits.epgName(channel)
                    ChannelEdits.setEpgName(channel, if (saved != null && name == epgPickLabel(saved)) saved else name.takeUnless { it.trim() == guideName })
                    onDismiss()
                }
                if (ChannelEdits.epgName(channel) != null) SettingRow(stringResource(R.string.epg_name_reset)) {
                    ChannelEdits.setEpgName(channel, null)
                    onDismiss()
                }
                SettingRow(stringResource(R.string.epg_name_from_source)) { page = 5 }
            }
            6 -> NamePage(
                ChannelEdits.label(channel), stringResource(R.string.rename_name), first,
                onReset = if (channel.name in ChannelEdits.channelNames) ({ ChannelEdits.renameChannel(channel, null); onDismiss() }) else null
            ) { ChannelEdits.renameChannel(channel, it); onDismiss() }
            // Into another category (also an own one), at its end; or into a new category.
            7 -> {
                SettingRow(stringResource(R.string.new_category_insert), Modifier.focusRequester(first)) { page = 8 }
                categories.forEach { target ->
                    SettingRow(ChannelEdits.categoryLabel(target, target)) {
                        // Into the favourites only a copy; elsewhere the channel moves.
                        if (target == ChannelEdits.favoritesCategory) ChannelEdits.addFavorite(channel, target)
                        else ChannelEdits.moveToCategory(channel, target, channelsOf(target), null)
                        onDismiss()
                    }
                }
            }
            8 -> {
                val favoritesName = stringResource(R.string.channel_favorites)
                if (ChannelEdits.favoritesCategory == null) SettingRow(stringResource(R.string.favorites_create)) {
                    ChannelEdits.addFavorite(channel, favoritesName)
                    onDismiss()
                }
                NewCategoryPage(first) { typed ->
                    ChannelEdits.addCategory(typed)?.let { created ->
                        ChannelEdits.moveToCategory(channel, created, channelsOf(created), null)
                    }
                    onDismiss()
                }
            }
            9 -> NamePage("", stringResource(R.string.new_category_name), first, onReset = null) { typed ->
                ChannelEdits.addCategory(typed)?.let { created ->
                    ChannelEdits.moveToCategory(channel, created, channelsOf(created), null)
                }
                onDismiss()
            }
            5 -> {
                // The real guides of the source, each with the show running now; the same guide
                // (same name and same shows) of several portals is one suggestion. Names that share a
                // word with the channel come first.
                var filter by remember { mutableStateOf("") }
                var all by remember { mutableStateOf<List<EpgSuggestion>?>(null) }
                LaunchedEffect(Unit) {
                    all = try { suggestions() } catch (error: kotlinx.coroutines.CancellationException) { throw error } catch (_: Exception) { emptyList() }
                        .distinctBy { com.iptvplayer.shared.normalizedLabel(it.label) + "|" + it.fingerprint }
                        .sortedBy { it.label.lowercase() }
                }
                val words = remember { com.iptvplayer.shared.normalizedLabel(channel.name).split(' ').filter { it.length > 1 } }
                val shown = remember(filter, all) {
                    all.orEmpty().filter { filter.isBlank() || com.iptvplayer.shared.matchesSearch(it.label, filter) }
                        .sortedByDescending { entry -> words.count { it in com.iptvplayer.shared.normalizedLabel(entry.label) } }
                }
                val current = ChannelEdits.epgName(channel)
                // The first focus goes to the first suggestion found (while loading: the filter, or with
                // "Tastatur automatisch öffnen" the cancel row), never straight into the keyboard.
                val firstSuggestion = remember { FocusRequester() }
                LaunchedEffect(all != null) {
                    if (all == null) return@LaunchedEffect
                    withFrameNanos { }
                    if (shown.isNotEmpty()) runCatching { firstSuggestion.requestFocus() }
                }
                TvTyping(Modifier.fillMaxWidth().then(if (KeyboardSetting.automatic) Modifier else Modifier.focusRequester(first))) {
                    OutlinedTextField(
                        value = filter, onValueChange = { filter = it }, singleLine = true,
                        label = { Text(stringResource(R.string.epg_name_filter)) },
                        keyboardActions = KeyboardActions { finish() },
                        modifier = fieldModifier
                    )
                }
                if (all == null) Text(stringResource(R.string.epg_name_loading), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                else if (shown.isEmpty()) Text(stringResource(R.string.epg_name_no_suggestions), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                androidx.compose.foundation.lazy.LazyColumn(
                    Modifier.heightIn(max = 340.dp),
                    verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
                ) {
                    items(shown.size) { index ->
                        val entry = shown[index]
                        val mark = if (current == entry.value) "✓ " else ""
                        // "Name: running show" (the row shows the show as its value).
                        SettingRow(mark + entry.label + (entry.now?.let { ": $it" } ?: ""), if (index == 0) Modifier.focusRequester(firstSuggestion) else Modifier) {
                            ChannelEdits.setEpgName(channel, entry.value.takeUnless { it.trim() == guideName })
                            onDismiss()
                        }
                    }
                }
            }
        }
        SettingRow(
            stringResource(android.R.string.cancel),
            if (page == 5 && KeyboardSetting.automatic) Modifier.focusRequester(first) else Modifier
        ) { if (page == 0) onDismiss() else page = 0 }
    }
    }
    LaunchedEffect(page) {
        withFrameNanos { }
        runCatching { first.requestFocus() }
    }
}

/** The menu of one category: move, visibility and (with a PIN) the lock. */
@Composable
internal fun CategoryActionDialog(
    name: String,
    id: String,
    vertical: Boolean,
    onMove: () -> Unit,
    // All categories of the section (id to name) and their visibility.
    allGroups: List<Pair<String, String>>,
    isHidden: (String) -> Boolean,
    onHidden: (Set<String>, Boolean) -> Unit,
    locked: Boolean,
    onToggleLock: (() -> Unit)?,
    /** Key of its own name (Live-TV: the name, films and series: "SECTION:id"); null: no renaming. */
    renameKey: String? = null,
    /** Live-TV: an own, still empty category (it offers "+" to add channels). */
    onNewCategory: ((String) -> Unit)? = null,
    /** Live-TV: the name of the favourites, offered while there are none yet. */
    favoritesName: String? = null,
    /** Live-TV: delete the category (own ones, the favourites, or empty ones); null: not offered. */
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var page by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val first = remember(page) { FocusRequester() }
    SettingsDialog(name, onDismiss) {
    FreshPressOnly {
        if (page == 0) {
            SettingRow(stringResource(R.string.edit_move), Modifier.focusRequester(first)) {
                onDismiss()
                onMove()
                showMoveHint(context, vertical)
            }
            SettingRow(stringResource(R.string.edit_visibility)) { page = 1 }
            if (renameKey != null) SettingRow(stringResource(R.string.rename)) { page = 4 }
            if (onNewCategory != null) SettingRow(stringResource(R.string.new_category)) { page = 5 }
            if (onDelete != null) SettingRow(stringResource(R.string.category_delete)) { page = 6 }
            onToggleLock?.let { toggle ->
                SettingRow(stringResource(if (locked) R.string.category_unlock else R.string.category_lock)) {
                    onDismiss()
                    toggle()
                }
            }
        } else if (page == 1) {
            SettingRow(stringResource(R.string.visibility_only_category), Modifier.focusRequester(first)) { page = 2 }
            SettingRow(stringResource(R.string.visibility_all_categories)) { page = 3 }
        } else if (page == 3) {
            VisibilityList(allGroups, first, isShown = { !isHidden(it) }) { ids, show -> onHidden(ids, !show) }
        } else if (page == 6 && onDelete != null) {
            Text(stringResource(R.string.category_delete_question, name), style = MaterialTheme.typography.bodyMedium)
            SettingRow(stringResource(R.string.category_delete), Modifier.focusRequester(first)) { onDelete(); onDismiss() }
        } else if (page == 5 && onNewCategory != null) {
            if (favoritesName != null && ChannelEdits.favoritesCategory == null) {
                SettingRow(stringResource(R.string.favorites_create)) { ChannelEdits.createFavorites(favoritesName); onDismiss() }
            }
            NamePage("", stringResource(R.string.new_category_name), first, onReset = null) { onNewCategory(it); onDismiss() }
        } else if (page == 4 && renameKey != null) {
            NamePage(
                ChannelEdits.categoryNames[renameKey] ?: name, stringResource(R.string.rename_name), first,
                onReset = if (renameKey in ChannelEdits.categoryNames) ({ ChannelEdits.renameCategory(renameKey, name, null); onDismiss() }) else null
            ) { ChannelEdits.renameCategory(renameKey, name, it); onDismiss() }
        } else {
            val hidden = isHidden(id)
            SettingRow(stringResource(R.string.show_categories), Modifier.focusRequester(first), selected = !hidden) {
                onHidden(setOf(id), false)
                onDismiss()
            }
            SettingRow(stringResource(R.string.hide_categories), selected = hidden) {
                onHidden(setOf(id), true)
                onDismiss()
            }
        }
        SettingRow(stringResource(android.R.string.cancel)) { if (page == 0) onDismiss() else page = 0 }
    }
    }
    LaunchedEffect(page) {
        withFrameNanos { }
        runCatching { first.requestFocus() }
    }
}

/**
 * One entry of a category list that can be moved: [content] gets the key modifier. Kept outside the
 * big screen lambdas (a key group with a composable modifier there failed the Android 11 verifier).
 */
@Composable
internal fun MovableEntry(id: Any, active: Boolean, vertical: Boolean, onStep: (Boolean) -> Unit, content: @Composable (Modifier) -> Unit) {
    androidx.compose.runtime.key(id) {
        // The moved category stays on screen (like a moved channel): after each step its list scrolls along.
        val bring = androidx.compose.runtime.remember { androidx.compose.foundation.relocation.BringIntoViewRequester() }
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        val lastPlace = androidx.compose.runtime.remember { floatArrayOf(Float.NaN, Float.NaN) }
        val follow = if (!active) Modifier else Modifier
            .bringIntoViewRequester(bring)
            .onGloballyPositioned { coordinates ->
                val place = coordinates.positionInRoot()
                val moved = !lastPlace[0].isNaN() && (place.x != lastPlace[0] || place.y != lastPlace[1])
                lastPlace[0] = place.x
                lastPlace[1] = place.y
                if (moved) scope.launch { bring.bringIntoView() }
            }
        content(follow.then(Modifier.moveKeys(active, vertical, onStep) { ChannelEdits.movingCategory = null }))
    }
}

/**
 * The menus open while OK is still held (long press): its release and repeats must not choose the
 * first entry. Only a new press of OK inside the menu counts.
 */
@Composable
internal fun FreshPressOnly(content: @Composable () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    androidx.compose.foundation.layout.Column(Modifier.onPreviewKeyEvent { event ->
        val code = event.nativeKeyEvent.keyCode
        val select = code == AndroidKeyEvent.KEYCODE_DPAD_CENTER || code == AndroidKeyEvent.KEYCODE_ENTER ||
            code == AndroidKeyEvent.KEYCODE_NUMPAD_ENTER
        when {
            !select || armed && event.nativeKeyEvent.repeatCount == 0 -> false
            event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0 -> {
                armed = true
                false
            }
            else -> !armed
        }
    }) { content() }
}

/**
 * Switches for all entries ([entries]: id to label). The top switch "Alle" is on when all are shown;
 * pressing it hides all, or shows all again when one is hidden.
 */
@Composable
private fun VisibilityList(entries: List<Pair<String, String>>, first: FocusRequester, isShown: (String) -> Boolean, onShown: (Set<String>, Boolean) -> Unit) {
    val allShown = entries.all { isShown(it.first) }
    SettingRow(stringResource(R.string.visibility_all), Modifier.focusRequester(first), selected = allShown, eye = true) {
        onShown(entries.map { it.first }.toSet(), !allShown)
    }
    androidx.compose.foundation.lazy.LazyColumn(
        Modifier.heightIn(max = 340.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)
    ) {
        items(entries.size) { index ->
            val (id, label) = entries[index]
            val shown = isShown(id)
            SettingRow(label, selected = shown, eye = true) { onShown(setOf(id), !shown) }
        }
    }
}

/**
 * A guide to pick for a channel: its [label], the show running [now] and the [value] that is saved
 * (an XMLTV name, or "@portal\t<source>\t<channel id>\t<name>" for the guide of one portal channel).
 * [fingerprint] tells identical guides apart from different ones of the same name.
 */
internal data class EpgSuggestion(val label: String, val now: String?, val value: String, val fingerprint: String = "")

/** A guide picked from a portal: source identity, channel id and name; null for a typed or XMLTV name. */
internal fun portalEpgPick(value: String?): Triple<String, String, String>? =
    value?.takeIf { it.startsWith("@portal\t") }?.split('\t')?.takeIf { it.size >= 4 }?.let { Triple(it[1], it[2], it[3]) }

/** A guide picked by the portals' EPG id (xmltv_id of the channel list): "@epgid\t<id>". */
internal fun epgIdPick(value: String?): String? = value?.takeIf { it.startsWith("@epgid\t") }?.substringAfter('\t')

/** Whether the saved value picks a guide of the portals (not a typed or XMLTV name). */
internal fun isPickedGuide(value: String?) = portalEpgPick(value) != null || epgIdPick(value) != null

/** What is shown for a saved guide name. */
internal fun epgPickLabel(value: String): String = portalEpgPick(value)?.third ?: epgIdPick(value) ?: value

/** The show running at [nowSeconds]. */
internal fun List<PortalProgramme>.titleAt(nowSeconds: Long): String? =
    firstOrNull { (it.startSeconds ?: Long.MIN_VALUE) <= nowSeconds && nowSeconds < (it.endSeconds ?: Long.MAX_VALUE) }?.title

/** The channels of [category] for the phone page: name, hidden, the XMLTV name and whether it was changed. */
internal fun encodeChannels(category: String, channels: List<StalkerChannel>, guideName: (StalkerChannel) -> String) =
    com.google.gson.JsonObject().apply {
        addProperty("channelsOf", category)
        add("channels", com.google.gson.JsonArray().apply {
            channels.distinctBy { it.name }.forEach { channel ->
                add(com.google.gson.JsonObject().apply {
                    addProperty("name", channel.name)
                    addProperty("hidden", ChannelEdits.isHidden(channel))
                    addProperty("epg", ChannelEdits.epgName(channel)?.let(::epgPickLabel) ?: guideName(channel))
                    addProperty("epgChanged", ChannelEdits.epgName(channel) != null)
                })
            }
        })
    }

/** The name field of a new category. */
@Composable
internal fun NewCategoryPage(first: FocusRequester, onSave: (String) -> Unit) =
    NamePage("", stringResource(R.string.new_category_name), first, onReset = null, onSave = onSave)

/** A page with a name field (rename, new category): save, and optionally back to the original name. */
@Composable
internal fun NamePage(initial: String, label: String, first: FocusRequester, onReset: (() -> Unit)?, onSave: (String) -> Unit) {
    var name by remember { mutableStateOf(initial) }
    TvTyping(Modifier.fillMaxWidth().then(if (KeyboardSetting.automatic) Modifier else Modifier.focusRequester(first))) {
        OutlinedTextField(
            value = name, onValueChange = { name = it.take(80) }, singleLine = true,
            label = { Text(label) },
            keyboardActions = KeyboardActions { finish() },
            modifier = fieldModifier
        )
    }
    SettingRow(stringResource(R.string.rename_save), if (KeyboardSetting.automatic) Modifier.focusRequester(first) else Modifier,
        enabled = name.isNotBlank()) { onSave(name) }
    if (onReset != null) SettingRow(stringResource(R.string.rename_reset)) { onReset() }
}
