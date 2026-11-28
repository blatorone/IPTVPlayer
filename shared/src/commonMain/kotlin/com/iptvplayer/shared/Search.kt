package com.iptvplayer.shared

private val searchSeparators = Regex("""[^\p{L}\p{N}]+""")

private fun searchWords(text: String): List<String> =
    normalizeCompatibility(text).lowercase().split(searchSeparators).filter(String::isNotEmpty)

/**
 * Whether [name] matches every word of [term], ignoring case and punctuation, so
 * "spider-man brand new" and "spiderman" both find "Spider-Man: Brand New Day".
 */
fun matchesSearch(name: String, term: String): Boolean {
    val query = searchWords(term)
    if (query.isEmpty()) return false
    val words = searchWords(name)
    val joined = words.joinToString("")
    return query.all { part -> words.any { it.startsWith(part) } || joined.contains(part) }
}

/**
 * Portals usually search for the literal text. The longest word of the search is sent
 * and the results are narrowed down to all words locally.
 */
fun portalSearchTerm(term: String): String =
    term.trim().split(Regex("""\s+""")).maxByOrNull { word -> searchWords(word).sumOf { it.length } }
        ?.trim { !it.isLetterOrDigit() }?.takeIf { it.isNotEmpty() } ?: term.trim()
