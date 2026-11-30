package com.iptvplayer.shared.data

// The few building blocks the portal code needs from the platform. Android keeps exactly the
// classes it used before (java.net.URI, HttpURLConnection, org.json, android.util.JsonReader);
// iOS has its own versions (NSURL, NSURLSession, its own JSON reader).

/** A web address (java.net.URI on Android). */
expect class PortalUri {
    val scheme: String?
    val host: String?
    /** -1 when the address has no port. */
    val port: Int
    val authority: String?
    val userInfo: String?
    val query: String?
    val fragment: String?
    val path: String?

    /** Resolves [reference] against this address; throws IllegalArgumentException for an invalid one. */
    fun resolve(reference: String): PortalUri
    fun toASCIIString(): String
}

/** The address of [text], or null when it is not a valid address. */
expect fun portalUriOrNull(text: String): PortalUri?

/** An address made of its parts (like java.net.URI(scheme, authority, path, null, null)). */
expect fun portalUriOf(scheme: String?, authority: String?, path: String?): PortalUri

/** Answer of one portal request: status, the redirect target and the body (only for status 200). */
class PortalHttpAnswer(val status: Int, val location: String?, val body: String?)

/**
 * One portal request as the Android app always made it: no redirects followed, 8 s connect and read
 * timeout, the MAC as cookie, the token as bearer; the body (at most 8 MB, UTF-8) is read only for 200.
 */
expect suspend fun portalHttpRequest(url: String, mac: String, token: String?): PortalHttpAnswer

/**
 * get_all_channels read piece by piece (large lists on small devices): every channel row is handed
 * over as a JSON object with the fields the channel parser needs. Throws PortalRequestException
 * for a status other than 200.
 */
expect suspend fun portalChannelStream(url: String, mac: String, token: String, onRow: suspend (JSONObject) -> Unit)

/** JSON object (org.json.JSONObject on Android). */
expect class JSONObject {
    constructor()
    constructor(text: String)
    constructor(copyFrom: Map<*, *>)
    fun getString(name: String): String
    fun getJSONArray(name: String): JSONArray
    fun opt(name: String): Any?
    fun optString(name: String): String
    fun optInt(name: String, fallback: Int): Int
    fun optBoolean(name: String): Boolean
    fun optDouble(name: String): Double
    fun optJSONObject(name: String): JSONObject?
    fun optJSONArray(name: String): JSONArray?
    fun has(name: String): Boolean
    fun get(name: String): Any
    fun keys(): Iterator<String>
    fun length(): Int
    fun put(name: String, value: Any?): JSONObject
}

/** JSON array (org.json.JSONArray on Android). */
expect class JSONArray {
    constructor()
    constructor(copyFrom: Collection<*>)
    fun getString(index: Int): String
    fun length(): Int
    fun optJSONObject(index: Int): JSONObject?
    fun optString(index: Int): String
    fun put(value: Any?): JSONArray
}

/** The JSON null value (JSONObject.NULL on Android). */
expect val JSON_NULL: Any

/** SHA-256 of [bytes] as lower-case hex (MessageDigest on Android, CommonCrypto on iOS). */
expect fun sha256Hex(bytes: ByteArray): String

/** Milliseconds since 1970 (System.currentTimeMillis on Android). */
expect fun currentTimeMillis(): Long

/** Form encoding of a query value, exactly like java.net.URLEncoder.encode(value, "UTF-8"). */
fun formEncode(value: String): String = buildString {
    for (byte in value.encodeToByteArray()) {
        val c = byte.toInt() and 0xFF
        when {
            c in 'a'.code..'z'.code || c in 'A'.code..'Z'.code || c in '0'.code..'9'.code ||
                c == '.'.code || c == '-'.code || c == '*'.code || c == '_'.code -> append(c.toChar())
            c == ' '.code -> append('+')
            else -> {
                append('%')
                append("0123456789ABCDEF"[c shr 4])
                append("0123456789ABCDEF"[c and 15])
            }
        }
    }
}

/** A reference that does not keep [value] alive (java.lang.ref.WeakReference on Android). */
expect class WeakRef<T : Any>(value: T) {
    fun get(): T?
}

/** [block] under the lock of [lock] (synchronized on Android). */
expect fun <R> synchronizedBlock(lock: Any, block: () -> R): R

/** The two-letter ISO country codes the platform knows (java.util.Locale.getISOCountries on Android). */
expect fun isoCountryCodes(): Set<String>

/** The three-letter code of a country, or null. */
expect fun iso3CountryCode(code: String): String?

/** The name of country [code] in language [languageTag] (e.g. "de"); the code itself when unknown. */
expect fun countryDisplayName(code: String, languageTag: String): String

/** Unicode NFD (letters and their accents apart). */
expect fun normalizeDecomposed(text: String): String

/** Like java.util.Map.putIfAbsent: puts [value] only when [key] is missing; returns the old value. */
fun <K, V> MutableMap<K, V>.putIfAbsent(key: K, value: V): V? {
    val old = get(key)
    if (old == null) put(key, value)
    return old
}

/**
 * [epochSeconds] in the device's time zone and language with a date pattern such as "HH:mm",
 * "dd.MM.yyyy" or "EEE.," (java.time.format.DateTimeFormatter on Android, NSDateFormatter on iOS).
 */
expect fun formatLocalTime(epochSeconds: Long, pattern: String): String

/**
 * The text of an M3U list or an Xtream answer: follows redirects, reads large lists (up to 96 MB);
 * "file://" reads a playlist kept on the device. Throws PortalRequestException for another status than 200.
 */
expect suspend fun sourceText(url: String): String
