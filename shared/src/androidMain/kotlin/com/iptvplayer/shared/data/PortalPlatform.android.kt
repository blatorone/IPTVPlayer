package com.iptvplayer.shared.data

import android.util.JsonReader
import android.util.JsonToken
import java.io.ByteArrayOutputStream
import java.io.FilterInputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import kotlinx.coroutines.ensureActive

// Android: the classes the app has always used for portals (moved here unchanged from StalkerPortal.kt).

actual class PortalUri(private val uri: URI) {
    actual val scheme: String? get() = uri.scheme
    actual val host: String? get() = uri.host
    actual val port: Int get() = uri.port
    actual val authority: String? get() = uri.authority
    actual val userInfo: String? get() = uri.userInfo
    actual val query: String? get() = uri.query
    actual val fragment: String? get() = uri.fragment
    actual val path: String? get() = uri.path

    actual fun resolve(reference: String): PortalUri = PortalUri(uri.resolve(reference))
    actual fun toASCIIString(): String = uri.toASCIIString()
    override fun toString(): String = uri.toString()
    override fun equals(other: Any?): Boolean = other is PortalUri && other.uri == uri
    override fun hashCode(): Int = uri.hashCode()
}

actual fun portalUriOrNull(text: String): PortalUri? =
    try { PortalUri(URI(text)) } catch (_: java.net.URISyntaxException) { null }

actual fun portalUriOf(scheme: String?, authority: String?, path: String?): PortalUri =
    PortalUri(URI(scheme, authority, path, null, null))

private fun portalConnection(url: String, mac: String, token: String?): HttpURLConnection =
    (URI(url).toURL().openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        connectTimeout = 8_000
        readTimeout = 8_000
        setRequestProperty("Cookie", "mac=$mac")
        UserAgents.forUrl(url)?.let { setRequestProperty("User-Agent", it) }
        if (token != null) setRequestProperty("Authorization", "Bearer $token")
    }

actual suspend fun portalHttpRequest(url: String, mac: String, token: String?): PortalHttpAnswer {
    val connection = portalConnection(url, mac, token)
    try {
        val status = answerStatus(connection)
        if (status != 200) return PortalHttpAnswer(status, connection.getHeaderField("Location"), null)
        val body = connection.inputStream.use { input ->
            val buffer = ByteArray(8192)
            val output = ByteArrayOutputStream()
            while (true) {
                val count = input.read(buffer)
                if (count == -1) break
                check(output.size() + count <= 8 * 1024 * 1024)
                output.write(buffer, 0, count)
            }
            output.toString("UTF-8")
        }
        return PortalHttpAnswer(status, null, body)
    } finally {
        connection.disconnect()
    }
}

actual suspend fun portalChannelStream(url: String, mac: String, token: String, onRow: suspend (JSONObject) -> Unit) {
    val connection = portalConnection(url, mac, token)
    try {
        val status = answerStatus(connection)
        if (status != 200) throw PortalRequestException(status)
        JsonReader(LimitedCatalogueStream(connection.inputStream).reader(Charsets.UTF_8)).use {
            readChannelContainer(it, onRow, depth = 0)
            check(it.peek() == JsonToken.END_DOCUMENT)
        }
    } finally {
        connection.disconnect()
    }
}

private suspend fun readChannelContainer(reader: JsonReader, onRow: suspend (JSONObject) -> Unit, depth: Int) {
    check(depth < 6)
    when (reader.peek()) {
        JsonToken.BEGIN_ARRAY -> {
            reader.beginArray()
            while (reader.hasNext()) {
                kotlin.coroutines.coroutineContext.ensureActive()
                if (reader.peek() == JsonToken.BEGIN_OBJECT) onRow(readChannelFields(reader)) else reader.skipValue()
            }
            reader.endArray()
        }
        JsonToken.BEGIN_OBJECT -> {
            reader.beginObject()
            while (reader.hasNext()) {
                kotlin.coroutines.coroutineContext.ensureActive()
                val name = reader.nextName()
                when {
                    name == "js" || name == "data" -> readChannelContainer(reader, onRow, depth + 1)
                    name.toLongOrNull() != null && reader.peek() == JsonToken.BEGIN_OBJECT -> onRow(readChannelFields(reader))
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }
        else -> reader.skipValue()
    }
}

private fun readChannelFields(reader: JsonReader): JSONObject {
    val fields = JSONObject()
    reader.beginObject()
    while (reader.hasNext()) {
        val name = reader.nextName()
        when {
            name in channelTextFields && reader.peek() in setOf(JsonToken.STRING, JsonToken.NUMBER) ->
                fields.put(name, reader.nextString())
            name == "cmds" && reader.peek() == JsonToken.BEGIN_ARRAY -> {
                reader.beginArray()
                if (reader.hasNext() && reader.peek() == JsonToken.BEGIN_OBJECT) {
                    fields.put("cmds", JSONArray().put(readCommandFields(reader)))
                }
                while (reader.hasNext()) reader.skipValue()
                reader.endArray()
            }
            name == "cmds" && reader.peek() == JsonToken.BEGIN_OBJECT -> fields.put("cmds", readCommandFields(reader))
            else -> reader.skipValue()
        }
    }
    reader.endObject()
    return fields
}

private fun readCommandFields(reader: JsonReader): JSONObject {
    val fields = JSONObject()
    reader.beginObject()
    while (reader.hasNext()) {
        val name = reader.nextName()
        if (name == "cmd" && reader.peek() == JsonToken.STRING) fields.put(name, reader.nextString()) else reader.skipValue()
    }
    reader.endObject()
    return fields
}

private class LimitedCatalogueStream(input: InputStream) : FilterInputStream(input) {
    private var bytesRead = 0L

    override fun read(): Int = super.read().also { if (it >= 0) addBytes(1) }

    override fun read(buffer: ByteArray, offset: Int, length: Int): Int =
        super.read(buffer, offset, length).also { if (it > 0) addBytes(it) }

    private fun addBytes(count: Int) {
        bytesRead += count
        check(bytesRead <= 96L * 1024 * 1024)
    }
}

actual typealias JSONObject = org.json.JSONObject
actual typealias JSONArray = org.json.JSONArray
actual val JSON_NULL: Any get() = org.json.JSONObject.NULL
actual fun currentTimeMillis(): Long = System.currentTimeMillis()
actual fun sha256Hex(bytes: ByteArray): String =
    java.security.MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

actual class WeakRef<T : Any> actual constructor(value: T) {
    private val reference = java.lang.ref.WeakReference(value)
    actual fun get(): T? = reference.get()
}

actual fun <R> synchronizedBlock(lock: Any, block: () -> R): R = synchronized(lock, block)

actual fun isoCountryCodes(): Set<String> = java.util.Locale.getISOCountries().toSet()

actual fun iso3CountryCode(code: String): String? =
    runCatching { java.util.Locale.Builder().setRegion(code).build().isO3Country }.getOrNull()?.takeIf { it.isNotEmpty() }

actual fun countryDisplayName(code: String, languageTag: String): String =
    java.util.Locale.Builder().setRegion(code).build().getDisplayCountry(java.util.Locale.forLanguageTag(languageTag))

actual fun normalizeDecomposed(text: String): String = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFD)

actual fun formatLocalTime(epochSeconds: Long, pattern: String): String =
    java.time.format.DateTimeFormatter.ofPattern(pattern).withZone(java.time.ZoneId.systemDefault())
        .format(java.time.Instant.ofEpochSecond(epochSeconds))

actual suspend fun sourceText(url: String): String = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
    if (url.startsWith("file://")) return@withContext java.io.File(java.net.URI(url)).readText()
    var target = url
    repeat(6) {
        val connection = (java.net.URL(target).openConnection() as java.net.HttpURLConnection).apply {
            instanceFollowRedirects = false
            connectTimeout = 15_000
            readTimeout = 60_000
            setRequestProperty("User-Agent", UserAgents.forUrl(target) ?: "StreamWatch")
        }
        try {
            val status = connection.responseCode
            // Redirects also between http and https (HttpURLConnection does not follow those itself).
            if (status in 300..399) {
                target = java.net.URL(java.net.URL(target), connection.getHeaderField("Location") ?: throw PortalRequestException(status)).toString()
                return@repeat
            }
            if (status != 200) throw PortalRequestException(status)
            return@withContext connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(64 * 1024)
                while (true) {
                    val count = input.read(buffer)
                    if (count == -1) break
                    check(output.size() + count <= 96 * 1024 * 1024)
                    output.write(buffer, 0, count)
                }
                output.toString("UTF-8")
            }
        } finally {
            connection.disconnect()
        }
    }
    throw PortalRequestException(310)
}

/**
 * The status of a portal answer. No answer at all (no connection, the name not found, nothing within the
 * timeout) means the server is not reachable: the caller then gives up on the source at once instead of
 * trying other addresses and loading ways, each with its own timeout.
 */
private fun answerStatus(connection: HttpURLConnection): Int = try {
    connection.responseCode
} catch (error: java.io.IOException) {
    throw PortalUnreachableException(error)
}
