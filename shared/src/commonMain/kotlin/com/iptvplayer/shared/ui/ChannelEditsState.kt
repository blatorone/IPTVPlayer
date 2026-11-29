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
