package com.iptvplayer.app

import com.iptvplayer.shared.data.*

import com.iptvplayer.shared.ui.*

import androidx.core.content.edit
import android.content.Context
import androidx.media3.common.C
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ln
import kotlin.math.sqrt

/*
 * "Fließender Portalwechsel" (experimental, off by default). Stage 1 measures: the loudness of the
 * played sound is kept (10 values per second, last 60 s). After a switch to another portal, the
 * sound before and after the switch is compared to find by how many seconds the portals are apart.
 * The result goes to the diagnostic report; stage 2 will use it to join both streams at the same spot.
 */

private const val SMOOTH_SWITCH = "smooth_switch_enabled"
private const val SMOOTH_SWITCH_ALWAYS = "smooth_switch_always"
private const val STEP_MS = 100L
private const val HISTORY = 900

internal fun smoothSwitchEnabled(context: Context): Boolean =
    context.getSharedPreferences("catalog_visibility", Context.MODE_PRIVATE).getBoolean(SMOOTH_SWITCH, false)

internal fun setSmoothSwitchEnabled(context: Context, enabled: Boolean) {
    context.getSharedPreferences("catalog_visibility", Context.MODE_PRIVATE).edit { putBoolean(SMOOTH_SWITCH, enabled) }
    SmoothSwitch.enabled = enabled
}

/** The second portal runs along all the time (double data), not only while the stream has trouble. */
internal fun smoothSwitchAlways(context: Context): Boolean =
    context.getSharedPreferences("catalog_visibility", Context.MODE_PRIVATE).getBoolean(SMOOTH_SWITCH_ALWAYS, false)

internal fun setSmoothSwitchAlways(context: Context, always: Boolean) {
    context.getSharedPreferences("catalog_visibility", Context.MODE_PRIVATE).edit { putBoolean(SMOOTH_SWITCH_ALWAYS, always) }
    SmoothSwitch.always = always
}

/** Weak devices (little memory) get a hint; the option stays selectable at one's own risk. */
internal fun weakDevice(context: Context): Boolean {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? android.app.ActivityManager ?: return false
    val memory = android.app.ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
    return manager.isLowRamDevice || memory.totalMem < 2_500L * 1024 * 1024
}

internal object SmoothSwitch {
    @Volatile var enabled = false
    /** The second portal runs along all the time; otherwise only from the first sign of trouble. */
    @Volatile var always = false

    // Paused per channel after repeated misses, until the time ran out or the app starts again:
    // another channel may run better, so it keeps the smart switch.
    private val pausedUntil = HashMap<String, Long>()
    private val misses = HashMap<String, ArrayDeque<Long>>()

    /** On for [channel] and not paused there: the stand-in and the exact switch are used. */
    fun activeFor(channel: String?, now: Long = timeshiftNow()): Boolean = enabled && !pausedFor(channel, now)

    fun pausedFor(channel: String?, now: Long = timeshiftNow()): Boolean = synchronized(pausedUntil) {
        enabled && channel != null && (pausedUntil[channel] ?: Long.MIN_VALUE) > now
    }

    /** How many channels are paused right now, and until when the last pause runs (timeshiftNow). */
    fun pauses(now: Long = timeshiftNow()): Pair<Int, Long>? = synchronized(pausedUntil) {
        val running = pausedUntil.values.filter { it > now }
        if (running.isEmpty()) null else running.size to running.max()
    }

    /**
     * One switch on [channel] with the smart switch on; [missed]: it could not continue at the right
     * spot (no stand-in ready or no distance known). After [MISSES_TO_PAUSE] misses within
     * [MISS_WINDOW_MS] it pauses on this channel for [PAUSE_MS]. Returns true when it paused now.
     */
    fun noteSwitch(channel: String?, missed: Boolean, now: Long = timeshiftNow()): Boolean = synchronized(pausedUntil) {
        if (channel == null) return false
        val list = misses.getOrPut(channel) { ArrayDeque() }
        if (!missed) {
            list.clear()
            return false
        }
        list.addLast(now)
        while (list.isNotEmpty() && now - list.first() > MISS_WINDOW_MS) list.removeFirst()
        if (list.size < MISSES_TO_PAUSE) return false
        list.clear()
        pausedUntil[channel] = now + PAUSE_MS
        true
    }

    /** Ends all pauses (tests; a new app start does the same). */
    fun resume() = synchronized(pausedUntil) {
        pausedUntil.clear()
        misses.clear()
    }
    private val times = LongArray(HISTORY)
    private val values = DoubleArray(HISTORY)
    private var count = 0
    private var next = 0
    private var bucketStart = Long.MIN_VALUE
    private var sum = 0.0
    private var samples = 0
    /** Moment of the last portal switch, while its measurement is pending. */
    @Volatile var switchedAt = Long.MIN_VALUE
        private set

    /** Played sound from the player's audio sink (playback thread). */
    fun accept(buffer: ByteBuffer, encoding: Int, channels: Int) {
        if (!enabled || channels <= 0) return
        val now = timeshiftNow()
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else if (encoding == C.ENCODING_PCM_16BIT) 2 else return
        val data = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val start = data.position()
        val step = bytesPerSample * channels * 8 // every 8th frame is enough for loudness
        var index = start
        synchronized(this) {
            if (bucketStart == Long.MIN_VALUE) bucketStart = now
            while (index + bytesPerSample <= data.limit()) {
                val sample = if (bytesPerSample == 4) data.getFloat(index).toDouble() else data.getShort(index) / 32_768.0
                sum += sample * sample
                samples++
                index += step
            }
            if (now - bucketStart >= STEP_MS && samples > 0) {
                times[next] = bucketStart
                values[next] = ln(1e-6 + sqrt(sum / samples))
                next = (next + 1) % HISTORY
                if (count < HISTORY) count++
                bucketStart = now
                sum = 0.0
                samples = 0
            }
        }
    }

    // Picture brightness, 5 values per second, last 60 s: used when the sound is not available
    // to the app (Dolby passed through to the TV or receiver).
    private val videoTimes = LongArray(300)
    private val videoValues = DoubleArray(300)
    private var videoCount = 0
    private var videoNext = 0

    fun acceptVideo(brightness: Double) {
        if (!enabled) return
        synchronized(this) {
            videoTimes[videoNext] = timeshiftNow()
            videoValues[videoNext] = brightness
            videoNext = (videoNext + 1) % videoTimes.size
            if (videoCount < videoTimes.size) videoCount++
        }
    }

    private fun videoRange(from: Long, to: Long): List<Double> = synchronized(this) {
        (0 until videoCount).map { (videoNext - videoCount + it + videoTimes.size) % videoTimes.size }
            .filter { videoTimes[it] in from until to }.map { videoValues[it] }
    }

    private var lagStore: android.content.SharedPreferences? = null
    private var switchFrom: String? = null
    private var switchChannel: String? = null
    private var switchTo: String? = null
    private var holdMs = 0L
    @Volatile private var playingAt = Long.MIN_VALUE
    /** Media id of the stream whose switch is waiting (holding the last picture). */
    @Volatile var holding: String? = null

    fun init(context: Context) {
        lagStore = context.getSharedPreferences(LAG_FILE, Context.MODE_PRIVATE)
    }

    // The same two portals lie differently far apart from channel to channel (seen: 0 to 17 s),
    // so the distance is kept per channel and portal pair, in one direction (a < b).
    private fun lagKey(channel: String, from: String, to: String) =
        if (from < to) "$channel|$from>$to" else "$channel|$to>$from"

    private fun storedLag(channel: String, from: String, to: String): LagRecord? {
        val raw = lagStore?.getString(lagKey(channel, from, to), null) ?: return null
        val record = LagRecord.parse(raw) ?: return null
        return if (from < to) record else record.copy(lagMs = -record.lagMs)
    }

    /**
     * How far [to] runs behind [from] on [channel] (ms, negative: ahead); only once two
     * measurements agreed, null before.
     */
    fun knownLag(channel: String, from: String, to: String): Long? =
        storedLag(channel, from, to)?.takeIf { it.confirmed }?.lagMs

    private fun rememberLag(channel: String, from: String, to: String, lagMs: Long) {
        val store = lagStore ?: return
        val next = nextLagRecord(storedLag(channel, from, to), lagMs)
        val stored = if (from < to) next else next.copy(lagMs = -next.lagMs)
        store.edit { putString(lagKey(channel, from, to), stored.format()) }
    }

    /** A switch from portal [from] to [to] on [channel]; the new stream starts after [waitMs]. */
    fun markSwitch(from: String?, to: String?, waitMs: Long, channel: String?) {
        if (!enabled) return
        switchChannel = channel
        switchFrom = from
        switchTo = to
        holdMs = waitMs
        playingAt = Long.MIN_VALUE
        sourceAt = Long.MIN_VALUE
        switchedAt = timeshiftNow()
    }

    /** The new stream plays: used to know how long its start took. */
    fun markPlaying() {
        if (switchedAt != Long.MIN_VALUE && playingAt == Long.MIN_VALUE) playingAt = timeshiftNow()
    }

    /** Moment (timeshiftNow) at which the new portal sent what is played first; default: when it was opened. */
    @Volatile private var sourceAt = Long.MIN_VALUE

    fun markSource(time: Long) {
        sourceAt = time
    }

    // ---- Stand-in: the next portal, recorded and listened to in the background ----

    internal class Standby(
        val variant: Any,
        val sourceId: String,
        val recorder: TimeshiftRecorder,
        val listener: StandbyListener?
    )

    @Volatile var standby: Standby? = null
        private set
    /** Where the stand-in starts in its recording at the coming switch (timeshiftNow). */
    @Volatile var standbyTarget: Long? = null
    /** The stand-in whose link is being fetched (the check runs every 250 ms). */
    @Volatile var standbyPending: Any? = null
    /** Last sign of trouble of the running stream (timeshiftNow). */
    @Volatile var troubleAt = Long.MIN_VALUE / 2 // half: "now - troubleAt" must not overflow
        private set
    /** Until when the running stream was still fine in the current spell of trouble. */
    @Volatile private var cleanUntil = Long.MAX_VALUE

    /**
     * A sign of trouble; the running stream was last fine at [cleanFrom] (a loop: where the
     * repeat began). Its sound after that is not used to measure the distance.
     */
    fun markTrouble(cleanFrom: Long, now: Long = timeshiftNow()) {
        cleanUntil = if (now - troubleAt > TROUBLE_SPELL_MS) cleanFrom else minOf(cleanUntil, cleanFrom)
        troubleAt = now
    }

    /** The running stream had trouble within the last [ms]. */
    fun troubledWithin(ms: Long): Boolean = timeshiftNow() - troubleAt <= ms
    private var standbyCount = 0

    /** Distance to the stand-in measured while both run (ms, positive: the stand-in is ahead). */
    @Volatile var liveLagMs: Long? = null
        private set
    @Volatile private var liveLagAt = Long.MIN_VALUE
    @Volatile private var liveLagSource: String? = null
    private var pendingLag: Long? = null

    /**
     * Starts recording the stand-in [variant] (another portal, so another account) and listening
     * to it. It runs as long as the channel plays, so the switch knows the distance beforehand.
     * Main thread (the listening player lives there).
     */
    fun startStandby(context: Context, variant: Any, sourceId: String, url: String) {
        if (!enabled || standby?.variant === variant) return
        stopStandby()
        val directory = java.io.File(context.cacheDir, "standby-${System.currentTimeMillis()}-${standbyCount++}")
        val recorder = TimeshiftRecorder(directory, url, STANDBY_WINDOW_MS).also { it.start() }
        val listener = runCatching { StandbyListener(context, recorder) }.getOrNull()
        standby = Standby(variant, sourceId, recorder, listener)
    }

    fun stopStandby() {
        standby?.let {
            it.listener?.release()
            it.recorder.stop()
        }
        standby = null
        forgetLiveLag()
    }

    fun forgetLiveLag() {
        liveLagMs = null
        liveLagSource = null
        pendingLag = null
    }

    /** The recording of [variant] when it ran in the background (it then belongs to the caller). */
    fun takeStandby(variant: Any): TimeshiftRecorder? {
        val current = standby ?: return null
        if (current.variant !== variant || !current.recorder.healthy) {
            stopStandby()
            return null
        }
        current.listener?.release()
        standby = null
        forgetLiveLag()
        return current.recorder
    }

    /** The stand-in repeats itself as well (or its listening failed): it is no help. */
    val standbyUseless: Boolean
        get() = standby?.listener?.jumpedBack == true

    /** The sound of the running stream and of the stand-in, for [liveLag] (off the main thread). */
    fun lagInputs(): Pair<List<Pair<Long, Double>>, List<Pair<Long, Double>>>? {
        val current = standby ?: return null
        val listener = current.listener ?: return null
        val now = timeshiftNow()
        // Only the sound from before the trouble: a loop or a frozen picture would match wrongly.
        val end = if (now - troubleAt > TROUBLE_SPELL_MS) now + 1 else minOf(cleanUntil, now + 1)
        return range(now - 75_000, end) to listener.history()
    }

    /**
     * A new measurement of the distance to the stand-in; two in a row that agree make it count.
     * Returns the distance once it counts.
     */
    fun offerLiveLag(sourceId: String, lagMs: Long?, score: Double): Long? {
        if (lagMs == null || score < LIVE_LAG_SCORE) {
            pendingLag = null
            return liveLagMs?.takeIf { timeshiftNow() - liveLagAt < LIVE_LAG_KEEP_MS }
        }
        val previous = pendingLag
        pendingLag = lagMs
        if (previous != null && kotlin.math.abs(previous - lagMs) <= LIVE_LAG_AGREE_MS) {
            liveLagMs = lagMs
            liveLagAt = timeshiftNow()
            liveLagSource = sourceId
        }
        return liveLagMs
    }

    /** The distance to the stand-in from [sourceId], while it is fresh. */
    fun freshLiveLag(sourceId: String?): Long? =
        liveLagMs?.takeIf { sourceId != null && sourceId == liveLagSource && timeshiftNow() - liveLagAt < LIVE_LAG_KEEP_MS }

    private fun range(from: Long, to: Long): List<Pair<Long, Double>> = synchronized(this) {
        (0 until count).map { (next - count + it + HISTORY) % HISTORY }
            .map { times[it] to values[it] }.filter { it.first in from until to }
    }

    /**
     * Compares the sound before the switch with the first seconds after it. Returns the shift in
     * ms (positive: the new portal is behind and repeats what was already played) and how well it
     * matched (0..1), or null when there is not enough sound.
     */
    fun measure(): Measurement? {
        val at = switchedAt.takeIf { it != Long.MIN_VALUE } ?: return null
        switchedAt = Long.MIN_VALUE
        val wait = holdMs
        val probeStart = at + wait + 1_000
        val before = range(at - 45_000, at).map { it.second }
        val after = range(probeStart, probeStart + 12_000).map { it.second }
        val measured = bestLag(before, after)?.let { (steps, score) -> Measurement("audio", steps * STEP_MS, score) }
            ?: run {
                // No sound to compare (e.g. Dolby passthrough): the picture brightness instead.
                val videoBefore = videoRange(at - 45_000, at)
                val videoAfter = videoRange(probeStart, probeStart + 12_000)
                bestLag(videoBefore, videoAfter, minOverlap = 20)?.let { (steps, score) -> Measurement("video", steps * 200L, score) }
            } ?: return null
        // The measured shift is between what was heard before and after the switch. How far the
        // portals themselves are apart: the first sound compared (at p0) was sent by the new portal
        // at sourceAt + (p0 - playing start); the same sound was heard measured.lagMs before the switch.
        val playing = playingAt.takeIf { it != Long.MIN_VALUE } ?: (at + wait)
        val p0 = maxOf(probeStart, playing)
        val source = sourceAt.takeIf { it != Long.MIN_VALUE } ?: (at + wait)
        val portalLag = measured.lagMs + source + (p0 - playing) - at
        val from = switchFrom
        val to = switchTo
        val reliable = measured.score >= if (measured.source == "audio") 0.6 else 0.7
        val channel = switchChannel
        val savable = reliable && channel != null && from != null && to != null && from != to
        if (savable) rememberLag(channel, from, to, portalLag)
        return measured.copy(portalLagMs = portalLag, saved = savable)
    }
}

/** Time the new stream is held back so it continues where the old one stopped (null: switch at once). */
internal fun smoothHoldMs(knownLagMs: Long?, staleMs: Long): Long? =
    knownLagMs?.minus(staleMs)?.takeIf { it >= 300L }?.coerceAtMost(MAX_HOLD_MS)

/** The longest frozen picture at a switch: a longer one felt like a hang (seen: 9 s). */
internal const val MAX_HOLD_MS = 3_000L

/** A learned distance; [confirmed] once two measurements agreed within [LAG_AGREE_MS]. */
internal data class LagRecord(val lagMs: Long, val confirmed: Boolean) {
    fun format() = "$lagMs;${if (confirmed) 1 else 0}"

    companion object {
        fun parse(raw: String): LagRecord? {
            val parts = raw.split(';')
            val lag = parts.getOrNull(0)?.toLongOrNull() ?: return null
            return LagRecord(lag, parts.getOrNull(1) == "1")
        }
    }
}

internal const val LAG_AGREE_MS = 2_000L

/** Two measurements close together confirm the distance; one far off starts over. */
internal fun nextLagRecord(previous: LagRecord?, measuredMs: Long): LagRecord =
    if (previous != null && kotlin.math.abs(previous.lagMs - measuredMs) <= LAG_AGREE_MS) {
        LagRecord((previous.lagMs + measuredMs) / 2, true)
    } else LagRecord(measuredMs, false)

private const val LAG_FILE = "smooth_switch_lags"
private const val STANDBY_WINDOW_MS = 90_000L
/** A distance measured while both run counts from this match on, and stays valid this long. */
private const val LIVE_LAG_SCORE = 0.75
/** Signs of trouble less than this apart belong to one spell. */
private const val TROUBLE_SPELL_MS = 30_000L
/** Three misses of the smooth switch within 15 minutes pause it for 6 hours (or until the app restarts). */
internal const val MISSES_TO_PAUSE = 3
internal const val MISS_WINDOW_MS = 15 * 60_000L
internal const val PAUSE_MS = 6 * 60 * 60_000L
private const val LIVE_LAG_KEEP_MS = 60_000L
private const val LIVE_LAG_AGREE_MS = 400L

/**
 * Where to start the stand-in's recording so it goes on with what was seen last: the old stream
 * was last seen [staleMs] before [switchAt]; the new portal sends the same [lagMs] later (ms,
 * timeshiftNow). Unknown distance: taken as none.
 */
internal fun standbyStart(switchAt: Long, staleMs: Long, lagMs: Long?): Long = switchAt - staleMs + (lagMs ?: 0L)

internal data class Measurement(
    val source: String,
    val lagMs: Long,
    val score: Double,
    val portalLagMs: Long = lagMs,
    val saved: Boolean = false
)


/**
 * Finds where [probe] fits best into [history] (both 10 values per second), by normalised
 * correlation. Returns how many steps before the end of the history the probe starts, and the score.
 */
internal fun bestLag(history: List<Double>, probe: List<Double>, minOverlap: Int = 30): Pair<Int, Double>? {
    // The new portal may be only a few seconds behind: then only the start of the probe overlaps
    // the end of the history. At least minOverlap values (3 s of sound, 4 s of picture) must overlap.
    if (probe.size < minOverlap || history.size < minOverlap) return null
    fun normalise(values: List<Double>): DoubleArray {
        val mean = values.average()
        val deviation = sqrt(values.sumOf { (it - mean) * (it - mean) } / values.size).takeIf { it > 1e-9 } ?: return DoubleArray(0)
        return DoubleArray(values.size) { (values[it] - mean) / deviation }
    }
    var best = -2.0
    var bestWeighted = -2.0
    var bestStart = -1
    for (start in 0..history.size - minOverlap) {
        val overlap = minOf(probe.size, history.size - start)
        val a = normalise(history.subList(start, start + overlap)).takeIf { it.isNotEmpty() } ?: continue
        val b = normalise(probe.subList(0, overlap)).takeIf { it.isNotEmpty() } ?: continue
        var score = 0.0
        for (i in 0 until overlap) score += a[i] * b[i]
        score /= overlap
        // Short overlaps match by chance more easily: they count a little less.
        val weighted = score * sqrt(overlap.toDouble() / probe.size)
        if (weighted > bestWeighted) { bestWeighted = weighted; best = score; bestStart = start }
    }
    if (bestStart < 0) return null
    return (history.size - bestStart) to best
}

/**
 * Brightness of the current picture from a tiny 32 x 18 copy of [surface] (scaled on the GPU),
 * or null when the copy failed (e.g. protected video). Called on the main thread.
 */
internal suspend fun pictureBrightness(surface: android.view.SurfaceView): Double? {
    if (!surface.holder.surface.isValid) return null
    val bitmap = androidx.core.graphics.createBitmap(32, 18)
    return try {
        val ok = kotlinx.coroutines.suspendCancellableCoroutine { continuation ->
            android.view.PixelCopy.request(surface, bitmap, { result ->
                if (continuation.isActive) continuation.resumeWith(Result.success(result == android.view.PixelCopy.SUCCESS))
            }, android.os.Handler(android.os.Looper.getMainLooper()))
        }
        if (!ok) null else {
            val pixels = IntArray(32 * 18).also { bitmap.getPixels(it, 0, 32, 0, 0, 32, 18) }
            pixels.sumOf { (0.299 * (it shr 16 and 0xFF) + 0.587 * (it shr 8 and 0xFF) + 0.114 * (it and 0xFF)) } / pixels.size
        }
    } catch (error: kotlinx.coroutines.CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    } finally {
        bitmap.recycle()
    }
}
