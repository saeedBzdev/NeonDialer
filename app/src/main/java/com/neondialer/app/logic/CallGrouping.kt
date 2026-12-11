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
