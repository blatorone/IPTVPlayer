@file:OptIn(kotlinx.cinterop.ExperimentalForeignApi::class, kotlinx.cinterop.BetaInteropApi::class)

package com.iptvplayer.shared.data

import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.cinterop.ObjCSignatureOverride
import kotlinx.cinterop.readBytes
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
