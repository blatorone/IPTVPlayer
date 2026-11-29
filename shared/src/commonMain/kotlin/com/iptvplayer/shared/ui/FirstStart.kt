package com.iptvplayer.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.iptvplayer.shared.resources.Res
import com.iptvplayer.shared.resources.app_language
import com.iptvplayer.shared.resources.app_language_hint
import com.iptvplayer.shared.resources.app_language_system
import com.iptvplayer.shared.resources.disclaimer_accept
import com.iptvplayer.shared.resources.disclaimer_exit
import com.iptvplayer.shared.resources.disclaimer_text
import com.iptvplayer.shared.resources.disclaimer_title
import com.iptvplayer.shared.resources.first_language_change
import com.iptvplayer.shared.resources.first_language_keep
import com.iptvplayer.shared.resources.first_language_question
import com.iptvplayer.shared.resources.mirror_no
import com.iptvplayer.shared.resources.mirror_text
import com.iptvplayer.shared.resources.mirror_title
import com.iptvplayer.shared.resources.mirror_yes
import org.jetbrains.compose.resources.stringResource

/*
 * The first start of a new install, as in the Android app (Disclaimer.kt, AppLanguage.kt): first
 * the interface language, then the terms in that language. Nothing else can be used before
 * "Akzeptieren".
 */

/** A language of the interface: its tag, how it calls itself and its flag. */
class FirstStartLanguage(val tag: String, val name: String, val flag: String)

/** The translated interface languages, in the order of the Android app's list. */
val FIRST_START_LANGUAGES = listOf(
    FirstStartLanguage("cs", "Čeština", "🇨🇿"), FirstStartLanguage("da", "Dansk", "🇩🇰"),
    FirstStartLanguage("de", "Deutsch", "🇩🇪"), FirstStartLanguage("en", "English", "🇬🇧"),
    FirstStartLanguage("es", "Español", "🇪🇸"), FirstStartLanguage("fr", "Français", "🇫🇷"),
    FirstStartLanguage("hr", "Hrvatski", "🇭🇷"), FirstStartLanguage("bs", "Bosanski", "🇧🇦"),
    FirstStartLanguage("it", "Italiano", "🇮🇹"), FirstStartLanguage("lv", "Latviešu", "🇱🇻"),
    FirstStartLanguage("lt", "Lietuvių", "🇱🇹"), FirstStartLanguage("hu", "Magyar", "🇭🇺"),
    FirstStartLanguage("nl", "Nederlands", "🇳🇱"), FirstStartLanguage("nb", "Norsk", "🇳🇴"),
    FirstStartLanguage("pl", "Polski", "🇵🇱"), FirstStartLanguage("pt-BR", "Português (Brasil)", "🇧🇷"),
    FirstStartLanguage("ro", "Română", "🇷🇴"), FirstStartLanguage("sq", "Shqip", "🇦🇱"),
    FirstStartLanguage("sk", "Slovenský", "🇸🇰"), FirstStartLanguage("sl", "Slovenščina", "🇸🇮"),
    FirstStartLanguage("sr-Latn", "Srpski", "🇷🇸"), FirstStartLanguage("sv", "Svenska", "🇸🇪"),
    FirstStartLanguage("tr", "Türkçe", "🇹🇷"), FirstStartLanguage("ru", "Русский", "🇷🇺"),
    FirstStartLanguage("sr", "Српски", "🇷🇸"), FirstStartLanguage("uk", "Українська", "🇺🇦"),
    FirstStartLanguage("ar", "عربي", "🇸🇦"),
)

private val RIGHT_TO_LEFT = setOf("ar", "he")

/** The language the device asks for, if it is translated (else English), like on Android. */
fun firstStartDeviceLanguage(deviceTags: List<String>): FirstStartLanguage {
    val aliases = mapOf("no" to "nb", "iw" to "he")
    for (tag in deviceTags) {
        val candidates = listOf(tag, tag.substringBefore('-')).map { aliases[it] ?: it }
        FIRST_START_LANGUAGES.firstOrNull { it.tag in candidates }?.let { return it }
        if (tag.startsWith("pt")) return FIRST_START_LANGUAGES.first { it.tag == "pt-BR" }
    }
    return FIRST_START_LANGUAGES.first { it.tag == "en" }
}

@Composable
private fun FirstStartCard(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background), contentAlignment = Alignment.Center) {
        Surface(
            Modifier.widthIn(max = 900.dp).padding(24.dp),
            shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceContainer
        ) { content() }
    }
}

/**
 * First start, before the terms: keep the device language or choose another one (System first).
 * [onChosen]: the tag (null = device language) and whether a right-to-left layout is mirrored.
 */
@Composable
fun FirstLanguagePage(device: FirstStartLanguage, onChosen: (String?, Boolean) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    var askMirror by remember { mutableStateOf<Pair<FirstStartLanguage, String?>?>(null) }
    askMirror?.let { (language, tag) ->
        AlertDialog(
            onDismissRequest = { askMirror = null },
            title = { Text(stringResource(Res.string.mirror_title)) },
            text = { Text(stringResource(Res.string.mirror_text, language.name)) },
            confirmButton = { TextButton(onClick = { askMirror = null; onChosen(tag, true) }) { Text(stringResource(Res.string.mirror_yes)) } },
            dismissButton = { TextButton(onClick = { askMirror = null; onChosen(tag, false) }) { Text(stringResource(Res.string.mirror_no)) } }
        )
    }
    FirstStartCard {
        Column(Modifier.padding(28.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StreamWatchLogo(height = 28.dp)
            Text("🌐  " + stringResource(Res.string.app_language), style = MaterialTheme.typography.headlineSmall)
            if (choosing) {
                Text(stringResource(Res.string.app_language_hint), style = MaterialTheme.typography.bodySmall)
                SettingRow(stringResource(Res.string.app_language_system, device.name), selected = true) {
                    if (device.tag in RIGHT_TO_LEFT) askMirror = device to null else onChosen(null, false)
                }
                FIRST_START_LANGUAGES.forEach { language ->
                    SettingRow("${language.flag}  ${language.name}") {
                        if (language.tag in RIGHT_TO_LEFT) askMirror = language to language.tag else onChosen(language.tag, false)
                    }
                }
            } else {
                Text(stringResource(Res.string.first_language_question, device.name), style = MaterialTheme.typography.bodyLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    MenuButton(stringResource(Res.string.first_language_keep, device.name), Modifier) {
                        if (device.tag in RIGHT_TO_LEFT) askMirror = device to null else onChosen(null, false)
                    }
                    MenuButton(stringResource(Res.string.first_language_change), Modifier) { choosing = true }
                }
            }
        }
    }
}

/** First start: the terms fill the screen; nothing else can be used before "Akzeptieren". */
@Composable
fun TermsPage(onAccept: () -> Unit, onExit: () -> Unit) {
    FirstStartCard {
        Column(Modifier.padding(28.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            StreamWatchLogo(height = 28.dp)
            Text(stringResource(Res.string.disclaimer_title), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(Res.string.disclaimer_text),
                Modifier.weight(1f, fill = false).heightIn(max = 520.dp).verticalScroll(rememberScrollState()),
                style = MaterialTheme.typography.bodyMedium
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.End)) {
                TextButton(onClick = onExit) { Text(stringResource(Res.string.disclaimer_exit)) }
                TextButton(onClick = onAccept) { Text(stringResource(Res.string.disclaimer_accept)) }
            }
        }
    }
}
