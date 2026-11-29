package com.iptvplayer.shared.ui

import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSLocale
import platform.Foundation.preferredLanguages
import platform.UIKit.UIViewController

/**
 * The first start of the Android app for the iOS app: the language question, then the terms
 * (shared FirstStart.kt). The Swift side stores the answers and reports the acceptance to AppHub.
 */
object IosFirstStart {
    /** The device language as the app uses it (translated, else English): its tag. */
    fun deviceLanguageTag(): String = deviceLanguage().tag

    private fun deviceLanguage(): FirstStartLanguage =
        firstStartDeviceLanguage(NSLocale.preferredLanguages.mapNotNull { it as? String })

    /** [onChosen]: the chosen tag ("" = device language) and whether to mirror the layout. */
    fun languageController(accentKey: String?, onChosen: (String, Boolean) -> Unit): UIViewController =
        ComposeUIViewController {
            StreamWatchTheme(accentKey) {
                FirstLanguagePage(deviceLanguage()) { tag, mirror -> onChosen(tag.orEmpty(), mirror) }
            }
        }

    fun termsController(accentKey: String?, onAccept: () -> Unit, onExit: () -> Unit): UIViewController =
        ComposeUIViewController {
            StreamWatchTheme(accentKey) { TermsPage(onAccept, onExit) }
        }
}
