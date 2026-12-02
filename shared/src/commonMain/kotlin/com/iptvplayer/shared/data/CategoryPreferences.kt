package com.iptvplayer.shared.data

import com.iptvplayer.shared.normalizeCompatibility




const val UNKNOWN_COUNTRY = "unknown"
const val ALL_CATALOG_ITEMS = "*"

private val countryCodes = isoCountryCodes() + "XK"
private val alternateCodes = mapOf(
    "UK" to "GB", "GBR" to "GB", "GER" to "DE", "SUI" to "CH",
    "NED" to "NL", "GRE" to "GR", "EL" to "GR", "UAE" to "AE",
    "KSA" to "SA", "POR" to "PT", "RSA" to "ZA", "KOS" to "XK",
    "XKX" to "XK", "CRO" to "HR", "SLO" to "SI", "BIH" to "BA"
)
private val alpha3Codes = countryCodes.mapNotNull { code -> iso3CountryCode(code)?.let { it to code } }.toMap()
private val countryNames by lazy {
    val languages = listOf(
        "de", "en", "fr", "es", "it", "pt", "nl", "tr", "pl", "ro", "ru", "uk", "ar"
    )
    countryCodes.flatMap { code ->
        languages.flatMap { language ->
            val name = normalizeCountryText(countryDisplayName(code, language))
            listOf(name to code, withoutAccents(name) to code)
        }
    }.filter { (name, _) -> name.length >= 4 }.groupBy({ it.first }, { it.second })
        .mapNotNull { (name, codes) -> codes.distinct().singleOrNull()?.let { name to it } }.toMap() +
        mapOf("SUEDKOREA" to "KR", "TSCHECHIEN" to "CZ", "KOSOVO" to "XK")
}

private val bracketedLabel = Regex("[\\[({<【「『]([^\\])}>】」』]{1,80})[\\])}>】」』]")
private val categoryDivider = Regex("[|¦｜┃│:/\\\\_·•,;–—-]+")
private val barePrefix = Regex("^([A-Z]{2,3})\\s+")
private val bareSuffix = Regex("\\s+([A-Z]{2,3})$")
private val formatCharacters = Regex("\\p{Cf}")
private val whitespace = Regex("[\\p{Z}\\s]+")
private val accents = Regex("\\p{M}+")

private fun normalizeCountryText(value: String): String =
    normalizeCompatibility(value).replace(formatCharacters, "")
        .replace(whitespace, " ").trim().uppercase()

private fun withoutAccents(value: String): String =
    normalizeDecomposed(value).replace(accents, "")

private fun countryToken(value: String, explicit: Boolean = false): String? {
    val token = normalizeCountryText(value)
    if (!explicit && token in setOf("TV", "SD")) return null
    if (token in countryCodes) return token
    alternateCodes[token]?.let { return it }
    alpha3Codes[token]?.let { return it }
    return countryNames[token] ?: countryNames[withoutAccents(token)]
}

private fun flagCountries(text: String): Set<String> = buildSet {
    val letters = codePoints(text)
    var index = 0
    while (index + 1 < letters.size) {
        val first = letters[index] - 0x1F1E6
        val second = letters[index + 1] - 0x1F1E6
        if (first in 0..25 && second in 0..25) {
            val code = "${'A' + first}${'A' + second}"
            if (code in countryCodes) add(code)
            index += 2
        } else index++
    }
}

// Country names that are also common words in channel or category names ("Love Island", "Chile con carne").
private val ambiguousCountryWords = setOf("ISLAND", "CHILE", "JORDAN", "GEORGIA", "JERSEY", "GUERNSEY", "TURKEY", "CHINA", "NIGER", "MALTA", "SAMOA", "KUBA")
private val countryWord = Regex("\\p{L}+")

/**
 * A country written out anywhere in a label ("Germany VIP", "24/7 Germany", "GERMANY HEVC"); also names of
 * two or three words ("United Kingdom"). Only when exactly one country is named; short or ambiguous words do not count.
 */
private fun countryWords(label: String): String? {
    val words = countryWord.findAll(normalizeCountryText(label)).map { it.value }.toList()
    val found = HashSet<String>()
    for (start in words.indices) for (size in 1..3) {
        if (start + size > words.size) break
        val phrase = words.subList(start, start + size).joinToString(" ")
        if (phrase.length < 5 || phrase in ambiguousCountryWords) continue
        (countryNames[phrase] ?: countryNames[withoutAccents(phrase)])?.let(found::add)
    }
    return found.singleOrNull()
}

// Country detection depends only on the text; category labels repeat for thousands of channels.
private val countryCache = HashMap<String, String>()

fun categoryCountry(name: String, explicit: String? = null, nameWords: Boolean = true): String {
    val key = (if (explicit == null) name else name + '\u0000' + explicit) + if (nameWords) "" else "\u0001"
    synchronizedBlock(countryCache) { countryCache[key] }?.let { return it }
    val country = detectCategoryCountry(name, explicit, nameWords)
    synchronizedBlock(countryCache) {
        if (countryCache.size > 50_000) countryCache.clear()
        countryCache[key] = country
    }
    return country
}

private fun detectCategoryCountry(name: String, explicit: String?, nameWords: Boolean): String {
    val field = explicit.orEmpty()
    countryToken(field, explicit = true)?.let { return it }
    val explicitMarkers = markedCountries(field)
    if (explicitMarkers.isNotEmpty()) return explicitMarkers.singleOrNull() ?: UNKNOWN_COUNTRY
    if (field.isNotBlank()) countryWords(field)?.let { return it }

    val label = normalizeCompatibility(name).replace(formatCharacters, "").trim()
    countryToken(label)?.let { return it }
    val marked = markedCountries(label)
    if (marked.isNotEmpty()) return marked.singleOrNull() ?: UNKNOWN_COUNTRY
    val bare = listOfNotNull(barePrefix.find(label), bareSuffix.find(label))
        .mapNotNull { countryToken(it.groupValues[1]) }.toSet()
    bare.singleOrNull()?.let { return it }
    if (bare.isEmpty() && nameWords) countryWords(label)?.let { return it }
    return UNKNOWN_COUNTRY
}

private fun markedCountries(label: String): Set<String> = buildSet {
    addAll(flagCountries(label))
    bracketedLabel.findAll(label).forEach { match ->
        countryToken(match.groupValues[1])?.let(::add)
    }
    if (categoryDivider.containsMatchIn(label)) {
        categoryDivider.split(label).forEach { part ->
            val cleaned = part.trim().trim('[', ']', '(', ')', '{', '}', '<', '>', '【', '】')
            countryToken(cleaned)?.let(::add)
        }
    }
}

fun countryLabel(code: String): String =
    countryDisplayName(code, "de")

fun categoryKey(section: PortalSection, id: String): String = "${section.name}:$id"

fun PortalCatalog.availableGroups(fallback: String): List<PortalGroup> {
    if (groups.isNotEmpty()) return groups
    val detected = titles.mapNotNull { title ->
        val id = title.categoryId ?: return@mapNotNull null
        PortalGroup(id, title.categoryName ?: id)
    }.distinctBy { it.id }
    return detected.ifEmpty {
        if (titles.isEmpty()) emptyList() else listOf(PortalGroup(ALL_CATALOG_ITEMS, fallback))
    }
}

/** The Unicode code points of [text] (surrogate pairs joined, like String.codePoints on the JVM). */
private fun codePoints(text: String): IntArray {
    val result = ArrayList<Int>(text.length)
    var index = 0
    while (index < text.length) {
        val high = text[index]
        if (high.isHighSurrogate() && index + 1 < text.length && text[index + 1].isLowSurrogate()) {
            result.add(((high.code - 0xD800) shl 10) + (text[index + 1].code - 0xDC00) + 0x10000)
            index += 2
        } else {
            result.add(high.code)
            index++
        }
    }
    return result.toIntArray()
}
