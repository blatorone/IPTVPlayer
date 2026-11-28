package com.iptvplayer.shared

/** Unicode NFKC normalization (e.g. full-width letters and ligatures to plain ones). */
expect fun normalizeCompatibility(text: String): String

private val labelWhitespace = Regex("""\s+""")

/** A channel or category name for comparing: NFKC, trimmed, single spaces, lower case. */
fun normalizedLabel(value: String): String =
    normalizeCompatibility(value).trim().replace(labelWhitespace, " ").lowercase()
