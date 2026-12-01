package com.iptvplayer.app

import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import com.iptvplayer.shared.ui.SettingRow

/**
 * Setting "Tastatur automatisch öffnen" (Bedienung, default off): on, a field opens the keyboard as
 * soon as it gets the focus, so pages put their first focus on a button next to the field instead.
 */
internal object KeyboardSetting {
    var automatic by mutableStateOf(false)
}

/** What a text field inside [TvTyping] calls when the keyboard's "Fertig"/"Weiter" is pressed. */
internal class TvTypingScope(
    /** The field's own modifier (fills the frame; only focusable while typing). */
    val fieldModifier: Modifier,
    /** Closes the keyboard and moves the focus one step down (to the next field without opening it). */
    val finish: () -> Unit,
    /** Closes the keyboard; the focus stays on the field's frame (the caller moves it itself). */
    val stop: () -> Unit
)

/**
 * A text field for the remote: the focus first lands on a frame around the field, without the
 * keyboard (so it can be skipped with the arrow keys). OK opens the keyboard; "Fertig"/"Weiter"
 * closes it again and goes one step down. With touch the field works as before (tap = keyboard).
 */
@Composable
internal fun TvTyping(modifier: Modifier = Modifier, field: @Composable TvTypingScope.() -> Unit) {
    val touch = LocalInputModeManager.current.inputMode == InputMode.Touch
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val outer = remember { FocusRequester() }
    val inner = remember { FocusRequester() }
    var typing by remember { mutableStateOf(false) }
    var frameFocused by remember { mutableStateOf(false) }
    LaunchedEffect(typing) {
        if (typing) {
            withFrameNanos { }
            runCatching { inner.requestFocus() }
            keyboard?.show()
        }
    }
    var returning by remember { mutableStateOf(false) }
    // "Tastatur automatisch öffnen": the first focus of a page that lands on the field moves on to the
    // next button below (or above), so the keyboard does not open by itself on opening the page.
    val shownAt = remember { android.os.SystemClock.uptimeMillis() }
    var passOn by remember { mutableStateOf(0) }
    LaunchedEffect(passOn) {
        if (passOn == 0) return@LaunchedEffect
        withFrameNanos { }
        if (!focusManager.moveFocus(FocusDirection.Down)) focusManager.moveFocus(FocusDirection.Up)
    }
    val stop: () -> Unit = {
        keyboard?.hide()
        returning = true
        runCatching { outer.requestFocus() }
        returning = false
        typing = false
    }
    val finish: () -> Unit = {
        stop()
        focusManager.moveFocus(FocusDirection.Down)
    }
    val accent = MaterialTheme.colorScheme.primary
    Box(
        modifier
            .border(if (frameFocused) 2.dp else 0.dp, if (frameFocused) accent else Color.Transparent, RoundedCornerShape(8.dp))
            .focusRequester(outer)
            .onFocusChanged {
                frameFocused = it.isFocused
                // "Tastatur automatisch öffnen": arriving on the field opens the keyboard at once.
                if (it.isFocused && KeyboardSetting.automatic && !returning && !typing) {
                    if (android.os.SystemClock.uptimeMillis() - shownAt < 800) passOn++ else typing = true
                }
            }
            .onPreviewKeyEvent { event ->
                // Only while the frame itself has the focus: OK starts typing.
                if (!frameFocused || typing) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                        if (event.type == KeyEventType.KeyUp) typing = true
                        true
                    }
                    else -> false
                }
            }
            .focusProperties { canFocus = !touch }
            .focusable()
    ) {
        TvTypingScope(
            Modifier.fillMaxWidth()
                .focusRequester(inner)
                .focusProperties { canFocus = typing || touch }
                .onFocusChanged { if (!it.hasFocus && typing) typing = false },
            finish, stop
        ).field()
    }
}

/** The switch "Tastatur automatisch öffnen" with its explanation (Einstellungen > Bedienung). */
@Composable
internal fun KeyboardSettingRow(preferences: android.content.SharedPreferences?) {
    SettingRow(androidx.compose.ui.res.stringResource(R.string.keyboard_auto_open), Modifier, selected = KeyboardSetting.automatic) {
        KeyboardSetting.automatic = !KeyboardSetting.automatic
        preferences?.edit()?.putBoolean("keyboard_auto_open", KeyboardSetting.automatic)?.apply()
    }
    androidx.compose.material3.Text(
        androidx.compose.ui.res.stringResource(R.string.keyboard_auto_open_hint),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

/**
 * The heading of a film or series category above the posters. Opening a category also syncs with
 * Trakt once (only with a Trakt account), so the marks and lists are always up to date.
 */
@Composable
internal fun CategoryHeading(
    title: String,
    style: androidx.compose.ui.text.TextStyle,
    traktConnected: Boolean,
    /** "120 von 500 Titeln", beside the name (before, a line of its own that showed up while loading). */
    count: String? = null,
    onTrakt: () -> Unit
) {
    androidx.compose.foundation.layout.Row(
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.material3.Text(title, style = style, maxLines = 1)
        if (count != null) androidx.compose.material3.Text(
            count, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1
        )
    }
    LaunchedEffect(title, traktConnected) { if (traktConnected) onTrakt() }
}

/** Order of the Merkliste in "Mein Bereich" (newest added first by default). */
internal enum class MerklisteSort(val label: Int) {
    ADDED(R.string.merkliste_sort_added), NAME(R.string.merkliste_sort_name), YEAR(R.string.merkliste_sort_year)
}

/**
 * The heading of a shelf of "Mein Bereich"; the Merkliste has its order beside it, like the title filters.
 * Returns the modifier for the posters below: Up from any of them goes to the order button (before, it had
 * to be reached from the far right).
 */
@Composable
internal fun ShelfHeading(label: String, sort: MerklisteSort?, onSort: (MerklisteSort) -> Unit): Modifier {
    val sortFocus = remember { FocusRequester() }
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
        horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(12.dp)
    ) {
        androidx.compose.material3.Text(label, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
        if (sort != null) Box {
            var open by remember { mutableStateOf(false) }
            com.iptvplayer.shared.ui.MenuButton(
                androidx.compose.ui.res.stringResource(R.string.merkliste_sort, androidx.compose.ui.res.stringResource(sort.label)),
                Modifier.focusRequester(sortFocus)
            ) { open = true }
            androidx.compose.material3.DropdownMenu(open, onDismissRequest = { open = false }) {
                MerklisteSort.entries.forEach { entry ->
                    androidx.compose.material3.DropdownMenuItem(
                        text = { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(entry.label)) },
                        onClick = { open = false; onSort(entry) }
                    )
                }
            }
        }
    }
    return if (sort != null) Modifier.focusProperties { up = sortFocus } else Modifier
}

/**
 * After a title was removed from a row of "Mein Bereich": the focus goes to the title now at its place
 * (or the one before when it was the last), instead of jumping up to the categories. [pending] is the
 * row label and the index of the removed title; the result gives the modifier of each index.
 */
@Composable
internal fun refocusAfterRemoval(label: String, count: Int, pending: Pair<String, Int>?, onDone: () -> Unit): (Int) -> Modifier {
    val requester = remember { FocusRequester() }
    val target = pending?.takeIf { it.first == label }?.second?.coerceAtMost(count - 1)?.takeIf { it >= 0 }
    LaunchedEffect(target, count) {
        if (target == null) return@LaunchedEffect
        repeat(3) { withFrameNanos { } }
        runCatching { requester.requestFocus() }
        onDone()
    }
    return { index -> if (index == target) Modifier.focusRequester(requester) else Modifier }
}

/** Setting "Quelle beim Senderwechsel anzeigen" (Wiedergabe, default on): the source badge top right. */
internal object SourceBadgeSetting {
    var shown by mutableStateOf(true)
}

@Composable
internal fun SourceBadgeSettingRow(preferences: android.content.SharedPreferences?) {
    SettingRow(androidx.compose.ui.res.stringResource(R.string.source_badge_setting), Modifier, selected = SourceBadgeSetting.shown) {
        SourceBadgeSetting.shown = !SourceBadgeSetting.shown
        preferences?.edit()?.putBoolean("source_badge_shown", SourceBadgeSetting.shown)?.apply()
    }
}

/** "User-Agent (alle Quellen)": the name StreamWatch sends to every source without its own; empty: default. */
@Composable
internal fun GeneralUserAgentRow(preferences: android.content.SharedPreferences?) {
    var value by remember { mutableStateOf(com.iptvplayer.shared.data.UserAgents.general) }
    androidx.compose.material3.Text(
        androidx.compose.ui.res.stringResource(R.string.user_agent_hint),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant
    )
    TvTyping(Modifier.fillMaxWidth()) {
        androidx.compose.material3.OutlinedTextField(
            value = value, singleLine = true,
            onValueChange = { text ->
                value = text.take(300)
                com.iptvplayer.shared.data.UserAgents.general = value.trim()
                preferences?.edit()?.putString("user_agent", value.trim())?.apply()
            },
            label = { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(R.string.user_agent_general)) },
            keyboardActions = androidx.compose.foundation.text.KeyboardActions { finish() },
            modifier = fieldModifier
        )
    }
}

/** An episode is marked as watched while [count] earlier ones are not. */
internal class EarlierEpisodesAsk(val count: Int, val onlyThis: () -> Unit, val withEarlier: () -> Unit)

/** "Nur diese Folge" or "Auch alle davor" (only asked when marking as watched). */
@androidx.compose.runtime.Composable
internal fun EarlierEpisodesDialog(ask: EarlierEpisodesAsk, onClose: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onClose,
        title = { androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(R.string.earlier_episodes_title)) },
        text = {
            androidx.compose.material3.Text(
                androidx.compose.ui.res.pluralStringResource(R.plurals.earlier_episodes_text, ask.count, ask.count)
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = { onClose(); ask.withEarlier() }) {
                androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(R.string.earlier_episodes_all))
            }
        },
        dismissButton = {
            androidx.compose.material3.TextButton(onClick = { onClose(); ask.onlyThis() }) {
                androidx.compose.material3.Text(androidx.compose.ui.res.stringResource(R.string.earlier_episodes_only))
            }
        }
    )
}
