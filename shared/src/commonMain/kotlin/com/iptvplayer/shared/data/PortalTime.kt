@file:OptIn(kotlin.time.ExperimentalTime::class, kotlin.io.encoding.ExperimentalEncodingApi::class)

package com.iptvplayer.shared.data

import kotlin.io.encoding.Base64
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.UtcOffset
import kotlinx.datetime.atStartOfDayIn
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

// Times and dates of portals and guides, read as the Android app read them with java.time
// (moved from StalkerPortal.kt and XmlTvGuide.kt).

/** "+0100", "+01:00", "+01", "Z" … (like java.time.ZoneOffset.of) in seconds; null when invalid. */
private fun offsetSeconds(id: String): Int? {
    if (id == "Z") return 0
    val match = Regex("""([+-])(\d{1,2})(?::?(\d{2}))?(?::?(\d{2}))?""").matchEntire(id) ?: return null
    val (sign, h, m, s) = match.destructured
    if (h.length == 1 && (m.isNotEmpty() || s.isNotEmpty())) return null
    val hours = h.toInt()
    val minutes = m.ifEmpty { "0" }.toInt()
    val seconds = s.ifEmpty { "0" }.toInt()
    if (hours > 18 || minutes > 59 || seconds > 59) return null
    val total = hours * 3600 + minutes * 60 + seconds
    if (total > 18 * 3600) return null
    return if (sign == "-") -total else total
}

/** A date whose day 29–31 does not exist in the month moves to the month's last day (java.time SMART). */
private fun smartDate(year: Int, month: Int, day: Int): LocalDate {
    if (day > 31 || day < 1) throw IllegalArgumentException("day")
    var d = day
    while (true) {
        try { return LocalDate(year, month, d) } catch (error: IllegalArgumentException) {
            if (d <= 28) throw error
            d--
        }
    }
}

/** XMLTV time "yyyyMMddHHmmss +0100" (seconds may be missing) in epoch seconds. */
fun xmlTvTime(value: String?): Long? {
    val parts = value?.trim()?.split(Regex("\\s+"), limit = 2) ?: return null
    val time = parts.first()
    if (time.length !in setOf(12, 14) || !time.all(Char::isDigit)) return null
    return runCatching {
        val offset = offsetSeconds(parts.getOrElse(1) { "+0000" }) ?: error("offset")
        val t = time.padEnd(14, '0')
        val date = smartDate(t.substring(0, 4).toInt(), t.substring(4, 6).toInt(), t.substring(6, 8).toInt())
        val dateTime = LocalDateTime(date.year, date.month, date.day, t.substring(8, 10).toInt(), t.substring(10, 12).toInt(), t.substring(12, 14).toInt())
        dateTime.toInstant(UtcOffset(seconds = offset)).epochSeconds
    }.getOrNull()
}

/** A programme time of a portal: epoch seconds or milliseconds, XMLTV, ISO with or without offset. */
fun portalProgrammeTime(value: String?): Long? {
    val text = value?.trim()?.takeIf(String::isNotEmpty) ?: return null
    text.toLongOrNull()?.let { number ->
        if (number in 1_000_000_000L..9_999_999_999L) return number
        if (number in 1_000_000_000_000L..9_999_999_999_999L) return number / 1_000
    }
    val iso = text.replace(' ', 'T')
    return xmlTvTime(text) ?: runCatching {
        // An offset is required here (java.time.OffsetDateTime.parse).
        require(Regex(""".*(Z|[+-]\d{2}(:?\d{2})?)$""").matches(iso))
        Instant.parse(iso).epochSeconds
    }.getOrNull() ?: runCatching {
        LocalDateTime.parse(iso).toInstant(TimeZone.currentSystemDefault()).epochSeconds
    }.getOrNull()
}

/** Some portals send programme texts Base64-encoded. */
fun decodeProgrammeText(value: String): String {
    if (value.length < 8 || !value.matches(Regex("[A-Za-z0-9+/]+={0,2}"))) return value
    val decoded = runCatching {
        Base64.Default.withPadding(Base64.PaddingOption.PRESENT_OPTIONAL).decode(value)
            .decodeToString(throwOnInvalidSequence = true).trim()
    }.getOrNull() ?: return value
    return decoded.takeIf { text ->
        text.any(Char::isLetter) && text.none { it.isISOControl() && !it.isWhitespace() }
    } ?: value
}

/** The end of a portal subscription: ISO date, dd.mm.yyyy / dd/mm/yyyy or epoch seconds/milliseconds. */
fun parsePortalExpiry(value: String?): LocalDate? {
    val text = value?.trim().orEmpty()
    val date = when {
        Regex("""\d{4}-\d{2}-\d{2}(?:[T ].*)?""").matches(text) ->
            runCatching { LocalDate.parse(text.take(10)) }.getOrNull()
        Regex("""\d{1,2}[./]\d{1,2}[./]\d{4}(?:\s.*)?""").matches(text) -> {
            val parts = text.substringBefore(' ').split('.', '/')
            runCatching { LocalDate(parts[2].toInt(), parts[1].toInt(), parts[0].toInt()) }.getOrNull()
        }
        Regex("""\d{10}|\d{13}""").matches(text) -> {
            val epoch = text.toLong()
            val instant = if (text.length == 10) Instant.fromEpochSeconds(epoch) else Instant.fromEpochMilliseconds(epoch)
            instant.toLocalDateTime(TimeZone.UTC).date
        }
        else -> null
    }
    return date?.takeIf { it.year in 2000..2200 }
}

private val englishMonths = listOf(
    "january", "february", "march", "april", "may", "june",
    "july", "august", "september", "october", "november", "december"
)

/**
 * Dates some portals put into the phone field: "March 3, 2027, 10:00 PM" or "03.15.2027"
 * (java.text.SimpleDateFormat, US English, not lenient; text after the date is ignored).
 */
fun parseSparklePortalDate(value: String?): LocalDate? {
    val text = value?.trim().orEmpty()
    if (text.isEmpty()) return null
    val long = Regex("""^([A-Za-z]+) (\d{1,2}), (\d{1,4}), (\d{1,2}):(\d{1,2}) ([AaPp][Mm])""").find(text)?.let { match ->
        val (monthName, day, year, hour, minute) = match.destructured
        val month = englishMonths.indexOfFirst { it == monthName.lowercase() || it.take(3) == monthName.lowercase() } + 1
        if (month == 0 || hour.toInt() !in 1..12 || minute.toInt() !in 0..59) null
        else runCatching { LocalDate(year.toInt(), month, day.toInt()) }.getOrNull()
    }
    val short = long ?: Regex("""^(\d{1,2})\.(\d{1,2})\.(\d{1,4})""").find(text)?.let { match ->
        val (month, day, year) = match.destructured
        runCatching { LocalDate(year.toInt(), month.toInt(), day.toInt()) }.getOrNull()
    }
    return short?.takeIf { it.year in 2000..2200 }
}

/** When a title was added to a portal, in epoch seconds. */
internal fun catalogTimestamp(value: String): Long? {
    value.toLongOrNull()?.takeIf { it > 0 }?.let {
        return if (it >= 100_000_000_000L) it / 1000 else it
    }
    return runCatching { Instant.parse(value).epochSeconds }.getOrNull()
        ?: runCatching { LocalDateTime.parse(value.replace(' ', 'T')).toInstant(UtcOffset.ZERO).epochSeconds }.getOrNull()
        ?: runCatching { LocalDate.parse(value).atStartOfDayIn(TimeZone.UTC).epochSeconds }.getOrNull()
}

/** The current year in the device's time zone (java.time.Year.now() on Android before). */
fun currentYear(): Int = kotlin.time.Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).year

/** "20:15": a guide time in the device's time zone. */
fun guideTime(seconds: Long): String = formatLocalTime(seconds, "HH:mm")

/** How far back the guide keeps shows: one day (plus [hours] ahead, e.g. 24 + 24 = 48 hours). */
const val GUIDE_PAST_SECONDS = 24 * 3_600L

/** "12:34" or "1:02:03": a playback position. */
fun playbackTime(positionMs: Long): String {
    val seconds = positionMs / 1_000
    val minutes = seconds / 60
    val remainder = (seconds % 60).toString().padStart(2, '0')
    return if (minutes < 60) "$minutes:$remainder"
    else "${minutes / 60}:${(minutes % 60).toString().padStart(2, '0')}:$remainder"
}
