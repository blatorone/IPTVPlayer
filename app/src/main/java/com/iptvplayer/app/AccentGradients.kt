package com.iptvplayer.app

import com.iptvplayer.shared.data.*

import com.iptvplayer.shared.ui.*
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import org.jetbrains.compose.resources.StringResource

// The accent colours and gradients live in the shared code (shared/ui/Accent.kt) since the iOS app
// uses the same; these names keep the Android code unchanged.
internal typealias AccentChoice = com.iptvplayer.shared.ui.AccentChoice
internal typealias AccentGradient = com.iptvplayer.shared.ui.AccentGradient

internal val LocalAccentGradient get() = com.iptvplayer.shared.ui.LocalAccentGradient

@Composable
internal fun accentBrush(): Brush = com.iptvplayer.shared.ui.accentBrush()

internal fun playerColors(accent: AccentChoice) = com.iptvplayer.shared.ui.playerColors(accent)
internal fun playerColors(gradient: AccentGradient) = com.iptvplayer.shared.ui.playerColors(gradient)
internal fun playerColors(color: Color, onColor: Color, container: Color) =
    com.iptvplayer.shared.ui.playerColors(color, onColor, container)

/** A shared text outside of Compose: the app has the same text under the same name. */
@android.annotation.SuppressLint("DiscouragedApi")
internal fun Context.sharedString(text: StringResource): String =
    resources.getIdentifier(text.key, "string", packageName).takeIf { it != 0 }?.let(::getString) ?: text.key

/** The saved gradient; without any colour chosen yet the "Beta iOS" gradient is the default. */
internal fun com.iptvplayer.shared.ui.AccentGradient.Companion.saved(preferences: SharedPreferences?, kids: Boolean): AccentGradient? {
    val name = preferences?.getString(key(kids), null)
    if (name == null && preferences?.contains(UserProfiles.accentKey(kids)) != true) return AccentGradient.BETA_IOS
    return parse(name)
}

// Shared texts (Compose resources of shared/) read with the same calls as the app's own texts:
// a text id from the shared code works wherever an R.string id did.
@Composable
internal fun stringResource(text: StringResource): String = org.jetbrains.compose.resources.stringResource(text)

@Composable
internal fun stringResource(text: StringResource, vararg arguments: Any): String =
    org.jetbrains.compose.resources.stringResource(text, *arguments)

internal fun Context.getString(text: StringResource): String = sharedString(text)

internal fun Context.getString(text: StringResource, vararg arguments: Any): String =
    @android.annotation.SuppressLint("DiscouragedApi")
    resources.getIdentifier(text.key, "string", packageName).takeIf { it != 0 }?.let { getString(it, *arguments) } ?: text.key
