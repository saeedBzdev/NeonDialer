package com.neondialer.app.recording

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * 1.3.4: the pure (JVM unit-tested) parts of call recording: audio-source order, silence check,
 * file names, folder labels and what a change in the call list means for a running recording.
 * No Android classes here.
 */
object RecordingLogic {
    // Same values as android.media.MediaRecorder.AudioSource (kept here so the JVM tests need no Android).
    const val SRC_MIC = 1
    const val SRC_VOICE_CALL = 4
    const val SRC_VOICE_RECOGNITION = 6
    const val SRC_VOICE_COMMUNICATION = 7

    /**
     * Probing order: the real call stream first (works only on firmware that lets the dialer use it;
     * needs CAPTURE_AUDIO_OUTPUT on stock Android 9+), then the mic paths that are least processed.
     */
    val DEFAULT_ORDER = listOf(SRC_VOICE_CALL, SRC_VOICE_RECOGNITION, SRC_VOICE_COMMUNICATION, SRC_MIC)

    /**
     * 1.4.1: highest getMaxAmplitude() (0..32767) still treated as "no real audio". A dead source
     * reports 0 on most phones, but on Xiaomi / POCO (HyperOS, Android 15) a blocked call stream
     * delivers a tiny noise floor (single digits to a few dozen) and used to pass as working.
     * Room noise or a voice through the microphone peaks well above this.
     */
    const val SILENCE_THRESHOLD = 40

    /** Amplitude samples taken while validating a source (every [PROBE_INTERVAL_MS]). */
    const val PROBE_SAMPLES = 16
    const val PROBE_INTERVAL_MS = 120L

    /** A finished recording smaller than this has no audio frames (MediaRecorder wrote only headers). */
    const val MIN_VALID_BYTES = 2_048L

    const val FOLDER_NAME = "Neon Dialer"
    const val FILE_PREFIX = "NeonDialer"
    const val MIME = "audio/mp4"
    const val EXT = "m4a"

    /** The order to try: a source remembered as working on this phone first, then the defaults. */
    fun sourceOrder(remembered: Int?, manufacturer: String? = null): List<Int> {
        // 1.4.1: Xiaomi / Redmi / POCO firmware never gives the call stream to a third-party dialer;
        // it only returns near-silence, so skip it unless it already proved to carry audio here.
        val base = if (isXiaomi(manufacturer) && remembered != SRC_VOICE_CALL) DEFAULT_ORDER.filter { it != SRC_VOICE_CALL }
        else DEFAULT_ORDER
        return if (remembered != null && remembered in base) listOf(remembered) + base.filter { it != remembered } else base
    }

    fun isXiaomi(manufacturer: String?): Boolean =
        manufacturer?.trim()?.lowercase() in setOf("xiaomi", "redmi", "poco")

    fun sourceName(src: Int): String = when (src) {
        SRC_VOICE_CALL -> "VOICE_CALL"
        SRC_VOICE_RECOGNITION -> "VOICE_RECOGNITION"
        SRC_VOICE_COMMUNICATION -> "VOICE_COMMUNICATION"
        SRC_MIC -> "MIC"
        else -> "SOURCE_$src"
    }

    /** True for sources that hear only the phone's microphone (the other side only via speaker). */
    fun isMicOnly(src: Int): Boolean = src != SRC_VOICE_CALL

    /**
     * True when every amplitude sample is at or below [threshold]. The first getMaxAmplitude() after
     * start() is always 0 (it only resets the peak), so it is ignored. No samples = silent.
     */
    fun isSilent(samples: List<Int>, threshold: Int = SILENCE_THRESHOLD): Boolean {
        val usable = if (samples.size > 1) samples.drop(1) else samples
        return usable.isEmpty() || usable.all { it <= threshold }
    }

    /** SharedPreferences key of the working source for one phone model / Android version / helper state. */
    fun sourcePrefKey(manufacturer: String?, model: String?, sdk: Int, helperOn: Boolean): String =
        "src_" + sanitize("${manufacturer.orEmpty()}_${model.orEmpty()}", 60).lowercase(Locale.ROOT) + "_" + sdk + (if (helperOn) "_a11y" else "")

    /**
     * File-name-safe version of a contact name or number: path separators, reserved characters and
     * control characters become "_", whitespace runs become one "_", letters of any script stay.
     */
    fun sanitize(label: String?, max: Int = 40): String {
        val raw = label.orEmpty().trim()
        val sb = StringBuilder(raw.length)
        var lastUnderscore = false
        for (ch in raw) {
            val bad = ch.isWhitespace() || ch.isISOControl() || ch in "\\/:*?\"<>|%#&{}$!'`@=^~[];," ||
                Character.getType(ch) == Character.FORMAT.toInt() // bidi marks, ZWJ, ...
            if (bad) {
                if (!lastUnderscore && sb.isNotEmpty()) { sb.append('_'); lastUnderscore = true }
            } else {
                sb.append(ch); lastUnderscore = false
            }
        }
        var out = sb.toString().trim('_', '.')
        if (out.length > max) out = out.take(max).trimEnd('_', '.')
        return out.ifEmpty { "Unknown" }
    }

    /** NeonDialer_<name-or-number>_<yyyyMMdd_HHmmss>.m4a (Latin digits in the time stamp). */
    fun fileName(label: String?, timeMs: Long, zone: TimeZone = TimeZone.getDefault()): String {
        val fmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).apply { timeZone = zone }
        return "${FILE_PREFIX}_${sanitize(label)}_${fmt.format(Date(timeMs))}.$EXT"
    }

    /** Default folder, relative to shared storage: Recordings/ on Android 12+, Music/ before. */
    fun defaultRelativeDir(sdk: Int): String = (if (sdk >= 31) "Recordings" else "Music") + "/" + FOLDER_NAME

    /**
     * Human label of a folder picked with ACTION_OPEN_DOCUMENT_TREE when it comes from the
     * external-storage provider ("primary:Music/Calls" -> "Music/Calls"; SD card "1A2B-3C4D:Calls"
     * -> "1A2B-3C4D/Calls"). Null when the id is not path-like (cloud providers): use its display name.
     */
    fun treeLabel(authority: String?, treeDocId: String?): String? {
        if (authority != "com.android.externalstorage.documents" || treeDocId.isNullOrBlank()) return null
        val volume = treeDocId.substringBefore(':', "")
        val path = treeDocId.substringAfter(':', "").trim('/')
        if (volume.isEmpty()) return null
        return when {
            volume.equals("primary", true) -> path.ifEmpty { "/" }
            path.isEmpty() -> volume
            else -> "$volume/$path"
        }
    }

    /** What a change in the call list means for a running recording. */
    enum class Decision { CONTINUE, PAUSE, STOP }

    /**
     * [liveNonRinging]: calls that are connected, held or dialing (not ringing, not ended);
     * [anyActive]: one of them is ACTIVE. No live call -> stop; all on hold / dialing -> pause.
     */
    fun decide(liveNonRinging: Int, anyActive: Boolean): Decision = when {
        liveNonRinging <= 0 -> Decision.STOP
        anyActive -> Decision.CONTINUE
        else -> Decision.PAUSE
    }

    /** Recording length shown on the call screen. */
    fun elapsedMs(startedAt: Long, pausedTotal: Long, pausedAt: Long?, now: Long): Long =
        ((pausedAt ?: now) - startedAt - pausedTotal).coerceAtLeast(0L)

    /**
     * Whether Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES ("pkg/.Cls:pkg2/pkg2.Other") lists the
     * service [cls] (fully qualified) of [pkg].
     */
    fun accessibilityEnabled(setting: String?, pkg: String, cls: String): Boolean {
        if (setting.isNullOrBlank()) return false
        return setting.split(':').any { entry ->
            val p = entry.trim().substringBefore('/', "")
            var c = entry.trim().substringAfter('/', "")
            if (c.startsWith(".")) c = p + c
            p == pkg && c == cls
        }
    }
}
