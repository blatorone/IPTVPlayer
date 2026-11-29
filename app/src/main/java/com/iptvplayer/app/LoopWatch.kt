package com.iptvplayer.app

import androidx.media3.common.C
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ln
import kotlin.math.sqrt

/*
 * Loop detection by content: some portals repeat a stretch of a channel (seen: 12 s to 15 min)
 * while the player position keeps running forward, so the jump-back check never fires. The played
 * sound (loudness, 10 values per second) and, without sound, the picture brightness (5 per second)
 * of the last 150 s are kept; when the last seconds match an earlier stretch twice in a row at the
 * same distance, the channel repeats itself.
 */

private const val AUDIO_STEP_MS = 100L
private const val VIDEO_STEP_MS = 200L
private const val KEEP_MS = 150_000L
/** A repeat shorter than this is a jingle or a cut, not a loop. */
private const val MIN_LOOP_MS = 8_000L
private const val PROBE_MS = 10_000L
private const val MATCH_SCORE = 0.85
/** Two matches this far apart must agree on the distance (ms). */
private const val CONFIRM_TOLERANCE_MS = 400L

internal object LoopWatch {
    /** Set while live playback is watched; the sound and picture are only kept then. */
    @Volatile var active = false

    private val audio = LoudnessHistory((KEEP_MS / AUDIO_STEP_MS).toInt())
    private val video = LoudnessHistory((KEEP_MS / VIDEO_STEP_MS).toInt())
    private var bucketStart = Long.MIN_VALUE
    private var sum = 0.0
    private var samples = 0
    private var lastMatch: Pair<Long, Long>? = null
    @Volatile private var audioAt = 0L

    // The picture is only copied when there is no sound to compare (Dolby passed through).
    val wantsVideo: Boolean get() = active && timeshiftNow() - audioAt > 3_000

    /** Played sound from the player's audio sink (playback thread). */
    fun accept(buffer: ByteBuffer, encoding: Int, channels: Int) {
        if (!active || channels <= 0) return
        val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else if (encoding == C.ENCODING_PCM_16BIT) 2 else return
        val now = timeshiftNow()
        audioAt = now
        val data = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
        val step = bytesPerSample * channels * 8
        var index = data.position()
        synchronized(this) {
            if (bucketStart == Long.MIN_VALUE) bucketStart = now
            while (index + bytesPerSample <= data.limit()) {
                val sample = if (bytesPerSample == 4) data.getFloat(index).toDouble() else data.getShort(index) / 32_768.0
                sum += sample * sample
                samples++
                index += step
            }
            if (now - bucketStart >= AUDIO_STEP_MS && samples > 0) {
                audio.add(ln(1e-6 + sqrt(sum / samples)))
                bucketStart = now
                sum = 0.0
                samples = 0
            }
        }
    }

    /** Picture brightness (main thread, 5 times per second). */
    fun acceptVideo(brightness: Double) {
        if (!active) return
        synchronized(this) { video.add(brightness) }
    }

    /** The last check found a repeat that is not confirmed yet. */
    val suspected: Boolean get() = lastMatch != null
    /** Length of that unconfirmed repeat (ms). */
    val suspectedLagMs: Long? get() = lastMatch?.first

    /** Forgets everything: a new stream, a seek or a pause. */
    fun clear() = synchronized(this) {
        audio.clear()
        video.clear()
        bucketStart = Long.MIN_VALUE
        sum = 0.0
        samples = 0
        lastMatch = null
    }

    /**
     * Checks whether the stream repeats itself (called every few seconds). Returns the length of
     * the repeated stretch in ms once two checks in a row found it at the same distance.
     */
    fun repeating(now: Long = timeshiftNow()): Long? {
        val (values, stepMs, minDeviation) = synchronized(this) {
            if (audio.size * AUDIO_STEP_MS >= 2 * PROBE_MS) Triple(audio.values(), AUDIO_STEP_MS, 0.25)
            else Triple(video.values(), VIDEO_STEP_MS, 2.0)
        }
        val found = findRepeat(values, stepMs, PROBE_MS, MIN_LOOP_MS, MATCH_SCORE, minDeviation)
        val previous = lastMatch
        lastMatch = found?.let { it to now }
        if (found == null || previous == null) return null
        return found.takeIf { kotlin.math.abs(it - previous.first) <= CONFIRM_TOLERANCE_MS && now - previous.second <= 6_000 }
    }

    /**
     * How long ago the repeat of [lagMs] began (ms): from the end back, as long as the sound still
     * matches the sound [lagMs] earlier. The viewer last saw something new at that moment.
     */
    fun repeatStartedAgoMs(lagMs: Long): Long {
        val (values, stepMs) = synchronized(this) {
            if (audio.size * AUDIO_STEP_MS >= 2 * PROBE_MS) audio.values() to AUDIO_STEP_MS
            else video.values() to VIDEO_STEP_MS
        }
        return repeatStart(values, (lagMs / stepMs).toInt(), (2_000 / stepMs).toInt()) * stepMs
    }
}

/** A ring of the last values, oldest first. */
private class LoudnessHistory(private val capacity: Int) {
    private val data = DoubleArray(capacity)
    private var next = 0
    var size = 0
        private set

    fun add(value: Double) {
        data[next] = value
        next = (next + 1) % capacity
        if (size < capacity) size++
    }

    fun clear() {
        next = 0
        size = 0
    }

    fun values(): List<Double> = List(size) { data[(next - size + it + capacity) % capacity] }
}

/**
 * Whether the last [probeMs] of [values] (one value per [stepMs]) occurred before, at least
 * [minLoopMs] earlier. Returns the distance in ms of the best match with a correlation of at least
 * [minScore], or null. Quiet or even stretches ([minDeviation]) are never taken as a repeat.
 */
internal fun findRepeat(
    values: List<Double>,
    stepMs: Long,
    probeMs: Long,
    minLoopMs: Long,
    minScore: Double,
    minDeviation: Double
): Long? {
    val probeSize = (probeMs / stepMs).toInt()
    val minLag = (minLoopMs / stepMs).toInt().coerceAtLeast(probeSize)
    if (values.size < probeSize + minLag) return null
    val probe = values.subList(values.size - probeSize, values.size)
    val mean = probe.average()
    val deviation = sqrt(probe.sumOf { (it - mean) * (it - mean) } / probeSize)
    if (deviation < minDeviation) return null
    val normalised = DoubleArray(probeSize) { (probe[it] - mean) / deviation }
    var bestScore = minScore
    var bestLag = -1
    for (lag in minLag..values.size - probeSize) {
        val start = values.size - probeSize - lag
        var segmentMean = 0.0
        for (i in 0 until probeSize) segmentMean += values[start + i]
        segmentMean /= probeSize
        var variance = 0.0
        var product = 0.0
        for (i in 0 until probeSize) {
            val centred = values[start + i] - segmentMean
            variance += centred * centred
            product += centred * normalised[i]
        }
        val segmentDeviation = sqrt(variance / probeSize)
        if (segmentDeviation < minDeviation * 0.5) continue
        val score = product / probeSize / segmentDeviation
        if (score > bestScore) {
            bestScore = score
            bestLag = lag
        }
    }
    return if (bestLag < 0) null else bestLag * stepMs
}

/**
 * How many values from the end of [values] repeat the values [lag] earlier, checked in windows
 * of [window] values going back until one no longer matches.
 */
internal fun repeatStart(values: List<Double>, lag: Int, window: Int, minScore: Double = 0.7): Int {
    if (lag <= 0 || window <= 1) return 0
    var end = values.size
    while (end - window - lag >= 0) {
        val a = values.subList(end - window, end)
        val b = values.subList(end - window - lag, end - lag)
        val meanA = a.average()
        val meanB = b.average()
        var product = 0.0
        var varA = 0.0
        var varB = 0.0
        for (i in 0 until window) {
            val x = a[i] - meanA
            val y = b[i] - meanB
            product += x * y
            varA += x * x
            varB += y * y
        }
        val score = if (varA < 1e-9 || varB < 1e-9) 1.0 else product / sqrt(varA * varB)
        if (score < minScore) break
        end -= window / 2
    }
    // The repeat began inside the first window that no longer matches: its middle.
    return if (end == values.size) 0 else (values.size - end + window / 2).coerceAtMost(values.size)
}
