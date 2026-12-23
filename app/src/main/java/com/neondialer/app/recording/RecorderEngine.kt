package com.neondialer.app.recording

import android.annotation.SuppressLint
import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import androidx.core.content.edit
import com.neondialer.app.CrashLog
import com.neondialer.app.data.AppSettings
import java.io.File

/**
 * 1.3.4: owns the MediaRecorder on its own thread. Starting probes the audio sources in
 * [RecordingLogic.sourceOrder] (the one remembered for this phone first): each source must not only
 * start but deliver non-silent audio within ~1.2 s (getMaxAmplitude); a silent one (typical for
 * VOICE_CALL on Android 9+) is stopped, its temp file deleted, and the next one starts. The source
 * that works is remembered per phone model. Every MediaRecorder call is guarded: a failure ends in
 * [Listener.onFinished] with a message, never in an exception.
 */
class RecorderEngine(private val context: Context, private val listener: Listener) {

    interface Listener {
        /** Called on the engine thread once recording has ended (saved, discarded or failed). */
        fun onFinished(outcome: Outcome)
        /** A hint for the user while recording (e.g. "mic only, use speaker"). */
        fun onHint(hint: Hint)
    }

    enum class Hint { MIC_ONLY, SILENT }

    sealed interface Outcome {
        data class Saved(val label: String, val folderLost: Boolean) : Outcome
        data object Failed : Outcome
        /** Stopped before any audio was written (e.g. the call ended during the first second). */
        data object Empty : Outcome
    }

    private val thread = HandlerThread("neon-recorder").apply { start() }
    private val h = Handler(thread.looper)

    private var recorder: MediaRecorder? = null
    private var temp: File? = null
    private var source = 0
    private var order: List<Int> = emptyList()
    private var next = 0
    private var probing = false
    private var samples = ArrayList<Int>()
    private var label: String? = null
    /** 1.3.5: the other party's number (links the file to its call-log entry). */
    private var number: String? = null
    private var startedWallMs = 0L
    private var wantPaused = false
    private var paused = false
    private var running = false
    private var helperOn = false
    private val probeToken = Any()
    /** 1.4.1: highest amplitude seen over the whole recording, polled once a second. */
    private var peak = 0
    private val peakToken = Any()

    fun start(label: String?, number: String? = null) = h.post { safe("start") { begin(label, number) } }
    fun stop() = h.post { safe("stop") { finish() } }
    fun setPaused(p: Boolean) = h.post { safe("pause") { wantPaused = p; applyPause() } }
    fun quit() {
        h.post { safe("quit") { if (running) finish() } }
        h.post { thread.quitSafely() }
    }

    private inline fun safe(what: String, block: () -> Unit) {
        try { block() } catch (t: Throwable) {
            CrashLog.nonFatal(context, "recording: $what failed", t)
            if (running) abort()
        }
    }

    private fun prefs() = context.getSharedPreferences("neon_recording", Context.MODE_PRIVATE)

    private fun prefKey() = RecordingLogic.sourcePrefKey(Build.MANUFACTURER, Build.MODEL, Build.VERSION.SDK_INT, helperOn)

    private fun begin(label: String?, number: String?) {
        if (running) return
        running = true
        this.label = label
        this.number = number
        startedWallMs = System.currentTimeMillis()
        wantPaused = false; paused = false
        helperOn = RecordingHelper.isEnabled(context)
        RecordingStorage.sweepTemp(context, null)
        val remembered = runCatching { prefs().getInt(prefKey(), -1) }.getOrDefault(-1).takeIf { it > 0 }
        order = RecordingLogic.sourceOrder(remembered, Build.MANUFACTURER)
        next = 0
        tryNextSource()
    }

    /** Starts the next source in [order] that starts at all, then validates it. */
    private fun tryNextSource() {
        while (next < order.size) {
            val src = order[next++]
            val file = File(RecordingStorage.tempDir(context), "rec_${System.currentTimeMillis()}_$src.m4a")
            val r = startRecorder(src, file)
            if (r == null) { file.delete(); continue }
            recorder = r; temp = file; source = src
            CallRecorder.publishStarted(src)
            probing = true
            samples = ArrayList()
            sampleLater()
            return
        }
        CrashLog.nonFatal(context, "recording: no audio source could be started (tried ${order.joinToString { RecordingLogic.sourceName(it) }})", null)
        abort()
    }

    private fun sampleLater() {
        h.postAtTime({ safe("probe") { sample() } }, probeToken, SystemClock.uptimeMillis() + RecordingLogic.PROBE_INTERVAL_MS)
    }

    private fun pollPeakLater() {
        h.postAtTime({ safe("peak") {
            val r = recorder ?: return@safe
            if (!probing && running) {
                if (!paused) peak = maxOf(peak, runCatching { r.maxAmplitude }.getOrDefault(0))
                pollPeakLater()
            }
        } }, peakToken, SystemClock.uptimeMillis() + 1_000L)
    }

    private fun sample() {
        if (!probing) return
        val r = recorder ?: return
        samples += runCatching { r.maxAmplitude }.getOrDefault(0)
        if (samples.size < RecordingLogic.PROBE_SAMPLES) { sampleLater(); return }
        probing = false
        val silent = RecordingLogic.isSilent(samples)
        if (silent && next < order.size) {
            // Silent source: discard it and continue transparently with the next one.
            CrashLog.nonFatal(context, "recording: ${RecordingLogic.sourceName(source)} delivered only silence, trying next", null)
            releaseRecorder(stopFirst = true)
            temp?.delete(); temp = null
            tryNextSource()
            return
        }
        if (!silent) runCatching { prefs().edit { putInt(prefKey(), source) } }
        CrashLog.nonFatal(context, "recording: using ${RecordingLogic.sourceName(source)}${if (silent) " (silent)" else ""}, helper=$helperOn", null)
        peak = samples.drop(1).maxOrNull() ?: 0
        CrashLog.nonFatal(context, "recording: probe peaks ${samples.joinToString(",")}", null)
        pollPeakLater()
        when {
            silent -> listener.onHint(Hint.SILENT)
            RecordingLogic.isMicOnly(source) -> listener.onHint(Hint.MIC_ONLY)
        }
        applyPause()
    }

    private fun applyPause() {
        val r = recorder ?: return
        if (probing || wantPaused == paused) return
        val ok = runCatching { if (wantPaused) r.pause() else r.resume() }
            .onFailure { CrashLog.nonFatal(context, "recording: pause/resume failed", it) }.isSuccess
        if (ok) { paused = wantPaused; CallRecorder.publishPaused(paused) }
    }

    @SuppressLint("MissingPermission") // RECORD_AUDIO is checked by CallRecorder before the service starts
    private fun startRecorder(src: Int, file: File): MediaRecorder? {
        val r = runCatching {
            if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        }.getOrNull() ?: return null
        return try {
            r.setOnErrorListener { _, what, extra ->
                h.post { safe("onError") { CrashLog.nonFatal(context, "recording: MediaRecorder error $what/$extra", null); finish() } }
            }
            r.setAudioSource(src)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioChannels(1)
            r.setAudioSamplingRate(if (src == RecordingLogic.SRC_VOICE_CALL) 16_000 else 44_100)
            r.setAudioEncodingBitRate(if (src == RecordingLogic.SRC_VOICE_CALL) 48_000 else 96_000)
            r.setOutputFile(file.path)
            r.prepare()
            r.start()
            r
        } catch (t: Throwable) {
            CrashLog.nonFatal(context, "recording: ${RecordingLogic.sourceName(src)} could not start", t)
            runCatching { r.reset() }
            runCatching { r.release() }
            null
        }
    }

    /** Returns true when stop() completed (the file is a valid MP4). */
    private fun releaseRecorder(stopFirst: Boolean): Boolean {
        val r = recorder ?: return false
        recorder = null
        h.removeCallbacksAndMessages(probeToken)
        var ok = false
        if (stopFirst) {
            // Resume first: stopping a paused recorder fails on some firmware.
            if (paused) runCatching { r.resume() }
            ok = runCatching { r.stop(); true }.getOrDefault(false) // throws when no frame was written
        }
        runCatching { r.reset() }
        runCatching { r.release() }
        return ok
    }

    private fun finish() {
        if (!running) return
        probing = false
        h.removeCallbacksAndMessages(peakToken)
        recorder?.let { r -> if (!paused) peak = maxOf(peak, runCatching { r.maxAmplitude }.getOrDefault(0)) }
        if (peak <= RecordingLogic.SILENCE_THRESHOLD) {
            // 1.4.1: the whole recording stayed silent: forget this source so the next call probes again.
            runCatching { prefs().edit { remove(prefKey()) } }
            CrashLog.nonFatal(context, "recording: ${RecordingLogic.sourceName(source)} stayed silent (peak $peak), forgotten", null)
        }
        val stopped = releaseRecorder(stopFirst = true)
        val file = temp
        temp = null
        running = false
        val outcome: Outcome = if (!stopped || file == null || !file.isFile || file.length() < RecordingLogic.MIN_VALID_BYTES) {
            file?.delete()
            if (file != null && !stopped) Outcome.Empty else Outcome.Failed
        } else {
            val tree = AppSettings.get(context).current().recordingTreeUri
            val name = RecordingLogic.fileName(label, startedWallMs)
            val saved = RecordingStorage.export(context, file, name, tree)
            file.delete()
            // 1.3.5: remember the file with its number and time so the call history can show it.
            if (saved?.uri != null) {
                RecordingLibrary.add(
                    context,
                    RecordingRef(
                        uri = saved.uri, number = number.orEmpty(), startMs = startedWallMs, endMs = System.currentTimeMillis(),
                        label = label, displayName = saved.name ?: name,
                    ),
                )
            }
            if (saved != null) Outcome.Saved(saved.label, saved.folderLost) else Outcome.Failed
        }
        listener.onFinished(outcome)
    }

    private fun abort() {
        probing = false
        releaseRecorder(stopFirst = false)
        temp?.delete(); temp = null
        running = false
        listener.onFinished(Outcome.Failed)
    }
}
