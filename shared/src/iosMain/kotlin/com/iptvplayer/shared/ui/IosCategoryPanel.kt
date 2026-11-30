package com.iptvplayer.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import com.iptvplayer.shared.resources.Res
import com.iptvplayer.shared.resources.edit_move
import com.iptvplayer.shared.resources.hide_categories
import com.iptvplayer.shared.resources.move_step_down
import com.iptvplayer.shared.resources.move_step_up
import org.jetbrains.compose.resources.stringResource
import platform.UIKit.UIViewController

/**
 * The category list of Live-TV for the iOS app with the buttons of the Android app; a long press
 * opens the Android category menu (move, hide). The Swift side carries out "up", "down" and "hide".
 */
class IosCategoryPanel(
    private val onSelect: (String) -> Unit,
    private val onAction: (String, String) -> Unit
) {
    private var names by mutableStateOf<List<String>>(emptyList())
    private var counts by mutableStateOf<List<Int>>(emptyList())
    private var selected by mutableStateOf<String?>(null)
    private var menu by mutableStateOf<String?>(null)
    private var moving by mutableStateOf(false)

    /** The categories (first "Alle Sender", which has no menu), their channel counts and the open one. */
    fun show(list: List<String>, channelCounts: List<Int>, open: String?) {
        if (list != names) names = list
        if (channelCounts != counts) counts = channelCounts
        selected = open
    }

    fun controller(accentKey: String?): UIViewController = ComposeUIViewController {
        StreamWatchTheme(accentKey) {
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
                LazyColumn(Modifier.fillMaxSize().padding(6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    items(names.indices.toList(), key = { names[it] }) { index ->
                        val name = names[index]
                        MenuButton(
                            name, Modifier.fillMaxWidth(),
                            selected = name == selected,
                            count = counts.getOrNull(index),
                            onLongPress = if (index == 0) null else ({ moving = false; menu = name })
                        ) { onSelect(name) }
                    }
                }
                menu?.let { CategoryMenu(it) }
            }
        }
    }

    /** Like CategoryActionDialog of the Android app. */
    @Composable
    private fun CategoryMenu(name: String) {
        SettingsDialog(name, { menu = null }) {
            if (moving) {
                // Touch has no arrow keys: one step per tap, the window stays open for more steps.
                SettingRow(stringResource(Res.string.move_step_up)) { onAction(name, "up") }
                SettingRow(stringResource(Res.string.move_step_down)) { onAction(name, "down") }
            } else {
                SettingRow(stringResource(Res.string.edit_move)) { moving = true }
                SettingRow(stringResource(Res.string.hide_categories)) {
                    menu = null
                    onAction(name, "hide")
                }
            }
        }
    }
}
