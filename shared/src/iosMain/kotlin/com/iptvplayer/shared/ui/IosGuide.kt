package com.iptvplayer.shared.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.window.ComposeUIViewController
import com.iptvplayer.shared.data.PortalProgramme
import com.iptvplayer.shared.data.StalkerChannel
import com.iptvplayer.shared.data.StalkerPortal
import com.iptvplayer.shared.resources.Res
import com.iptvplayer.shared.resources.channel_epg_refresh
import com.iptvplayer.shared.resources.edit_move
import com.iptvplayer.shared.resources.edit_visibility
import com.iptvplayer.shared.resources.hide_categories
import com.iptvplayer.shared.resources.move_step_down
import com.iptvplayer.shared.resources.move_step_up
import com.iptvplayer.shared.resources.show_categories
import org.jetbrains.compose.resources.stringResource
import androidx.compose.runtime.Composable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import platform.UIKit.UIViewController

/**
 * The programme guide of the Android app (ProgrammeTimeline) for the iOS app: the Swift side hands
 * over the channels of the open category and learns which channel is touched; the guide data
 * comes from the shared portal client.
 */
class IosGuide(
    address: String,
    mac: String,
    private val onHighlight: (StalkerChannel) -> Unit,
    private val onPlay: (StalkerChannel) -> Unit
) {
    private val portal = runCatching { StalkerPortal(address, mac) }.getOrNull()
    private var channels by mutableStateOf<List<StalkerChannel>>(emptyList())
    private var highlighted by mutableStateOf<StalkerChannel?>(null)
    private var playing by mutableStateOf<StalkerChannel?>(null)
    private val programmes = mutableStateMapOf<String, List<PortalProgramme>>()
    private val requested = HashSet<String>()
    /** Long press on a channel: the channel menu of the Swift side. */
    var onMenu: ((StalkerChannel) -> Unit)? = null
    /** The channel menu of the Android app (same window and rows); the Swift side carries out "up", "down",
     *  "hide", "show" and "epg". */
    var onMenuAction: ((StalkerChannel, String) -> Unit)? = null
    private var menu by mutableStateOf<StalkerChannel?>(null)
    private var menuPage by mutableStateOf(0)
    private val scope = kotlinx.coroutines.MainScope()

    /** Fetches the guide of one channel again (channel menu "EPG aktualisieren"). */
    fun refresh(id: String) {
        val channel = channels.firstOrNull { it.id == id } ?: return
        requested.remove(id)
        programmes.remove(id)
        scope.launch { load(listOf(channel)) }
    }
    // Merged channels: each channel's guide comes from the portal of its first stream.
    private val channelPortals = HashMap<String, Pair<String, String>>()
    private val portals = HashMap<Pair<String, String>, StalkerPortal?>()

    /** Like [show], with the portal (address, MAC) each channel belongs to. */
    fun showFrom(list: List<StalkerChannel>, addresses: List<String>, macs: List<String>) {
        list.forEachIndexed { index, channel ->
            val id = channel.id ?: return@forEachIndexed
            if (index < addresses.size && index < macs.size) channelPortals[id] = addresses[index] to macs[index]
        }
        show(list)
    }

    private fun portalFor(id: String): StalkerPortal? {
        val key = channelPortals[id] ?: return portal
        return portals.getOrPut(key) { runCatching { StalkerPortal(key.first, key.second) }.getOrNull() }
    }

    /** The channels to show (the open category); kept when the same ones come again. */
    fun show(list: List<StalkerChannel>) {
        val same = list.size == channels.size && list.indices.all { list[it].id == channels[it].id && list[it].name == channels[it].name }
        if (!same) channels = list
    }

    /** Marks the channel playing in the preview (by its portal id), or none. */
    fun setPlaying(id: String?) {
        playing = channels.firstOrNull { it.id != null && it.id == id }
        highlighted = playing ?: highlighted
    }

    fun controller(accentKey: String?): UIViewController = ComposeUIViewController {
        StreamWatchTheme(accentKey) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                val scroll = rememberLazyListState()
                val window = rememberGuideWindow()
                val focus = remember { FocusRequester() }
                ProgrammeTimeline(
                    channels = channels,
                    pinnedIds = emptySet(),
                    highlighted = highlighted,
                    playing = playing,
                    focusTarget = null,
                    programmes = { channel -> channel.id?.let { programmes[it] } },
                    programmeKey = { it.id },
                    scroll = scroll,
                    compact = true,
                    appearance = GuideAppearance(),
                    refreshKey = 0,
                    horizonHours = 24,
                    window = window,
                    active = true,
                    channelColumnFocus = focus,
                    restorePlayingFocus = false,
                    onPlayingFocusRestored = {},
                    onChannelLeft = {},
                    onVisibleChannels = { visible -> load(visible) },
                    onHighlight = { channel -> highlighted = channel; onHighlight(channel) },
                    onProgrammeFocus = { _, _ -> },
                    onPlay = { channel -> highlighted = channel; onPlay(channel) },
                    onTogglePin = {},
                    onChannelMenu = { channel ->
                        highlighted = channel
                        if (onMenuAction != null) { menuPage = 0; menu = channel } else onMenu?.invoke(channel)
                    }
                )
                menu?.let { ChannelMenu(it) }
            }
        }
    }

    /** Like ChannelMenuDialog of the Android app: move, visibility, refresh the guide. */
    @Composable
    private fun ChannelMenu(channel: StalkerChannel) {
        fun act(action: String) {
            menu = null
            onMenuAction?.invoke(channel, action)
        }
        SettingsDialog(channel.name, { menu = null }) {
            when (menuPage) {
                0 -> {
                    SettingRow(stringResource(Res.string.edit_move)) { menuPage = 1 }
                    SettingRow(stringResource(Res.string.edit_visibility)) { menuPage = 2 }
                    SettingRow(stringResource(Res.string.channel_epg_refresh)) { act("epg") }
                }
                // Touch has no arrow keys: one step per tap, the window stays open for more steps.
                1 -> {
                    SettingRow(stringResource(Res.string.move_step_up)) { onMenuAction?.invoke(channel, "up") }
                    SettingRow(stringResource(Res.string.move_step_down)) { onMenuAction?.invoke(channel, "down") }
                }
                else -> {
                    val hidden = ChannelEdits.isHidden(channel)
                    SettingRow(stringResource(Res.string.show_categories), selected = !hidden) { act("show") }
                    SettingRow(stringResource(Res.string.hide_categories), selected = hidden) { act("hide") }
                }
            }
        }
    }

    /** The guide of the visible channels, like the Android app (whole guide first, then per channel). */
    private suspend fun load(visible: List<StalkerChannel>) {
        for (channel in visible) {
            val id = channel.id ?: continue
            val client = portalFor(id) ?: continue
            if (!requested.add(id)) continue
            try {
                programmes[id] = normalizeSchedule(client.loadProgramme(channel, client.openSession()))
            } catch (error: CancellationException) {
                requested.remove(id)
                throw error
            } catch (_: Exception) {
                programmes[id] = emptyList()
            }
        }
    }
}
