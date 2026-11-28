package com.iptvplayer.shared

import platform.Foundation.NSString
import platform.Foundation.precomposedStringWithCompatibilityMapping

@Suppress("CAST_NEVER_SUCCEEDS")
actual fun normalizeCompatibility(text: String): String =
    (text as NSString).precomposedStringWithCompatibilityMapping
