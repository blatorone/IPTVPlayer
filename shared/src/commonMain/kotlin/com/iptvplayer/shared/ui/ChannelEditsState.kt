package com.iptvplayer.shared.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.iptvplayer.shared.data.*

/*
 * Per-channel edits of the Live-TV list (long press OK on a channel): its own order inside the
 * category, hidden channels and the name the guide is searched with. Categories get the same move
 * mode. Stored by channel name, so a portal refresh keeps them (moved from ChannelEdits.kt).
 */

object ChannelEdits {
    private var prefs: KeyValueStore? = null

    var hidden by mutableStateOf<Set<String>>(emptySet())
        private set
    var orders by mutableStateOf<Map<String, List<String>>>(emptyMap())
        private set
    var epgNames by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    /** Own names: channels by their name, categories by their name (Live-TV) or "SECTION:id" (films, series). */
    var channelNames by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    var categoryNames by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    /** A channel put into another category by hand (channel name to category name); kept after reloading. */
    var channelHomes by mutableStateOf<Map<String, String>>(emptyMap())
        private set
    /** Entries of merged channels put into another channel by hand (see applyVariantHomes). */
    var variantHomes by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    /** Own names of channels formed by hand, by the key of their first entry. */
    var variantNames by mutableStateOf<Map<String, String>>(emptyMap())
        private set

    /** The name of the channel whose first entry is [entry]; null or blank: the name the source gives. */
    fun setVariantName(entry: String, name: String?) {
        val value = name?.trim()?.takeIf { it.isNotEmpty() }
        variantNames = if (value == null) variantNames - entry else variantNames + (entry to value)
        prefs?.edit { putString("variant_names", JSONObject(variantNames).toString()) }
    }

    /** [entry] into the channel of [target] ("" = on its own); null restores the automatic match. */
    fun setVariantHome(entry: String, target: String?) {
        variantHomes = if (target == null) variantHomes - entry else variantHomes + (entry to target)
        prefs?.edit { putString("variant_homes", JSONObject(variantHomes).toString()) }
    }
    /** Replaces the entry edits at once (keys moved to a new form, see migrateVariantKeys). */
    fun replaceVariantEdits(homes: Map<String, String>, names: Map<String, String>) {
        variantHomes = homes
        variantNames = names
        prefs?.edit {
            putString("variant_homes", JSONObject(homes).toString())
            putString("variant_names", JSONObject(names).toString())
        }
    }
    /** The favourites (Live-TV): copies of channels, which stay in their own categories too. */
    var favorites by mutableStateOf<List<String>>(emptyList())
        private set
    /** Name of the favourites category (set when it is created), null while there is none. */
    var favoritesCategory by mutableStateOf<String?>(null)
        private set

    /** Own Live-TV categories (also empty ones, which offer "+" to add channels). */
    var customCategories by mutableStateOf<List<String>>(emptyList())
        private set

    /** The channel whose menu is open. */
    var menu by mutableStateOf<StalkerChannel?>(null)

    /** Name of the channel being moved with the arrow keys. */
    var moving by mutableStateOf<String?>(null)

    /** The category being moved: section and id. */
    var movingCategory by mutableStateOf<Pair<PortalSection, String>?>(null)

    /** Opens the edits from the settings file "catalog_visibility". */
    fun init(store: KeyValueStore) {
        if (prefs != null) return
        prefs = store
        hidden = store.getStringSet("hidden_channels", emptySet()).orEmpty().toSet()
        orders = runCatching {
            val json = JSONObject(store.getString("channel_orders", null) ?: "{}")
            json.keys().asSequence().associateWith { key ->
                val list = json.getJSONArray(key)
                List(list.length()) { list.getString(it) }
            }
        }.getOrDefault(emptyMap())
        epgNames = runCatching {
            val json = JSONObject(store.getString("epg_names", null) ?: "{}")
            json.keys().asSequence().associateWith { json.getString(it) }
        }.getOrDefault(emptyMap())
        channelNames = readMap(store, "channel_renames")
        categoryNames = readMap(store, "category_renames")
        channelHomes = readMap(store, "channel_homes")
        variantHomes = readMap(store, "variant_homes")
        variantNames = readMap(store, "variant_names")
        favorites = readList(store, "channel_favorites")
        favoritesCategory = store.getString("favorites_category", null)
        customCategories = runCatching {
            val list = JSONObject("{\"list\":" + (store.getString("custom_categories", null) ?: "[]") + "}").getJSONArray("list")
            List(list.length()) { list.getString(it) }
        }.getOrDefault(emptyList())
    }

    private fun readMap(store: KeyValueStore, key: String): Map<String, String> = runCatching {
        val json = JSONObject(store.getString(key, null) ?: "{}")
        json.keys().asSequence().associateWith { json.getString(it) }
    }.getOrDefault(emptyMap())

    private fun readList(store: KeyValueStore, key: String): List<String> = runCatching {
        val list = JSONObject("{\"list\":" + (store.getString(key, null) ?: "[]") + "}").getJSONArray("list")
        List(list.length()) { list.getString(it) }
    }.getOrDefault(emptyList())

    /** Creates the favourites category ([name]: its name in the app language) if there is none yet. */
    fun createFavorites(name: String): String {
        favoritesCategory?.let { return it }
        favoritesCategory = name
        prefs?.edit { putString("favorites_category", name) }
        return name
    }

    /** Copies a channel into the favourites (created if needed); it stays in its own category. */
    fun addFavorite(channel: StalkerChannel, name: String) {
        createFavorites(name)
        if (channel.name in favorites) return
        favorites = favorites + channel.name
        prefs?.edit { putString("channel_favorites", JSONArray(favorites).toString()) }
    }

    fun removeFavorite(channel: StalkerChannel) {
        favorites = favorites - channel.name
        prefs?.edit { putString("channel_favorites", JSONArray(favorites).toString()) }
    }

    /** The name a channel shows (own name, else its own). */
    fun label(channel: StalkerChannel): String = channelNames[channel.name] ?: channel.name

    /** The name a category shows; [key] is its name (Live-TV) or "SECTION:id". */
    fun categoryLabel(key: String, name: String): String = categoryNames[key] ?: name

    fun renameChannel(channel: StalkerChannel, name: String?) {
        val value = name?.trim()?.takeIf { it.isNotEmpty() && it != channel.name }
        channelNames = if (value == null) channelNames - channel.name else channelNames + (channel.name to value)
        prefs?.edit { putString("channel_renames", JSONObject(channelNames).toString()) }
    }

    fun renameCategory(key: String, original: String, name: String?) {
        val value = name?.trim()?.takeIf { it.isNotEmpty() && it != original }
        categoryNames = if (value == null) categoryNames - key else categoryNames + (key to value)
        prefs?.edit { putString("category_renames", JSONObject(categoryNames).toString()) }
    }

    /** Puts a channel into a category (Live-TV); [before]: the channel it goes in front of, null = at the end. */
    fun moveToCategory(channel: StalkerChannel, category: String, categoryChannels: List<StalkerChannel>, before: StalkerChannel?) {
        channelHomes = channelHomes + (channel.name to category)
        prefs?.edit { putString("channel_homes", JSONObject(channelHomes).toString()) }
        val names = arrange(category, categoryChannels, true).map { it.name }.filter { it != channel.name }.distinct()
        val at = before?.let { names.indexOf(it.name) }?.takeIf { it >= 0 } ?: names.size
        orders = orders + (category to (names.take(at) + channel.name + names.drop(at)))
        prefs?.edit { putString("channel_orders", JSONObject(orders.mapValues { JSONArray(it.value) }).toString()) }
    }

    /** Deletes an own category (its channels go back to their original category) or the favourites (only copies). */
    fun deleteCategory(name: String) {
        if (name == favoritesCategory) {
            favoritesCategory = null
            favorites = emptyList()
            prefs?.edit {
                remove("favorites_category")
                putString("channel_favorites", "[]")
            }
        } else {
            customCategories = customCategories - name
            channelHomes = channelHomes.filterValues { it != name }
            prefs?.edit {
                putString("custom_categories", JSONArray(customCategories).toString())
                putString("channel_homes", JSONObject(channelHomes).toString())
            }
        }
        orders = orders - name
        categoryNames = categoryNames - name
        prefs?.edit {
            putString("channel_orders", JSONObject(orders.mapValues { JSONArray(it.value) }).toString())
            putString("category_renames", JSONObject(categoryNames).toString())
        }
    }

    fun addCategory(name: String): String? {
        val value = name.trim().takeIf { it.isNotEmpty() } ?: return null
        if (value !in customCategories) {
            customCategories = customCategories + value
            prefs?.edit { putString("custom_categories", JSONArray(customCategories).toString()) }
        }
        return value
    }

    fun isHidden(channel: StalkerChannel) = channel.name in hidden

    fun setHiddenNames(names: Set<String>, hide: Boolean) {
        hidden = if (hide) hidden + names else hidden - names
        prefs?.edit { putStringSet("hidden_channels", hidden) }
    }

    fun setHidden(channel: StalkerChannel, hide: Boolean) {
        hidden = if (hide) hidden + channel.name else hidden - channel.name
        prefs?.edit { putStringSet("hidden_channels", hidden) }
    }

    fun epgName(channel: StalkerChannel): String? = epgNames[channel.name]

    fun setEpgName(channel: StalkerChannel, name: String?) {
        val value = name?.trim()?.takeIf { it.isNotEmpty() }
        epgNames = if (value == null) epgNames - channel.name else epgNames + (channel.name to value)
        prefs?.edit { putString("epg_names", JSONObject(epgNames).toString()) }
    }

    /** The channels of [category] in the stored order (new channels at the end), hidden ones left out unless [showHidden]. */
    fun arrange(category: String, channels: List<StalkerChannel>, showHidden: Boolean): List<StalkerChannel> {
        val order = orders[category]
        val sorted = if (order.isNullOrEmpty()) channels else {
            val positions = order.withIndex().associate { it.value to it.index }
            channels.sortedBy { positions[it.name] ?: Int.MAX_VALUE }
        }
        return if (showHidden || hidden.isEmpty()) sorted else sorted.filter { it.name !in hidden }
    }

    /** Moves [channel] one place up or down among the [shown] channels of [category] ([all]: also the hidden ones). */
    fun move(category: String, all: List<StalkerChannel>, shown: List<StalkerChannel>, channel: StalkerChannel, up: Boolean) {
        val order = moveAmong(arrange(category, all, true).map { it.name }.distinct(), shown.map { it.name }, channel.name, up)
            ?: return
        orders = orders + (category to order)
        prefs?.edit { putString("channel_orders", JSONObject(orders.mapValues { JSONArray(it.value) }).toString()) }
    }
}

/**
 * [id] one step up or down in [order], past the next entry that is [shown] (hidden ones in between
 * are skipped). Null when it is already at that end.
 */
fun moveAmong(order: List<String>, shown: List<String>, id: String, up: Boolean): List<String>? {
    val position = shown.indexOf(id)
    if (position < 0) return null
    val neighbour = shown.getOrNull(if (up) position - 1 else position + 1) ?: return null
    val rest = order.filter { it != id }.toMutableList()
    val target = rest.indexOf(neighbour)
    if (target < 0) return null
    rest.add(if (up) target else target + 1, id)
    return rest
}

/**
 * While [active]: the arrow keys along the list ([vertical]: up/down, else left/right) move the
 * entry, OK or Back ends; the other keys do nothing. The entry takes the focus when it starts.
 */
@Composable
fun Modifier.moveKeys(active: Boolean, vertical: Boolean, onStep: (Boolean) -> Unit, onEnd: () -> Unit): Modifier =
    if (!active) this else {
        val requester = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            withFrameNanos { }
            runCatching { requester.requestFocus() }
        }
        val back = if (vertical) Key.DirectionUp else Key.DirectionLeft
        val forward = if (vertical) Key.DirectionDown else Key.DirectionRight
        this.focusRequester(requester).onPreviewKeyEvent { event ->
            when (event.key) {
                back, forward -> {
                    if (event.type == KeyEventType.KeyDown) onStep(event.key == back)
                    true
                }
                Key.DirectionCenter, Key.Enter, Key.NumPadEnter,
                Key.Back, Key.Escape -> {
                    if (event.type == KeyEventType.KeyUp) onEnd()
                    true
                }
                else -> true
            }
        }
    }
