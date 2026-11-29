package com.iptvplayer.shared.ui

import com.iptvplayer.shared.data.*
import com.iptvplayer.shared.resources.*


import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import kotlin.math.abs

enum class GuidePanel { GRID, CHANNELS, CATEGORIES, MENU, DETAILS }

enum class GuideInput(val label: org.jetbrains.compose.resources.StringResource) {
    REMOTE_LEFT(Res.string.control_left), REMOTE_RIGHT(Res.string.control_right),
    SWIPE_LEFT(Res.string.control_swipe_left), SWIPE_RIGHT(Res.string.control_swipe_right),
    REMOTE_UP(Res.string.control_up), REMOTE_DOWN(Res.string.control_down),
    SWIPE_UP(Res.string.control_swipe_up), SWIPE_DOWN(Res.string.control_swipe_down),
    LONG_BACK(Res.string.control_long_back), TAP(Res.string.control_tap),
    PLAY_PAUSE(Res.string.control_media_key), BACK(Res.string.navigation_back);

    val vertical get() = this in verticalInputs

    /** Wiping and tapping (Einstellungen → Bedienung → Touch); the rest are keys of the remote. */
    val touch get() = this in touchInputs

    /** What the input does without an own assignment (shown instead of "Standard"). */
    val defaultLabel: org.jetbrains.compose.resources.StringResource get() = when (this) {
        REMOTE_LEFT, SWIPE_LEFT -> Res.string.control_default_left
        REMOTE_RIGHT, SWIPE_RIGHT -> Res.string.control_default_right
        REMOTE_UP, SWIPE_UP -> Res.string.control_next_channel
        REMOTE_DOWN, SWIPE_DOWN -> Res.string.control_previous_channel
        LONG_BACK -> Res.string.control_default_long_back
        TAP -> Res.string.control_show_controls
        PLAY_PAUSE -> Res.string.control_play_pause
        BACK -> Res.string.navigation_back
    }

    private companion object {
        val verticalInputs = setOf(REMOTE_UP, REMOTE_DOWN, SWIPE_UP, SWIPE_DOWN)
        val touchInputs = setOf(SWIPE_LEFT, SWIPE_RIGHT, SWIPE_UP, SWIPE_DOWN, TAP)
    }
}

enum class ControlAction(val label: org.jetbrains.compose.resources.StringResource) {
    DEFAULT(Res.string.control_default),
    BACK(Res.string.navigation_back),
    CHANNELS(Res.string.channels),
    CATEGORIES(Res.string.back_to_categories),
    MENU(Res.string.guide_main_menu),
    DETAILS(Res.string.control_programme_details),
    FULLSCREEN(Res.string.control_fullscreen),
    PLAY_PAUSE(Res.string.control_play_pause),
    STOP(Res.string.stop_playback),
    CONTROLS(Res.string.control_show_controls),
    NEXT_CHANNEL(Res.string.control_next_channel), PREVIOUS_CHANNEL(Res.string.control_previous_channel),
    SEEK_BACK(Res.string.control_seek_back), SEEK_FORWARD(Res.string.control_seek_forward),
    SMART_SWITCH(Res.string.control_smart_switch)
}

@Composable
fun Modifier.guideNavigationInput(
    interceptRemote: (GuideInput) -> Boolean = { !it.vertical },
    interceptGesture: (GuideInput) -> Boolean = { !it.vertical },
    onInput: (GuideInput) -> Unit
): Modifier {
    val current = rememberUpdatedState(onInput)
    val gestureEnabled = rememberUpdatedState(interceptGesture)
    return onPreviewKeyEvent { event ->
        val input = when (event.key) {
            Key.DirectionLeft -> GuideInput.REMOTE_LEFT
            Key.DirectionRight -> GuideInput.REMOTE_RIGHT
            Key.DirectionUp -> GuideInput.REMOTE_UP
            Key.DirectionDown -> GuideInput.REMOTE_DOWN
            else -> null
        }
        if (input == null || !interceptRemote(input)) false else {
            if (event.type == KeyEventType.KeyUp) current.value(input)
            true
        }
    }.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var swipe: GuideInput? = null
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (event.changes.count { it.pressed } > 1) return@awaitEachGesture
                val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                val delta = change.position - down.position
                if (swipe == null && maxOf(abs(delta.x), abs(delta.y)) > viewConfiguration.touchSlop) {
                    val direction = if (abs(delta.x) >= abs(delta.y)) {
                        if (delta.x < 0) GuideInput.SWIPE_LEFT else GuideInput.SWIPE_RIGHT
                    } else {
                        if (delta.y < 0) GuideInput.SWIPE_UP else GuideInput.SWIPE_DOWN
                    }
                    if (!gestureEnabled.value(direction)) return@awaitEachGesture
                    swipe = direction
                }
                swipe?.let { direction ->
                    change.consume()
                    val distance = when (direction) {
                        GuideInput.SWIPE_UP -> -delta.y
                        GuideInput.SWIPE_DOWN -> delta.y
                        GuideInput.SWIPE_LEFT -> -delta.x
                        else -> delta.x
                    }
                    if (!change.pressed && distance >= 30.dp.toPx()) current.value(direction)
                }
            } while (change.pressed)
        }
    }
}

fun Modifier.onHorizontalRemote(
    allowRight: Boolean = true,
    onDirection: (right: Boolean) -> Unit
): Modifier = composed {
    // Only a press that started on this element triggers it. When focus moves here on
    // key down (for example Left from a neighbouring season button), the matching key
    // up must not immediately run this element's action as well.
    var pressed by remember { mutableStateOf<Key?>(null) }
    val action by rememberUpdatedState(onDirection)
    onPreviewKeyEvent { event ->
        val right = event.key == Key.DirectionRight
        if (event.key != Key.DirectionLeft && !(right && allowRight)) false else {
            when (event.type) {
                KeyEventType.KeyDown -> pressed = event.key
                KeyEventType.KeyUp -> {
                    if (pressed == event.key) action(right)
                    pressed = null
                }
            }
            true
        }
    }
}

fun guideChannelCategory(
    selected: String?,
    visible: List<String>,
    categories: Map<String, List<StalkerChannel>>,
    reference: StalkerChannel?
): String? = selected?.takeIf { it in visible }
    ?: visible.firstOrNull { reference != null && reference in categories[it].orEmpty() }
    ?: visible.firstOrNull()

fun GuidePanel.after(input: GuideInput): GuidePanel = when (input) {
    GuideInput.REMOTE_LEFT, GuideInput.SWIPE_LEFT -> when (this) {
        GuidePanel.DETAILS -> GuidePanel.GRID
        GuidePanel.GRID -> GuidePanel.CHANNELS
        GuidePanel.CHANNELS -> GuidePanel.CATEGORIES
        GuidePanel.CATEGORIES, GuidePanel.MENU -> GuidePanel.MENU
    }
    GuideInput.REMOTE_RIGHT -> when (this) {
        GuidePanel.GRID, GuidePanel.DETAILS -> GuidePanel.DETAILS
        else -> after(GuideInput.BACK)
    }
    GuideInput.SWIPE_RIGHT -> when (this) {
        GuidePanel.GRID, GuidePanel.DETAILS -> GuidePanel.DETAILS
        GuidePanel.CHANNELS -> GuidePanel.CATEGORIES
        GuidePanel.CATEGORIES, GuidePanel.MENU -> GuidePanel.MENU
    }
    GuideInput.BACK -> when (this) {
        GuidePanel.MENU -> GuidePanel.CATEGORIES
        GuidePanel.CATEGORIES -> GuidePanel.CHANNELS
        else -> GuidePanel.GRID
    }
    else -> this
}

fun GuidePanel.afterSeriesOverlay(input: GuideInput): GuidePanel = when (input) {
    GuideInput.REMOTE_LEFT, GuideInput.SWIPE_LEFT -> when (this) {
        GuidePanel.GRID -> GuidePanel.CHANNELS
        GuidePanel.CHANNELS -> GuidePanel.CATEGORIES
        else -> GuidePanel.MENU
    }
    GuideInput.BACK, GuideInput.REMOTE_RIGHT, GuideInput.SWIPE_RIGHT -> when (this) {
        GuidePanel.MENU -> GuidePanel.CATEGORIES
        GuidePanel.CATEGORIES -> GuidePanel.CHANNELS
        else -> GuidePanel.GRID
    }
    else -> this
}

fun GuidePanel.afterProgrammeGuide(input: GuideInput): GuidePanel = when (input) {
    GuideInput.REMOTE_LEFT, GuideInput.SWIPE_LEFT -> when (this) {
        GuidePanel.DETAILS -> GuidePanel.GRID
        GuidePanel.GRID -> GuidePanel.CATEGORIES
        else -> GuidePanel.MENU
    }
    // In the normal programme guide, right remains timeline/list navigation.
    // Programme details are opened with right only by the fullscreen overlay.
    GuideInput.REMOTE_RIGHT, GuideInput.SWIPE_RIGHT -> GuidePanel.GRID
    GuideInput.BACK -> GuidePanel.GRID
    else -> this
}
