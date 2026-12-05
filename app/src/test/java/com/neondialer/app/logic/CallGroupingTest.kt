package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class CallGroupingTest {
    private val zone = ZoneId.of("Asia/Tehran")
    private fun t(day: Int, h: Int, m: Int = 0) =
        LocalDateTime.of(2026, 12, day, h, m).atZone(zone).toInstant().toEpochMilli()
    private var id = 0L
    private fun e(num: String, type: Int, date: Long) = CallEntry(++id, num, null, type, date, 30)

    @Test fun consecutiveSameNumberSameDayGrouped() {
        val calls = listOf(
            e("09121112233", CallType.OUTGOING, t(4, 10)),
            e("+989121112233", CallType.INCOMING, t(4, 9)),
            e("09125556677", CallType.OUTGOING, t(4, 8)),
            e("09121112233", CallType.OUTGOING, t(4, 7)),
        )
        val g = CallGrouping.group(calls, zone)
        assertEquals(listOf(2, 1, 1), g.map { it.count })
    }

    @Test fun missedNotMergedWithAnswered() {
        val calls = listOf(
            e("0912", CallType.MISSED, t(4, 10)),
            e("0912", CallType.MISSED, t(4, 9)),
            e("0912", CallType.INCOMING, t(4, 8)),
        )
        val g = CallGrouping.group(calls, zone)
        assertEquals(2, g.size)
        assertTrue(g[0].isMissed)
        assertEquals(2, g[0].count)
    }

    @Test fun differentDaysSplit() {
        val calls = listOf(e("0912", CallType.OUTGOING, t(4, 1)), e("0912", CallType.OUTGOING, t(3, 23)))
        assertEquals(2, CallGrouping.group(calls, zone).size)
    }

    @Test fun unsortedInputIsSorted() {
        val calls = listOf(e("1", CallType.OUTGOING, t(1, 1)), e("2", CallType.OUTGOING, t(4, 1)))
        assertEquals("2", CallGrouping.group(calls, zone).first().number)
    }

    @Test fun nameTakenFromAnyCallInGroup() {
        val calls = listOf(
            CallEntry(1, "0912", null, CallType.OUTGOING, t(4, 10), 1),
            CallEntry(2, "0912", "Sara", CallType.OUTGOING, t(4, 9), 1),
        )
        assertEquals("Sara", CallGrouping.group(calls, zone).single().name)
    }

    @Test fun bucketsAndSections() {
        val now = t(4, 21)
        assertEquals(DayBucket.TODAY, CallGrouping.bucket(t(4, 0, 1), now, zone))
        assertEquals(DayBucket.YESTERDAY, CallGrouping.bucket(t(3, 23), now, zone))
        assertEquals(DayBucket.THIS_WEEK, CallGrouping.bucket(t(1, 12), now, zone))
        val calls = listOf(
            e("1", CallType.OUTGOING, t(4, 10)),
            e("2", CallType.MISSED, t(4, 9)),
            e("3", CallType.OUTGOING, t(3, 9)),
        )
        val s = CallGrouping.sections(calls, now, zone)
        assertEquals(listOf(DayBucket.TODAY, DayBucket.YESTERDAY), s.map { it.bucket })
        assertEquals(2, s[0].groups.size)
        assertEquals(1, CallGrouping.missedOnly(s.flatMap { it.groups }).size)
    }

    @Test fun privateNumbersGroupTogether() {
        val calls = listOf(e("", CallType.MISSED, t(4, 10)), e("", CallType.MISSED, t(4, 9)))
        assertEquals(1, CallGrouping.group(calls, zone).size)
    }
}
