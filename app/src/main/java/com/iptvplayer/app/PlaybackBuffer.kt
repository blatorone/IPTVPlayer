package com.iptvplayer.app

import com.iptvplayer.shared.data.*

import com.iptvplayer.shared.ui.*

import androidx.core.content.edit
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.media3.exoplayer.DefaultLoadControl

/**
 * Fixed buffer sizes, as in other IPTV players. [startMs]: buffered before playback starts;
 * [rebufferMs]: before it continues after a stall; [minMs]/[maxMs]: how much is kept ahead.
 * A larger buffer starts a bit later but stutters less on unsteady streams.
 */
internal enum class BufferLevel(val label: Int, val minMs: Int, val maxMs: Int, val startMs: Int, val rebufferMs: Int) {
    SMALL(R.string.buffer_small, 15_000, 30_000, 2_000, 4_000),
    MEDIUM(R.string.buffer_medium, 30_000, 60_000, 4_000, 8_000),
    LARGE(R.string.buffer_large, 60_000, 120_000, 8_000, 15_000),
    VERY_LARGE(R.string.buffer_very_large, 90_000, 180_000, 15_000, 25_000)
}

private const val BUFFER_ENABLED = "buffer_enabled"
private const val BUFFER_LEVEL = "buffer_level"

/** The chosen buffer, or null when it is off (the player keeps its usual values). */
internal fun chosenBuffer(context: Context): BufferLevel? {
    val preferences = context.getSharedPreferences("catalog_visibility", Context.MODE_PRIVATE)
    if (!preferences.getBoolean(BUFFER_ENABLED, false)) return null
    return BufferLevel.entries.firstOrNull { it.name == preferences.getString(BUFFER_LEVEL, null) } ?: BufferLevel.MEDIUM
}

/** Buffer off (null) or one of the sizes; applies after a restart of the app. */
internal fun setChosenBuffer(context: Context, level: BufferLevel?) {
    context.getSharedPreferences("catalog_visibility", Context.MODE_PRIVATE).edit {
        putBoolean(BUFFER_ENABLED, level != null)
        if (level != null) putString(BUFFER_LEVEL, level.name)
    }
}

/** Timeshift off (null) or on with this many minutes. */
internal fun setTimeshiftMinutes(context: Context, minutes: Int?) {
    context.getSharedPreferences("catalog_visibility", Context.MODE_PRIVATE).edit {
        putBoolean("timeshift_enabled", minutes != null)
        if (minutes != null) putInt("timeshift_minutes", minutes)
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun bufferLoadControl(level: BufferLevel?): DefaultLoadControl =
    if (level == null) DefaultLoadControl()
    else DefaultLoadControl.Builder()
        .setBufferDurationsMs(level.minMs, level.maxMs, level.startMs, level.rebufferMs)
        .build()

/** Settings rows under Wiedergabe: buffer on/off and its size (applies after a restart of the app). */
@Composable
internal fun BufferSettings() {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("catalog_visibility", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(preferences.getBoolean(BUFFER_ENABLED, false)) }
    var level by remember { mutableStateOf(chosenBuffer(context) ?: BufferLevel.MEDIUM) }
    var changed by remember { mutableStateOf(false) }
    SettingRow(stringResource(R.string.buffer_setting), selected = enabled) {
        enabled = !enabled
        changed = true
        preferences.edit { putBoolean(BUFFER_ENABLED, enabled) }
    }
    if (enabled) SettingRow(stringResource(R.string.buffer_size_setting, stringResource(level.label))) {
        level = BufferLevel.entries[(level.ordinal + 1) % BufferLevel.entries.size]
        changed = true
        preferences.edit { putString(BUFFER_LEVEL, level.name) }
    }
    Text(
        stringResource(if (changed) R.string.buffer_restart_hint else R.string.buffer_hint),
        style = MaterialTheme.typography.bodySmall,
        color = if (changed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/** Settings rows under Wiedergabe: timeshift on/off and how long it keeps. */
@Composable
internal fun TimeshiftSettings() {
    val context = LocalContext.current
    val preferences = remember(context) { context.getSharedPreferences("catalog_visibility", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(preferences.getBoolean("timeshift_enabled", false)) }
    var minutes by remember { mutableIntStateOf(preferences.getInt("timeshift_minutes", 30).takeIf { it in TIMESHIFT_DURATIONS } ?: 30) }
    SettingRow(stringResource(R.string.timeshift_setting), selected = enabled) {
        enabled = !enabled
        preferences.edit { putBoolean("timeshift_enabled", enabled) }
    }
    if (enabled) SettingRow(stringResource(R.string.timeshift_duration_setting, minutes)) {
        minutes = TIMESHIFT_DURATIONS[(TIMESHIFT_DURATIONS.indexOf(minutes) + 1) % TIMESHIFT_DURATIONS.size]
        preferences.edit { putInt("timeshift_minutes", minutes) }
    }
    Text(stringResource(R.string.timeshift_hint), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Settings row under Wiedergabe: the experimental smooth portal switch (always selectable). */
@Composable
internal fun SmoothSwitchSettings() {
    val context = LocalContext.current
    var enabled by remember { mutableStateOf(smoothSwitchEnabled(context)) }
    val weak = remember { weakDevice(context) }
    SettingRow(stringResource(R.string.smooth_switch_setting), selected = enabled) {
        enabled = !enabled
        setSmoothSwitchEnabled(context, enabled)
    }
    Text(stringResource(R.string.smooth_switch_hint), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    val pauses = if (enabled) SmoothSwitch.pauses() else null
    if (pauses != null) {
        // The pause ends on the monotonic clock; shown as the wall-clock time the last one ends.
        val until = System.currentTimeMillis() + (pauses.second - timeshiftNow())
        Text(stringResource(R.string.smooth_switch_paused, pauses.first,
            java.text.DateFormat.getTimeInstance(java.text.DateFormat.SHORT).format(java.util.Date(until))),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
    if (enabled) {
        var always by remember { mutableStateOf(smoothSwitchAlways(context)) }
        SettingRow(stringResource(R.string.smooth_switch_always_setting), selected = always) {
            always = !always
            setSmoothSwitchAlways(context, always)
        }
        Text(stringResource(R.string.smooth_switch_always_hint), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    if (weak) Text(stringResource(R.string.smooth_switch_weak_device), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error)
}
