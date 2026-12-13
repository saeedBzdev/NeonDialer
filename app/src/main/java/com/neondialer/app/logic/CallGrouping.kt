package com.neondialer.app.logic

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Mirror of android.provider.CallLog.Calls TYPE_* constants (kept pure for JVM tests). */
object CallType {
    const val INCOMING = 1
    const val OUTGOING = 2
    const val MISSED = 3
    const val VOICEMAIL = 4
    const val REJECTED = 5
    const val BLOCKED = 6
    const val ANSWERED_EXTERNALLY = 7

    fun isMissedLike(type: Int) = type == MISSED || type == REJECTED || type == BLOCKED
}

data class CallEntry(
    val id: Long,
    val number: String,
    val name: String?,
    val type: Int,
    val date: Long,
    val durationSec: Long,
    val photoUri: String? = null,
    val accountId: String? = null,
    val isNew: Boolean = false,
)

data class CallGroup(val calls: List<CallEntry>) {
    init { require(calls.isNotEmpty()) }
    val latest: CallEntry get() = calls.first()
    val number: String get() = latest.number
    val name: String? get() = calls.firstNotNullOfOrNull { it.name?.takeIf { n -> n.isNotBlank() } }
    val count: Int get() = calls.size
    val isMissed: Boolean get() = latest.type == CallType.MISSED
    val key: String get() = "${PhoneFormat.key(number)}@${latest.id}"
}

enum class DayBucket { TODAY, YESTERDAY, THIS_WEEK, OLDER }

data class RecentsSection(val bucket: DayBucket, val groups: List<CallGroup>)

object CallGrouping {

    /**
     * Groups consecutive calls (input sorted newest first) like the stock dialer: same number,
     * same calendar day, and the same "missed" status. A missed call never hides inside a
     * group of answered calls and vice versa.
     */
    fun group(entries: List<CallEntry>, zone: ZoneId = ZoneId.systemDefault()): List<CallGroup> {
        val sorted = entries.sortedByDescending { it.date }
        val out = ArrayList<CallGroup>()
        var current = ArrayList<CallEntry>()
        for (e in sorted) {
            val last = current.lastOrNull()
            if (last != null && canJoin(last, e, zone)) {
                current.add(e)
            } else {
                if (current.isNotEmpty()) out.add(CallGroup(current))
                current = arrayListOf(e)
            }
        }
        if (current.isNotEmpty()) out.add(CallGroup(current))
        return out
    }

    private fun canJoin(a: CallEntry, b: CallEntry, zone: ZoneId): Boolean {
        val sameLine = if (a.number.isBlank() && b.number.isBlank()) true else PhoneFormat.sameNumber(a.number, b.number)
        if (!sameLine) return false
        if (localDate(a.date, zone) != localDate(b.date, zone)) return false
        return (a.type == CallType.MISSED) == (b.type == CallType.MISSED)
    }

    fun localDate(epochMs: Long, zone: ZoneId): LocalDate = Instant.ofEpochMilli(epochMs).atZone(zone).toLocalDate()

    fun bucket(epochMs: Long, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): DayBucket {
        val d = localDate(epochMs, zone)
        val today = localDate(nowMs, zone)
        return when {
            !d.isBefore(today) -> DayBucket.TODAY
            d == today.minusDays(1) -> DayBucket.YESTERDAY
            d.isAfter(today.minusDays(7)) -> DayBucket.THIS_WEEK
            else -> DayBucket.OLDER
        }
    }

    /** Groups then splits into day sections, preserving order. */
    fun sections(entries: List<CallEntry>, nowMs: Long, zone: ZoneId = ZoneId.systemDefault()): List<RecentsSection> {
        val groups = group(entries, zone)
        // 1.2.2: groups collected in place (was a full list copy per call group: O(n²) on big logs)
        val buckets = ArrayList<DayBucket>()
        val lists = ArrayList<ArrayList<CallGroup>>()
        for (g in groups) {
            val b = bucket(g.latest.date, nowMs, zone)
            if (buckets.isNotEmpty() && buckets.last() == b) lists.last().add(g)
            else { buckets.add(b); lists.add(arrayListOf(g)) }
        }
        return buckets.indices.map { RecentsSection(buckets[it], lists[it]) }
    }

    /** Filters for the Recents "Missed" chip. */
    fun missedOnly(groups: List<CallGroup>) = groups.filter { it.isMissed }
}

/**
 * 1.3.0: "Delete from history" on a Recents entry removes the whole call history of that number,
 * not only the row or the group of consecutive calls. Pure so the matching is unit tested.
 */
object NumberHistory {

    /** One call-log row: its id, the dialled / caller number and Android's E.164 normalized number. */
    data class Row(val id: Long, val number: String?, val normalized: String? = null)

    /**
     * Private / unknown / payphone callers: empty, or Telecom's negative placeholders ("-1", "-2",
     * "-3") some OEM logs store. Their history cannot be matched by number.
     */
    fun isPrivate(number: String?): Boolean {
        if (number.isNullOrBlank()) return true
        val t = number.trim()
        return t.startsWith("-") || PhoneFormat.digitsOnly(t).isEmpty() && PhoneFormat.normalize(t).isEmpty()
    }

    /**
     * Whether a call-log row belongs to [number]: the same number written any way (+98 912…,
     * 0912…, spaces / dashes, Persian digits), compared on the number and on the normalized one.
     */
    fun matches(number: String, row: Row): Boolean {
        if (isPrivate(number) || isPrivate(row.number) && row.normalized.isNullOrBlank()) return false
        return PhoneFormat.sameNumber(number, row.number) ||
            (!row.normalized.isNullOrBlank() && PhoneFormat.sameNumber(number, row.normalized))
    }

    /**
     * Ids to delete for [group]: every row of the whole log with the group's number; for a private
     * number only the group's own rows (never every private call).
     */
    /**
     * The full history shown for [group] ("View full history"), newest first: every entry of the
     * log with the group's number; for a private number only the group's own entries.
     */
    fun historyFor(group: CallGroup, all: List<CallEntry>): List<CallEntry> {
        val picked = if (isPrivate(group.number)) group.calls
        else group.calls + all.filter { matches(group.number, Row(it.id, it.number)) }
        return picked.distinctBy { it.id }.sortedByDescending { it.date }
    }

    fun idsToDelete(group: CallGroup, allRows: List<Row>): List<Long> {
        val own = group.calls.map { it.id }
        if (isPrivate(group.number)) return own
        return (own + allRows.filter { matches(group.number, it) }.map { it.id }).distinct()
    }
}
