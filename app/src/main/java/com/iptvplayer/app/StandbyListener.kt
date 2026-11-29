package com.iptvplayer.app

import android.content.Context
import androidx.annotation.OptIn
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.ForwardingAudioSink
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.ln
import kotlin.math.sqrt

/*
 * Smooth switch, stage 3: the stand-in portal recorded in the background is also listened to.
 * A second, silent player decodes only its sound (nothing reaches the speakers) and keeps its
 * loudness. Compared with the sound of the running stream, this tells how many seconds the two
 * portals are apart, already before a switch, so the switch can continue at exactly the place
 * the viewer saw last.
 */

private const val LISTEN_STEP_MS = 100L
private const val LISTEN_KEEP = 900 // 90 s

/** Loudness of the stand-in, by the moment its bytes arrived in the recording (timeshiftNow). */
@OptIn(UnstableApi::class)
internal class StandbyListener(context: Context, private val recorder: TimeshiftRecorder) {
    private val contentMs = LongArray(LISTEN_KEEP)
    private val values = DoubleArray(LISTEN_KEEP)
    private var count = 0
    private var next = 0
    private var bucketStartUs = Long.MIN_VALUE
    private var sum = 0.0
    private var samples = 0
    private var firstUs = Long.MIN_VALUE
    private var lastUs = Long.MIN_VALUE
    /** Arrival time of the first bytes; content time 0 arrived then (plus the initial burst). */
    @Volatile private var originAt = Long.MIN_VALUE
    /** How far the portal sent ahead of real time at the start (a burst to fill buffers). */
    @Volatile private var burstMs = 0L
    /** The stand-in jumped back by itself: it repeats too and is no help at a switch. */
    @Volatile var jumpedBack = false
        private set
    @Volatile var failed = false
        private set

    private val player: ExoPlayer

    init {
        val sink = ListeningSink { presentationUs, loudness -> accept(presentationUs, loudness) }
        val renderers = object : DefaultRenderersFactory(context) {
            override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioOutputPlaybackParams: Boolean) = sink
        }
        renderers.setEnableDecoderFallback(true)
        renderers.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)
        player = ExoPlayer.Builder(context, renderers).build().apply {
            trackSelectionParameters = trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                .build()
            volume = 0f
            addListener(object : Player.Listener {
                override fun onPlayerError(error: PlaybackException) {
                    failed = true
                }
            })
            val media = MediaItem.Builder().setUri("standby-listen:${recorder.startedAt}").build()
            setMediaSource(ProgressiveMediaSource.Factory { TimeshiftDataSource(recorder, 0L) }.createMediaSource(media))
            prepare()
            playWhenReady = true
        }
    }

    fun release() {
        runCatching { player.release() }
    }

    /** Playback thread: one decoded buffer. */
    private fun accept(presentationUs: Long, loudness: Double) = synchronized(this) {
        val now = timeshiftNow()
        if (originAt == Long.MIN_VALUE) originAt = recorder.timeAt(0) ?: now
        if (firstUs == Long.MIN_VALUE) firstUs = presentationUs
        if (lastUs != Long.MIN_VALUE && presentationUs < lastUs - 1_500_000) jumpedBack = true
        lastUs = presentationUs
        val content = (presentationUs - firstUs) / 1_000
        // Decoded content can never be ahead of what arrived: the biggest lead is the burst.
        burstMs = maxOf(burstMs, content - (now - originAt))
        if (bucketStartUs == Long.MIN_VALUE) bucketStartUs = presentationUs
        sum += loudness
        samples++
        if (presentationUs - bucketStartUs >= LISTEN_STEP_MS * 1_000) {
            contentMs[next] = (bucketStartUs - firstUs) / 1_000
            values[next] = ln(1e-6 + sqrt(sum / samples))
            next = (next + 1) % LISTEN_KEEP
            if (count < LISTEN_KEEP) count++
            bucketStartUs = presentationUs
            sum = 0.0
            samples = 0
        }
    }

    /** The stand-in's loudness with the moment each part arrived in its recording, oldest first. */
    fun history(): List<Pair<Long, Double>> = synchronized(this) {
        if (originAt == Long.MIN_VALUE) return emptyList()
        List(count) {
            val index = (next - count + it + LISTEN_KEEP) % LISTEN_KEEP
            originAt + contentMs[index] - burstMs to values[index]
        }
    }
}

/**
 * Takes the decoded sound and drops it: nothing is played, the player runs as fast as the
 * recording grows. Encoded formats (Dolby) are declined, so the player decodes them to PCM.
 */
@OptIn(UnstableApi::class)
private class ListeningSink(private val onBuffer: (Long, Double) -> Unit) :
    ForwardingAudioSink(androidx.media3.exoplayer.audio.DefaultAudioSink.Builder().build()) {
    private var pcm = false
    private var encoding = C.ENCODING_INVALID
    private var channels = 0
    private var positionUs = AudioSink.CURRENT_POSITION_NOT_SET
    private var ended = false

    private fun pcmFormat(format: Format) = format.sampleMimeType == MimeTypes.AUDIO_RAW &&
        (format.pcmEncoding == C.ENCODING_PCM_16BIT || format.pcmEncoding == C.ENCODING_PCM_FLOAT)

    override fun supportsFormat(format: Format): Boolean = pcmFormat(format)

    override fun getFormatSupport(format: Format): Int =
        if (pcmFormat(format)) AudioSink.SINK_FORMAT_SUPPORTED_DIRECTLY else AudioSink.SINK_FORMAT_UNSUPPORTED

    override fun configure(config: AudioSink.AudioSinkConfig) {
        val format = config.format
        pcm = pcmFormat(format)
        encoding = format.pcmEncoding
        channels = format.channelCount
        ended = false
    }

    override fun handleBuffer(buffer: ByteBuffer, presentationTimeUs: Long, encodedAccessUnitCount: Int): Boolean {
        if (pcm && channels > 0 && buffer.hasRemaining()) {
            val bytesPerSample = if (encoding == C.ENCODING_PCM_FLOAT) 4 else 2
            val data = buffer.duplicate().order(ByteOrder.LITTLE_ENDIAN)
            val step = bytesPerSample * channels * 8
            var index = data.position()
            var sum = 0.0
            var samples = 0
            while (index + bytesPerSample <= data.limit()) {
                val sample = if (bytesPerSample == 4) data.getFloat(index).toDouble() else data.getShort(index) / 32_768.0
                sum += sample * sample
                samples++
                index += step
            }
            if (samples > 0) runCatching { onBuffer(presentationTimeUs, sum / samples) }
        }
        positionUs = presentationTimeUs
        buffer.position(buffer.limit())
        return true
    }

    override fun getCurrentPositionUs(sourceEnded: Boolean): Long = positionUs
    override fun hasPendingData(): Boolean = false
    override fun isEnded(): Boolean = ended
    override fun playToEndOfStream() { ended = true }
    override fun play() {}
    override fun pause() {}
    override fun handleDiscontinuity() {}
    override fun flush() { positionUs = AudioSink.CURRENT_POSITION_NOT_SET; ended = false }
    override fun reset() { flush() }
    override fun release() {}
    override fun setVolume(volume: Float) {}
}

/**
 * How many ms later the running stream played what the stand-in received ([main]: loudness by
 * the moment it was heard; [standby]: by the moment it arrived; both about 10 values per second).
 * Positive: the stand-in is ahead. Returns the distance and the match (0..1), or null without
 * enough overlap. Searches distances up to [maxMs] either way.
 */
internal fun liveLag(
    main: List<Pair<Long, Double>>,
    standby: List<Pair<Long, Double>>,
    maxMs: Long = 60_000L,
    minOverlap: Int = 100
): Pair<Long, Double>? {
    if (main.size < minOverlap || standby.size < minOverlap) return null
    // Both onto one 100 ms grid.
    fun grid(series: List<Pair<Long, Double>>): Pair<Long, DoubleArray> {
        val start = series.first().first
        val size = ((series.last().first - start) / LISTEN_STEP_MS).toInt() + 1
        val out = DoubleArray(size) { Double.NaN }
        for ((time, value) in series) out[((time - start) / LISTEN_STEP_MS).toInt().coerceIn(0, size - 1)] = value
        for (i in out.indices) if (out[i].isNaN()) out[i] = if (i > 0) out[i - 1] else series.first().second
        return start to out
    }
    val (mainStart, m) = grid(main)
    val (standbyStart, s) = grid(standby)
    val maxSteps = (maxMs / LISTEN_STEP_MS).toInt()
    val base = ((mainStart - standbyStart) / LISTEN_STEP_MS).toInt()
    var bestScore = -2.0
    var bestWeighted = -2.0
    var bestLag = 0L
    // Lag k: main[i] is compared with standby[i + base - k] (the stand-in arrived k steps earlier).
    for (k in -maxSteps..maxSteps) {
        val shift = base - k
        val from = maxOf(0, -shift)
        val to = minOf(m.size, s.size - shift)
        val overlap = to - from
        if (overlap < minOverlap) continue
        var meanA = 0.0
        var meanB = 0.0
        for (i in from until to) { meanA += m[i]; meanB += s[i + shift] }
        meanA /= overlap
        meanB /= overlap
        var product = 0.0
        var varA = 0.0
        var varB = 0.0
        for (i in from until to) {
            val a = m[i] - meanA
            val b = s[i + shift] - meanB
            product += a * b
            varA += a * a
            varB += b * b
        }
        if (varA < 1e-9 || varB < 1e-9) continue
        val score = product / sqrt(varA * varB)
        val weighted = score * sqrt(overlap.toDouble() / maxOf(m.size, s.size).coerceAtMost(300))
        if (weighted > bestWeighted) {
            bestWeighted = weighted
            bestScore = score
            bestLag = k * LISTEN_STEP_MS
        }
    }
    return if (bestScore < -1.0) null else bestLag to bestScore
}
