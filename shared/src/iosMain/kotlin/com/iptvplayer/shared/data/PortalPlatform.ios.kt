@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.iptvplayer.shared.data

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.readBytes
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import kotlinx.coroutines.suspendCancellableCoroutine
import platform.Foundation.NSData
import platform.Foundation.NSDate
import platform.Foundation.NSHTTPURLResponse
import platform.Foundation.NSMutableURLRequest
import platform.Foundation.NSURL
import platform.Foundation.NSURLComponents
import platform.Foundation.NSURLRequest
import platform.Foundation.NSURLSession
import platform.Foundation.NSURLSessionConfiguration
import platform.Foundation.NSURLSessionTask
import platform.Foundation.NSURLSessionTaskDelegateProtocol
import platform.Foundation.NSError
import platform.Foundation.NSURLResponse
import platform.Foundation.dataTaskWithRequest
import platform.Foundation.setValue
import platform.Foundation.timeIntervalSince1970
import platform.Foundation.decomposedStringWithCanonicalMapping
import platform.Foundation.ISOCountryCodes
import platform.Foundation.currentLocale
import platform.Foundation.localTimeZone
import platform.Foundation.dateWithTimeIntervalSince1970
import platform.Foundation.NSLocale
import platform.darwin.NSObject

// iOS: the building blocks of the portal code with Apple's classes; they behave like the Android
// ones (no redirects, 8 s timeouts, 8 MB answers, org.json rules for JSON).

actual class PortalUri(private val url: NSURL) {
    private val parts get() = NSURLComponents.componentsWithURL(url, resolvingAgainstBaseURL = true)
    actual val scheme: String? get() = url.scheme
    actual val host: String? get() = url.host
    actual val port: Int get() = url.port?.intValue ?: -1
    actual val authority: String? get() {
        val host = url.host ?: return null
        val user = url.user?.let { u -> u + (url.password?.let { ":$it" } ?: "") + "@" } ?: ""
        return user + host + (url.port?.let { ":${it.intValue}" } ?: "")
    }
    actual val userInfo: String? get() = url.user?.let { u -> u + (url.password?.let { ":$it" } ?: "") }
    actual val query: String? get() = url.query
    actual val fragment: String? get() = url.fragment
    actual val path: String? get() = parts?.path

    actual fun resolve(reference: String): PortalUri =
        NSURL.URLWithString(reference, relativeToURL = url)?.absoluteURL?.let(::PortalUri)
            ?: throw IllegalArgumentException("Invalid address")

    actual fun toASCIIString(): String = url.absoluteString ?: ""
    override fun toString(): String = url.absoluteString ?: ""
    override fun equals(other: Any?): Boolean = other is PortalUri && other.toString() == toString()
    override fun hashCode(): Int = toString().hashCode()
}

actual fun portalUriOrNull(text: String): PortalUri? = NSURL.URLWithString(text)?.let(::PortalUri)

actual fun portalUriOf(scheme: String?, authority: String?, path: String?): PortalUri {
    val components = NSURLComponents.componentsWithString("$scheme://$authority") ?: throw IllegalArgumentException("Invalid address")
    components.path = path
    return components.URL?.let(::PortalUri) ?: throw IllegalArgumentException("Invalid address")
}

/** Redirects are not followed (create_link answers with the stream in "Location"). */
private class NoRedirects : NSObject(), NSURLSessionTaskDelegateProtocol {
    @ObjCSignatureOverride
    override fun URLSession(
        session: NSURLSession,
        task: NSURLSessionTask,
        willPerformHTTPRedirection: NSHTTPURLResponse,
        newRequest: NSURLRequest,
        completionHandler: (NSURLRequest?) -> Unit
    ) = completionHandler(null)
}

private val portalSession: NSURLSession by lazy {
    NSURLSession.sessionWithConfiguration(NSURLSessionConfiguration.ephemeralSessionConfiguration, NoRedirects(), null)
}

private class PortalIoException(message: String) : Exception(message)

private suspend fun portalFetch(url: String, mac: String, token: String?, limit: Long): Triple<Int, String?, ByteArray?> {
    val address = NSURL.URLWithString(url) ?: throw IllegalArgumentException("Invalid address")
    val request = NSMutableURLRequest.requestWithURL(address).apply {
        setTimeoutInterval(8.0)
        setValue("mac=$mac", forHTTPHeaderField = "Cookie")
        if (token != null) setValue("Bearer $token", forHTTPHeaderField = "Authorization")
    }
    return suspendCancellableCoroutine { continuation ->
        val task = portalSession.dataTaskWithRequest(request) { data: NSData?, response: NSURLResponse?, error: NSError? ->
            val http = response as? NSHTTPURLResponse
            when {
                http != null -> {
                    val status = http.statusCode.toInt()
                    val location = http.allHeaderFields["Location"] as? String
                    val bytes = if (status == 200) data?.let {
                        if (it.length.toLong() > limit) null else it.bytes?.readBytes(it.length.toInt()) ?: ByteArray(0)
                    } else null
                    if (status == 200 && data != null && data.length.toLong() > limit) {
                        continuation.resumeWithException(IllegalStateException("Answer too large"))
                    } else continuation.resume(Triple(status, location, bytes))
                }
                else -> continuation.resumeWithException(PortalIoException(error?.localizedDescription ?: "No answer"))
            }
        }
        continuation.invokeOnCancellation { task.cancel() }
        task.resume()
    }
}

actual suspend fun portalHttpRequest(url: String, mac: String, token: String?): PortalHttpAnswer {
    val (status, location, body) = portalFetch(url, mac, token, 8L * 1024 * 1024)
    return PortalHttpAnswer(status, location, body?.decodeToString())
}

actual suspend fun portalChannelStream(url: String, mac: String, token: String, onRow: suspend (JSONObject) -> Unit) {
    val (status, _, body) = portalFetch(url, mac, token, 96L * 1024 * 1024)
    if (status != 200) throw PortalRequestException(status)
    val root = JsonParser(body?.decodeToString().orEmpty()).document()
    channelContainer(root, onRow, depth = 0)
}

/** Same walk as the Android stream reader: "js"/"data" containers, arrays and numbered keys. */
private suspend fun channelContainer(value: Any?, onRow: suspend (JSONObject) -> Unit, depth: Int) {
    check(depth < 6)
    when (value) {
        is JSONArray -> for (index in 0 until value.length()) {
            (value.items[index] as? JSONObject)?.let { onRow(channelFields(it)) }
        }
        is JSONObject -> for (name in value.keys()) {
            val item = value.opt(name)
            when {
                name == "js" || name == "data" -> channelContainer(item, onRow, depth + 1)
                name.toLongOrNull() != null && item is JSONObject -> onRow(channelFields(item))
            }
        }
    }
}

private fun channelFields(row: JSONObject): JSONObject {
    val fields = JSONObject()
    for (name in row.keys()) {
        val value = row.opt(name)
        when {
            name in channelTextFields && (value is String || value is Number) -> fields.put(name, value.toString())
            name == "cmds" && value is JSONArray -> (value.items.firstOrNull() as? JSONObject)?.let {
                fields.put("cmds", JSONArray().put(commandFields(it)))
            }
            name == "cmds" && value is JSONObject -> fields.put("cmds", commandFields(value))
        }
    }
    return fields
}

private fun commandFields(row: JSONObject): JSONObject =
    JSONObject().also { fields -> (row.opt("cmd") as? String)?.let { fields.put("cmd", it) } }

private object JsonNullValue {
    override fun toString() = "null"
}

actual val JSON_NULL: Any get() = JsonNullValue

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970 * 1000).toLong()

actual fun sha256Hex(bytes: ByteArray): String {
    val digest = UByteArray(platform.CoreCrypto.CC_SHA256_DIGEST_LENGTH)
    kotlinx.cinterop.memScoped {
        val input = bytes.toUByteArray()
        input.usePinned { pinnedInput ->
            digest.usePinned { pinnedDigest ->
                platform.CoreCrypto.CC_SHA256(
                    if (input.isEmpty()) null else pinnedInput.addressOf(0), input.size.toUInt(), pinnedDigest.addressOf(0)
                )
            }
        }
    }
    return digest.joinToString("") { it.toString(16).padStart(2, '0') }
}

class JSONException(message: String) : RuntimeException(message)

/** org.json's text of a value: numbers and booleans as written, the null value as "null". */
private fun jsonText(value: Any?): String = value.toString()

actual class JSONObject {
    internal val values = LinkedHashMap<String, Any?>()

    actual constructor()
    actual constructor(text: String) {
        val parsed = JsonParser(text).document() as? JSONObject ?: throw JSONException("Not a JSON object")
        values.putAll(parsed.values)
    }
    actual constructor(copyFrom: Map<*, *>) {
        for ((key, value) in copyFrom) if (key != null) values[key.toString()] = wrap(value)
    }
    actual fun getString(name: String): String = jsonText(get(name))
    actual fun getJSONArray(name: String): JSONArray = values[name] as? JSONArray ?: throw JSONException("No array for $name")

    actual fun opt(name: String): Any? = values[name]
    actual fun optString(name: String): String = values[name]?.let(::jsonText) ?: ""
    actual fun optInt(name: String, fallback: Int): Int = when (val value = values[name]) {
        is Number -> value.toInt()
        is String -> value.toDoubleOrNull()?.toInt() ?: fallback
        else -> fallback
    }
    actual fun optBoolean(name: String): Boolean = when (val value = values[name]) {
        is Boolean -> value
        is String -> value.equals("true", ignoreCase = true)
        else -> false
    }
    actual fun optDouble(name: String): Double = when (val value = values[name]) {
        is Number -> value.toDouble()
        is String -> value.toDoubleOrNull() ?: Double.NaN
        else -> Double.NaN
    }
    actual fun optJSONObject(name: String): JSONObject? = values[name] as? JSONObject
    actual fun optJSONArray(name: String): JSONArray? = values[name] as? JSONArray
    actual fun has(name: String): Boolean = values.containsKey(name)
    actual fun get(name: String): Any = values[name] ?: throw JSONException("No value for $name")
    actual fun keys(): Iterator<String> = values.keys.toList().iterator()
    actual fun length(): Int = values.size
    actual fun put(name: String, value: Any?): JSONObject {
        if (value == null) values.remove(name) else values[name] = value
        return this
    }
    override fun toString(): String =
        values.entries.joinToString(",", "{", "}") { (key, value) -> quote(key) + ":" + serialize(value) }
}

actual class JSONArray {
    internal val items = ArrayList<Any?>()

    actual constructor()
    actual constructor(copyFrom: Collection<*>) {
        for (value in copyFrom) items.add(wrap(value))
    }
    actual fun getString(index: Int): String = items.getOrNull(index)?.let(::jsonText) ?: throw JSONException("No value at $index")
    actual fun length(): Int = items.size
    actual fun optJSONObject(index: Int): JSONObject? = items.getOrNull(index) as? JSONObject
    actual fun optString(index: Int): String = items.getOrNull(index)?.let(::jsonText) ?: ""
    actual fun put(value: Any?): JSONArray {
        items.add(value)
        return this
    }
    override fun toString(): String = items.joinToString(",", "[", "]") { serialize(it) }
}

private fun quote(text: String): String = buildString {
    append('"')
    for (c in text) when (c) {
        '"' -> append("\\\"")
        '\\' -> append("\\\\")
        '\n' -> append("\\n")
        '\r' -> append("\\r")
        '\t' -> append("\\t")
        else -> if (c < ' ') append("\\u" + c.code.toString(16).padStart(4, '0')) else append(c)
    }
    append('"')
}

private fun serialize(value: Any?): String = when (value) {
    null, JsonNullValue -> "null"
    is String -> quote(value)
    else -> value.toString()
}

/** A small JSON reader with org.json's types: JSONObject, JSONArray, String, Long/Int, Double, Boolean, null. */
private class JsonParser(private val text: String) {
    private var at = 0

    fun document(): Any? {
        val value = value()
        skipSpace()
        if (at != text.length) throw JSONException("Text after the JSON value")
        return value
    }

    private fun skipSpace() {
        while (at < text.length && text[at].isWhitespace()) at++
    }

    private fun value(): Any? {
        skipSpace()
        if (at >= text.length) throw JSONException("Unexpected end")
        return when (val c = text[at]) {
            '{' -> obj()
            '[' -> array()
            '"' -> string()
            't' -> literal("true", true)
            'f' -> literal("false", false)
            'n' -> literal("null", JsonNullValue)
            else -> if (c == '-' || c.isDigit()) number() else throw JSONException("Unexpected $c")
        }
    }

    private fun literal(word: String, value: Any): Any {
        if (!text.startsWith(word, at)) throw JSONException("Expected $word")
        at += word.length
        return value
    }

    private fun obj(): JSONObject {
        val result = JSONObject()
        at++
        skipSpace()
        if (text.getOrNull(at) == '}') { at++; return result }
        while (true) {
            skipSpace()
            if (text.getOrNull(at) != '"') throw JSONException("Expected a name")
            val name = string()
            skipSpace()
            if (text.getOrNull(at) != ':') throw JSONException("Expected :")
            at++
            result.values[name] = value()
            skipSpace()
            when (text.getOrNull(at)) {
                ',' -> at++
                '}' -> { at++; return result }
                else -> throw JSONException("Expected , or }")
            }
        }
    }

    private fun array(): JSONArray {
        val result = JSONArray()
        at++
        skipSpace()
        if (text.getOrNull(at) == ']') { at++; return result }
        while (true) {
            result.items.add(value())
            skipSpace()
            when (text.getOrNull(at)) {
                ',' -> at++
                ']' -> { at++; return result }
                else -> throw JSONException("Expected , or ]")
            }
        }
    }

    private fun string(): String {
        at++
        val out = StringBuilder()
        while (true) {
            if (at >= text.length) throw JSONException("Unterminated string")
            val c = text[at++]
            when (c) {
                '"' -> return out.toString()
                '\\' -> {
                    val e = text.getOrNull(at++) ?: throw JSONException("Bad escape")
                    when (e) {
                        '"', '\\', '/' -> out.append(e)
                        'b' -> out.append('\b')
                        'f' -> out.append('\u000C')
                        'n' -> out.append('\n')
                        'r' -> out.append('\r')
                        't' -> out.append('\t')
                        'u' -> {
                            if (at + 4 > text.length) throw JSONException("Bad escape")
                            out.append(text.substring(at, at + 4).toInt(16).toChar())
                            at += 4
                        }
                        else -> throw JSONException("Bad escape")
                    }
                }
                else -> out.append(c)
            }
        }
    }

    private fun number(): Any {
        val start = at
        if (text[at] == '-') at++
        while (at < text.length && (text[at].isDigit() || text[at] in ".eE+-")) at++
        val literal = text.substring(start, at)
        // Like org.json: without fraction or exponent an Int or Long, otherwise a Double.
        if (literal.none { it in ".eE" }) {
            literal.toLongOrNull()?.let { return if (it in Int.MIN_VALUE..Int.MAX_VALUE) it.toInt() else it }
        }
        return literal.toDoubleOrNull() ?: throw JSONException("Bad number $literal")
    }
}

@OptIn(kotlin.experimental.ExperimentalNativeApi::class)
actual class WeakRef<T : Any> actual constructor(value: T) {
    private val reference = kotlin.native.ref.WeakReference(value)
    actual fun get(): T? = reference.get()
}

/** One lock for all shared blocks on iOS (they are short; the app works mostly on the main thread). */
private val sharedLock = platform.Foundation.NSRecursiveLock()

actual fun <R> synchronizedBlock(lock: Any, block: () -> R): R {
    sharedLock.lock()
    try {
        return block()
    } finally {
        sharedLock.unlock()
    }
}

actual fun isoCountryCodes(): Set<String> = NSLocale.ISOCountryCodes.filterIsInstance<String>().toSet()

/** ISO 3166 alpha-2 to alpha-3 (generated from java.util.Locale, the codes the Android app knows). */
private val iso3Codes = mapOf(
    "AD" to "AND", "AE" to "ARE", "AF" to "AFG", "AG" to "ATG", "AI" to "AIA", "AL" to "ALB", "AM" to "ARM", "AO" 
    to "AGO", "AQ" to "ATA", "AR" to "ARG", "AS" to "ASM", "AT" to "AUT", "AU" to "AUS", "AW" to "ABW", "AX" to 
    "ALA", "AZ" to "AZE", "BA" to "BIH", "BB" to "BRB", "BD" to "BGD", "BE" to "BEL", "BF" to "BFA", "BG" to 
    "BGR", "BH" to "BHR", "BI" to "BDI", "BJ" to "BEN", "BL" to "BLM", "BM" to "BMU", "BN" to "BRN", "BO" to 
    "BOL", "BQ" to "BES", "BR" to "BRA", "BS" to "BHS", "BT" to "BTN", "BV" to "BVT", "BW" to "BWA", "BY" to 
    "BLR", "BZ" to "BLZ", "CA" to "CAN", "CC" to "CCK", "CD" to "COD", "CF" to "CAF", "CG" to "COG", "CH" to 
    "CHE", "CI" to "CIV", "CK" to "COK", "CL" to "CHL", "CM" to "CMR", "CN" to "CHN", "CO" to "COL", "CR" to 
    "CRI", "CU" to "CUB", "CV" to "CPV", "CW" to "CUW", "CX" to "CXR", "CY" to "CYP", "CZ" to "CZE", "DE" to 
    "DEU", "DJ" to "DJI", "DK" to "DNK", "DM" to "DMA", "DO" to "DOM", "DZ" to "DZA", "EC" to "ECU", "EE" to 
    "EST", "EG" to "EGY", "EH" to "ESH", "ER" to "ERI", "ES" to "ESP", "ET" to "ETH", "FI" to "FIN", "FJ" to 
    "FJI", "FK" to "FLK", "FM" to "FSM", "FO" to "FRO", "FR" to "FRA", "GA" to "GAB", "GB" to "GBR", "GD" to 
    "GRD", "GE" to "GEO", "GF" to "GUF", "GG" to "GGY", "GH" to "GHA", "GI" to "GIB", "GL" to "GRL", "GM" to 
    "GMB", "GN" to "GIN", "GP" to "GLP", "GQ" to "GNQ", "GR" to "GRC", "GS" to "SGS", "GT" to "GTM", "GU" to 
    "GUM", "GW" to "GNB", "GY" to "GUY", "HK" to "HKG", "HM" to "HMD", "HN" to "HND", "HR" to "HRV", "HT" to 
    "HTI", "HU" to "HUN", "ID" to "IDN", "IE" to "IRL", "IL" to "ISR", "IM" to "IMN", "IN" to "IND", "IO" to 
    "IOT", "IQ" to "IRQ", "IR" to "IRN", "IS" to "ISL", "IT" to "ITA", "JE" to "JEY", "JM" to "JAM", "JO" to 
    "JOR", "JP" to "JPN", "KE" to "KEN", "KG" to "KGZ", "KH" to "KHM", "KI" to "KIR", "KM" to "COM", "KN" to 
    "KNA", "KP" to "PRK", "KR" to "KOR", "KW" to "KWT", "KY" to "CYM", "KZ" to "KAZ", "LA" to "LAO", "LB" to 
    "LBN", "LC" to "LCA", "LI" to "LIE", "LK" to "LKA", "LR" to "LBR", "LS" to "LSO", "LT" to "LTU", "LU" to 
    "LUX", "LV" to "LVA", "LY" to "LBY", "MA" to "MAR", "MC" to "MCO", "MD" to "MDA", "ME" to "MNE", "MF" to 
    "MAF", "MG" to "MDG", "MH" to "MHL", "MK" to "MKD", "ML" to "MLI", "MM" to "MMR", "MN" to "MNG", "MO" to 
    "MAC", "MP" to "MNP", "MQ" to "MTQ", "MR" to "MRT", "MS" to "MSR", "MT" to "MLT", "MU" to "MUS", "MV" to 
    "MDV", "MW" to "MWI", "MX" to "MEX", "MY" to "MYS", "MZ" to "MOZ", "NA" to "NAM", "NC" to "NCL", "NE" to 
    "NER", "NF" to "NFK", "NG" to "NGA", "NI" to "NIC", "NL" to "NLD", "NO" to "NOR", "NP" to "NPL", "NR" to 
    "NRU", "NU" to "NIU", "NZ" to "NZL", "OM" to "OMN", "PA" to "PAN", "PE" to "PER", "PF" to "PYF", "PG" to 
    "PNG", "PH" to "PHL", "PK" to "PAK", "PL" to "POL", "PM" to "SPM", "PN" to "PCN", "PR" to "PRI", "PS" to 
    "PSE", "PT" to "PRT", "PW" to "PLW", "PY" to "PRY", "QA" to "QAT", "RE" to "REU", "RO" to "ROU", "RS" to 
    "SRB", "RU" to "RUS", "RW" to "RWA", "SA" to "SAU", "SB" to "SLB", "SC" to "SYC", "SD" to "SDN", "SE" to 
    "SWE", "SG" to "SGP", "SH" to "SHN", "SI" to "SVN", "SJ" to "SJM", "SK" to "SVK", "SL" to "SLE", "SM" to 
    "SMR", "SN" to "SEN", "SO" to "SOM", "SR" to "SUR", "SS" to "SSD", "ST" to "STP", "SV" to "SLV", "SX" to 
    "SXM", "SY" to "SYR", "SZ" to "SWZ", "TC" to "TCA", "TD" to "TCD", "TF" to "ATF", "TG" to "TGO", "TH" to 
    "THA", "TJ" to "TJK", "TK" to "TKL", "TL" to "TLS", "TM" to "TKM", "TN" to "TUN", "TO" to "TON", "TR" to 
    "TUR", "TT" to "TTO", "TV" to "TUV", "TW" to "TWN", "TZ" to "TZA", "UA" to "UKR", "UG" to "UGA", "UM" to 
    "UMI", "US" to "USA", "UY" to "URY", "UZ" to "UZB", "VA" to "VAT", "VC" to "VCT", "VE" to "VEN", "VG" to 
    "VGB", "VI" to "VIR", "VN" to "VNM", "VU" to "VUT", "WF" to "WLF", "WS" to "WSM", "YE" to "YEM", "YT" to 
    "MYT", "ZA" to "ZAF", "ZM" to "ZMB", "ZW" to "ZWE"
)

actual fun iso3CountryCode(code: String): String? = iso3Codes[code]

actual fun countryDisplayName(code: String, languageTag: String): String =
    platform.Foundation.NSLocale(localeIdentifier = languageTag).displayNameForKey(platform.Foundation.NSLocaleCountryCode, code) ?: code

@Suppress("CAST_NEVER_SUCCEEDS")
actual fun normalizeDecomposed(text: String): String = (text as platform.Foundation.NSString).decomposedStringWithCanonicalMapping

actual fun formatLocalTime(epochSeconds: Long, pattern: String): String {
    val formatter = platform.Foundation.NSDateFormatter()
    formatter.dateFormat = pattern
    formatter.locale = platform.Foundation.NSLocale.currentLocale
    formatter.timeZone = platform.Foundation.NSTimeZone.localTimeZone
    return formatter.stringFromDate(platform.Foundation.NSDate.dateWithTimeIntervalSince1970(epochSeconds.toDouble()))
}

/** Like org.json: maps and collections inside become JSON objects and arrays. */
private fun wrap(value: Any?): Any? = when (value) {
    null -> JsonNullValue
    is JSONObject, is JSONArray, is String, is Number, is Boolean -> value
    is Map<*, *> -> JSONObject(value)
    is Collection<*> -> JSONArray(value)
    else -> value.toString()
}
// A playlist or an Xtream answer: like a portal request (no cookie needed), following redirects; a
// playlist kept on the device is read from its file.
@OptIn(kotlinx.cinterop.ExperimentalForeignApi::class)
actual suspend fun sourceText(url: String): String {
    if (url.startsWith("file://")) {
        val data = platform.Foundation.NSFileManager.defaultManager.contentsAtPath(url.removePrefix("file://"))
            ?: throw PortalRequestException(404)
        return (data.bytes?.readBytes(data.length.toInt()) ?: ByteArray(0)).decodeToString()
    }
    var target = url
    repeat(6) {
        val (status, location, body) = portalFetch(target, "", null, 96L * 1024 * 1024)
        if (status in 300..399 && location != null) {
            target = if (location.startsWith("http", ignoreCase = true)) location
            else target.substringBefore("://") + "://" + target.substringAfter("://").substringBefore('/') + "/" + location.trimStart('/')
            return@repeat
        }
        if (status != 200 || body == null) throw PortalRequestException(status)
        return body.decodeToString()
    }
    throw PortalRequestException(310)
}
