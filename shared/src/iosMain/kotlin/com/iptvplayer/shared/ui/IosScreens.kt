package com.iptvplayer.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.ComposeUIViewController
import platform.UIKit.UIViewController

// Entry points of the iOS app into the shared screens. The accent is saved on iOS as one key:
// a gradient name (e.g. "BETA_IOS") or "color:<NAME>" for a plain colour; none = "Beta iOS".

fun accentGradientOf(accentKey: String?): AccentGradient? = when {
    accentKey == null -> AccentGradient.BETA_IOS
    accentKey.startsWith("color:") -> null
    else -> AccentGradient.parse(accentKey) ?: AccentGradient.BETA_IOS
}

fun accentChoiceOf(accentKey: String?): AccentChoice =
    AccentChoice.entries.firstOrNull { "color:${it.name}" == accentKey } ?: AccentChoice.RED

/** The colours of the accent for the SwiftUI parts (ARGB): the gradient's two or three, or the plain one. */
fun accentArgb(accentKey: String?): List<Long> =
    (accentGradientOf(accentKey)?.colors ?: listOf(accentChoiceOf(accentKey).color)).map { it.toArgb().toLong() and 0xFFFFFFFFL }

/** The look of the Android app around a shared screen. */
@Composable
fun StreamWatchTheme(accentKey: String?, content: @Composable () -> Unit) {
    val gradient = accentGradientOf(accentKey)
    MaterialTheme(colorScheme = gradient?.let(::playerColors) ?: playerColors(accentChoiceOf(accentKey))) {
        // Posters, pictures and logos come from the iOS image loader (Android: its own).
        CompositionLocalProvider(
            LocalAccentGradient provides gradient,
            LocalChannelLogo provides { address, modifier -> IosChannelLogo(address, modifier) },
            LocalPortalImage provides { address, modifier, scale, pixels -> IosPortalImage(address, modifier, scale, pixels) }
        ) { content() }
    }
}

/** Einstellungen → Darstellung → Farbe: the colour palette of the Android app with its example. */
fun AccentPaletteController(accentKey: String?, onChange: (String) -> Unit): UIViewController = ComposeUIViewController {
    var key by remember { mutableStateOf(accentKey) }
    StreamWatchTheme(key) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccentPalette(
                    accentChoiceOf(key), accentGradientOf(key),
                    onChoose = { choice -> "color:${choice.name}".also { key = it; onChange(it) } },
                    onChooseGradient = { gradient -> gradient.name.also { key = it; onChange(it) } }
                )
            }
        }
    }
}
