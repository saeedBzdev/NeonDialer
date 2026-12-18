package com.neondialer.app.recording

import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallType
import com.neondialer.app.logic.NumberHistory
import com.neondialer.app.logic.PhoneFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * 1.3.5: one saved call recording as the call history knows it. [uri] is a content:// URI
 * (MediaStore item or a document in the picked folder) or a plain file path (Android 7-9 shared
 * folder, app-private fallback). [number] is null for 1.3.4 recordings found only by their file
 * name; those carry the [label] that was written into the name (contact name or formatted number).
 */
data class RecordingRef(
    val uri: String,
    val number: String?,
    val startMs: Long,
    val endMs: Long,
    val label: String? = null,
    val displayName: String? = null,
    /** Length in ms when known (MediaStore DURATION or end - start); 0 = unknown until played. */
    val durationMs: Long = 0L,
)

/**
 * 1.3.5: links recordings to call-log entries. Pure (JVM unit-tested): no Android classes.
 *
 * The call log's DATE is when the call was placed / started ringing; a recording starts when the
 * call is connected (auto-record) or later (Record button) and ends at the latest when the call
 * ends. So a recording belongs to a call when it is the same number (or both private) and it
 * started inside [date - CLOCK_SLACK, date + RING_ALLOWANCE + duration + CLOCK_SLACK].
 * Every recording is given to at most one call: the matching call that started last before it.
 */
object RecordingMatch {
    /** Clock / bookkeeping skew allowed between the call log and the recorder (both wall clock). */
    const val CLOCK_SLACK_MS = 15_000L
    /** Ringing / dialing time before the call connects (not part of the logged duration). */
    const val RING_ALLOWANCE_MS = 120_000L

    fun windowStart(call: CallEntry): Long = call.date - CLOCK_SLACK_MS

    fun windowEnd(call: CallEntry): Long =
        call.date + RING_ALLOWANCE_MS + call.durationSec.coerceAtLeast(0L) * 1000L + CLOCK_SLACK_MS

    /** Calls that cannot have a recording: never connected. */
    fun canHaveRecording(call: CallEntry): Boolean = !CallType.isMissedLike(call.type) && call.type != CallType.VOICEMAIL

    fun inWindow(call: CallEntry, rec: RecordingRef): Boolean = rec.startMs in windowStart(call)..windowEnd(call)

    /**
     * Same other party: numbers compared the way the history does (+98 912… = 0912…); a private
     * call matches only a recording without a number. A 1.3.4 recording (no number) is compared by
     * its file-name label against the call's names and number ([names]: the call's cached name and
     * the contact name, when known).
     */
    fun sameParty(call: CallEntry, rec: RecordingRef, names: List<String?> = listOf(call.name)): Boolean {
        val recNumber = rec.number
        if (recNumber != null) {
            val callPrivate = NumberHistory.isPrivate(call.number)
            val recPrivate = NumberHistory.isPrivate(recNumber)
            if (callPrivate || recPrivate) return callPrivate && recPrivate
            return PhoneFormat.sameNumber(call.number, recNumber)
        }
        val label = rec.label?.let { RecordingLogic.sanitize(it) } ?: return false
        if (label == "Unknown") return NumberHistory.isPrivate(call.number)
        val candidates = buildList {
            names.forEach { n -> if (!n.isNullOrBlank()) add(RecordingLogic.sanitize(n)) }
            if (!NumberHistory.isPrivate(call.number)) {
                add(RecordingLogic.sanitize(PhoneFormat.format(call.number)))
                add(RecordingLogic.sanitize(call.number))
            }
        }
        if (label in candidates) return true
        // A number label: compare as numbers (formatting may differ between versions).
        return !NumberHistory.isPrivate(call.number) && PhoneFormat.digitsOnly(label).length >= 5 &&
            PhoneFormat.sameNumber(call.number, label.replace('_', ' '))
    }

    fun matches(call: CallEntry, rec: RecordingRef, names: List<String?> = listOf(call.name)): Boolean =
        canHaveRecording(call) && inWindow(call, rec) && sameParty(call, rec, names)

    /**
     * Gives every recording to its call: among the calls it matches, the one whose DATE is the
     * closest before the recording's start (else the closest after, within the slack).
     * Returns call id -> its recordings, oldest first. Recordings that match nothing are left out.
     */
    fun assign(
        calls: List<CallEntry>,
        recordings: List<RecordingRef>,
        names: (CallEntry) -> List<String?> = { listOf(it.name) },
    ): Map<Long, List<RecordingRef>> {
        if (calls.isEmpty() || recordings.isEmpty()) return emptyMap()
        val candidates = calls.filter(::canHaveRecording)
        val out = HashMap<Long, MutableList<RecordingRef>>()
        for (rec in recordings) {
            val best = candidates
                .filter { inWindow(it, rec) && sameParty(it, rec, names(it)) }
                .minWithOrNull(compareBy<CallEntry>({ if (it.date <= rec.startMs) 0 else 1 }, { abs(rec.startMs - it.date) }, { -it.id }))
                ?: continue
            out.getOrPut(best.id) { ArrayList(1) }.add(rec)
        }
        return out.mapValues { (_, v) -> v.sortedBy { it.startMs } }
    }

    /** The newest recording of a Recents group (its calls are newest first). */
    fun latestFor(callIds: List<Long>, byCall: Map<Long, List<RecordingRef>>): RecordingRef? =
        callIds.firstNotNullOfOrNull { id -> byCall[id]?.lastOrNull() }

    /** Removes duplicates of one file (same URI, or same name + start second from two sources). */
    fun dedupe(recordings: List<RecordingRef>): List<RecordingRef> {
        val seenUri = HashSet<String>()
        val seenName = HashSet<String>()
        val out = ArrayList<RecordingRef>()
        // Indexed entries (with a number) win over file-name-only ones.
        for (r in recordings.sortedBy { if (it.number != null) 0 else 1 }) {
            if (!seenUri.add(r.uri)) continue
            val nameKey = r.displayName?.let { "$it@${r.startMs / 1000}" }
            if (nameKey != null && !seenName.add(nameKey)) continue
            out.add(r)
        }
        return out.sortedBy { it.startMs }
    }

    private val NAME_RE = Regex("""^${RecordingLogic.FILE_PREFIX}_(.+)_(\d{8}_\d{6})(?: \(\d+\))?\.${RecordingLogic.EXT}$""")

    /**
     * Reads a 1.3.4 file name "NeonDialer_<label>_<yyyyMMdd_HHmmss>.m4a" (also "… (1).m4a" made
     * unique by the folder): the label and the start time (local time zone [zone]). Null otherwise.
     */
    fun parseFileName(name: String?, zone: TimeZone = TimeZone.getDefault()): Pair<String, Long>? {
        val m = NAME_RE.matchEntire(name?.trim() ?: return null) ?: return null
        val fmt = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).apply { timeZone = zone; isLenient = false }
        val t = runCatching { fmt.parse(m.groupValues[2])?.time }.getOrNull() ?: return null
        return m.groupValues[1] to t
    }

    /** "m:ss" / "h:mm:ss" for the player (Latin digits; the UI localizes them). */
    fun clock(ms: Long): String {
        val total = ms.coerceAtLeast(0L) / 1000L
        val h = total / 3600
        val m = (total % 3600) / 60
        val s = total % 60
        return if (h > 0) String.format(Locale.US, "%d:%02d:%02d", h, m, s) else String.format(Locale.US, "%d:%02d", m, s)
    }
}
