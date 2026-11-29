package com.iptvplayer.app

import android.content.SharedPreferences
import android.view.KeyEvent
import androidx.compose.runtime.mutableStateListOf
import androidx.core.content.edit
import com.iptvplayer.shared.ui.ControlAction

/*
 * Learned keys (Einstellungen → Bedienung → Tasten belegen → "Taste lernen"): any key of the
 * remote that the app does not need itself can run a function, separately in Live-TV and in
 * films/series fullscreen, on a short or a long press. Only keys, not touch.
 */

/** Where a learned key works. */
internal enum class KeyContext(val label: Int) {
    LIVE(R.string.key_context_live),
    VOD(R.string.key_context_vod)
}

internal data class LearnedKey(val keyCode: Int, val long: Boolean, val context: KeyContext, val action: ControlAction) {
    fun encode() = "${context.name}|$keyCode|${if (long) 1 else 0}|${action.name}"

    companion object {
        fun parse(raw: String): LearnedKey? {
            val parts = raw.split('|')
            if (parts.size != 4) return null
            return LearnedKey(
                parts[1].toIntOrNull() ?: return null,
                parts[2] == "1",
                KeyContext.entries.firstOrNull { it.name == parts[0] } ?: return null,
                ControlAction.entries.firstOrNull { it.name == parts[3] } ?: return null
            )
        }
    }
}

private const val LEARNED_KEYS = "learned_keys"

internal object KeyMap {
    /** While set, the next key is handed here ("Taste lernen") instead of being used. */
    @Volatile var capture: ((Int) -> Unit)? = null
    /** The fullscreen the viewer is in (null: no learned key works there). */
    @Volatile var context: KeyContext? = null
    /** Runs a function of a learned key; set by the main screen. */
    @Volatile var handler: ((ControlAction) -> Boolean)? = null

    val keys = mutableStateListOf<LearnedKey>()
    private var held: Int? = null
    private var longDone = false

    fun load(preferences: SharedPreferences?) {
        keys.clear()
        preferences?.getStringSet(LEARNED_KEYS, emptySet()).orEmpty().mapNotNullTo(keys, LearnedKey::parse)
        keys.sortBy { it.encode() }
    }

    /** Adds [key]; one function per key, press type and place, so an older one is replaced. */
    fun put(preferences: SharedPreferences?, key: LearnedKey) {
        keys.removeAll { it.keyCode == key.keyCode && it.long == key.long && it.context == key.context }
        keys.add(key)
        save(preferences)
    }

    fun remove(preferences: SharedPreferences?, key: LearnedKey) {
        keys.remove(key)
        save(preferences)
    }

    fun clear(preferences: SharedPreferences?) {
        keys.clear()
        save(preferences)
    }

    private fun save(preferences: SharedPreferences?) {
        preferences?.edit { putStringSet(LEARNED_KEYS, keys.map { it.encode() }.toSet()) }
    }

    /**
     * Keys the app needs itself (or the system): they cannot be learned. The arrows and the play
     * key are set in the lists above, OK and Back are needed to operate the app at all.
     */
    fun reserved(keyCode: Int): Boolean = keyCode in setOf(
        KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER,
        KeyEvent.KEYCODE_NUMPAD_ENTER, KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B,
        KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT,
        KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE,
        KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_SLEEP, KeyEvent.KEYCODE_WAKEUP, KeyEvent.KEYCODE_APP_SWITCH,
        KeyEvent.KEYCODE_ASSIST, KeyEvent.KEYCODE_VOICE_ASSIST, KeyEvent.KEYCODE_SEARCH, KeyEvent.KEYCODE_SETTINGS,
        KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_UNKNOWN
    )

    /** From the activity, before anything else: true when the key was used here. */
    fun dispatch(event: KeyEvent): Boolean {
        val code = event.keyCode
        capture?.let { learn ->
            if (reserved(code)) return code != KeyEvent.KEYCODE_BACK // Back still closes the dialog
            if (event.action == KeyEvent.ACTION_UP) learn(code)
            return true
        }
        val place = context ?: return false
        val short = keys.firstOrNull { it.keyCode == code && it.context == place && !it.long }
        val long = keys.firstOrNull { it.keyCode == code && it.context == place && it.long }
        if (short == null && long == null) return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> {
                if (event.repeatCount == 0) {
                    held = code
                    longDone = false
                } else if (long != null && !longDone && held == code) {
                    longDone = true
                    handler?.invoke(long.action)
                }
            }
            KeyEvent.ACTION_UP -> {
                if (!longDone && held == code && !event.isCanceled) short?.let { handler?.invoke(it.action) }
                held = null
                longDone = false
            }
        }
        return true
    }
}

/** A readable name of a key ("Rot", "Kanal +", "Info"; otherwise the system name). */
internal fun keyName(context: android.content.Context, keyCode: Int): String {
    val known = when (keyCode) {
        KeyEvent.KEYCODE_PROG_RED -> R.string.key_red
        KeyEvent.KEYCODE_PROG_GREEN -> R.string.key_green
        KeyEvent.KEYCODE_PROG_YELLOW -> R.string.key_yellow
        KeyEvent.KEYCODE_PROG_BLUE -> R.string.key_blue
        KeyEvent.KEYCODE_CHANNEL_UP -> R.string.key_channel_up
        KeyEvent.KEYCODE_CHANNEL_DOWN -> R.string.key_channel_down
        KeyEvent.KEYCODE_INFO -> R.string.key_info
        KeyEvent.KEYCODE_GUIDE -> R.string.key_guide
        KeyEvent.KEYCODE_MENU -> R.string.key_menu
        KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> R.string.key_fast_forward
        KeyEvent.KEYCODE_MEDIA_REWIND -> R.string.key_rewind
        KeyEvent.KEYCODE_MEDIA_NEXT -> R.string.key_next
        KeyEvent.KEYCODE_MEDIA_PREVIOUS -> R.string.key_previous
        KeyEvent.KEYCODE_MEDIA_STOP -> R.string.key_stop
        KeyEvent.KEYCODE_CAPTIONS -> R.string.key_captions
        else -> null
    }
    if (known != null) return context.getString(known)
    if (keyCode in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9) return context.getString(R.string.key_number, keyCode - KeyEvent.KEYCODE_0)
    return KeyEvent.keyCodeToString(keyCode).removePrefix("KEYCODE_").replace('_', ' ').lowercase()
        .replaceFirstChar { it.uppercase() }
}
