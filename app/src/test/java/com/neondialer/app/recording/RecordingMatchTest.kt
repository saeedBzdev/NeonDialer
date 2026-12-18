package com.neondialer.app.recording

import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.TimeZone

class RecordingMatchTest {
    private val t0 = 1_764_870_000_000L
    private val utc = TimeZone.getTimeZone("UTC")

    private fun call(id: Long, number: String, date: Long, durSec: Long, type: Int = CallType.OUTGOING, name: String? = null) =
        CallEntry(id, number, name, type, date, durSec)

    private fun rec(uri: String, number: String?, start: Long, end: Long = start + 30_000, label: String? = null, name: String? = null) =
        RecordingRef(uri, number, start, end, label, name)

    @Test fun recordingStartedAfterConnectMatchesItsCall() {
        val c = call(1, "+98 912 345 6789", t0, 120)
        val r = rec("content://media/1", "09123456789", t0 + 8_000)
        assertTrue(RecordingMatch.matches(c, r))
        assertEquals(mapOf(1L to listOf(r)), RecordingMatch.assign(listOf(c), listOf(r)))
    }

    @Test fun recordingPressedLateInTheCallStillMatches() {
        val c = call(1, "+1 555 0101", t0, 600) // 10 min call
        val r = rec("u", "+15550101", t0 + 20_000 + 540_000) // Record pressed after 9 minutes
        assertTrue(RecordingMatch.matches(c, r))
    }

    @Test fun recordingOutsideTheWindowDoesNotMatch() {
        val c = call(1, "+1 555 0101", t0, 60)
        assertFalse(RecordingMatch.matches(c, rec("a", "+1 555 0101", t0 - 60_000)))
        assertFalse(RecordingMatch.matches(c, rec("b", "+1 555 0101", t0 + RecordingMatch.RING_ALLOWANCE_MS + 60_000 + RecordingMatch.CLOCK_SLACK_MS + 1)))
        // small clock skew before the logged start is fine
        assertTrue(RecordingMatch.matches(c, rec("c", "+1 555 0101", t0 - 5_000)))
    }

    @Test fun otherNumberDoesNotMatch() {
        val c = call(1, "+1 555 0101", t0, 60)
        assertFalse(RecordingMatch.matches(c, rec("a", "+1 555 0102", t0 + 5_000)))
    }

    @Test fun missedAndRejectedCallsHaveNoRecording() {
        val r = rec("a", "+1 555 0101", t0 + 5_000)
        assertFalse(RecordingMatch.matches(call(1, "+1 555 0101", t0, 0, CallType.MISSED), r))
        assertFalse(RecordingMatch.matches(call(2, "+1 555 0101", t0, 0, CallType.REJECTED), r))
        assertTrue(RecordingMatch.matches(call(3, "+1 555 0101", t0, 30, CallType.INCOMING), r))
    }

    @Test fun privateCallsMatchOnlyRecordingsWithoutNumber() {
        val priv = call(1, "", t0, 60, CallType.INCOMING)
        assertTrue(RecordingMatch.matches(priv, rec("a", "", t0 + 3_000)))
        assertTrue(RecordingMatch.matches(priv, rec("b", "-2", t0 + 3_000)))
        assertFalse(RecordingMatch.matches(priv, rec("c", "+1 555 0101", t0 + 3_000)))
        assertFalse(RecordingMatch.matches(call(2, "+1 555 0101", t0, 60), rec("d", "", t0 + 3_000)))
    }

    @Test fun backToBackCallsWithTheSameNumberEachGetTheirOwnRecording() {
        val first = call(1, "+1 555 0101", t0, 60)
        val second = call(2, "+1 555 0101", t0 + 90_000, 60) // called again 90 s later
        val r1 = rec("r1", "+1 555 0101", t0 + 6_000)
        val r2 = rec("r2", "+1 555 0101", t0 + 96_000)
        val map = RecordingMatch.assign(listOf(second, first), listOf(r1, r2))
        assertEquals(listOf(r1), map[1L])
        assertEquals(listOf(r2), map[2L])
    }

    @Test fun twoRecordingsOfOneCallAreBothKeptInOrder() {
        val c = call(1, "+1 555 0101", t0, 300)
        val a = rec("a", "+1 555 0101", t0 + 10_000)
        val b = rec("b", "+1 555 0101", t0 + 200_000)
        assertEquals(listOf(a, b), RecordingMatch.assign(listOf(c), listOf(b, a))[1L])
    }

    @Test fun legacyRecordingMatchesByLabel() {
        val c = call(1, "+1 555 0101", t0, 60, name = "Alex Morgan")
        val byName = rec("a", null, t0 + 4_000, label = "Alex_Morgan")
        assertTrue(RecordingMatch.matches(c, byName))
        // contact name supplied by the caller (call log without cached name)
        val noCache = call(2, "+1 555 0101", t0, 60)
        assertFalse(RecordingMatch.matches(noCache, byName))
        assertTrue(RecordingMatch.matches(noCache, byName, listOf(null, "Alex Morgan")))
        // number label (formatted differently)
        assertTrue(RecordingMatch.matches(noCache, rec("b", null, t0 + 4_000, label = "+1_555_0101")))
        assertFalse(RecordingMatch.matches(noCache, rec("c", null, t0 + 4_000, label = "Bella_Chen")))
        // private / unknown caller
        assertTrue(RecordingMatch.matches(call(3, "", t0, 60, CallType.INCOMING), rec("d", null, t0 + 4_000, label = "Unknown")))
    }

    @Test fun latestForGroupReturnsNewestCallsRecording() {
        val r1 = rec("r1", "+1", t0)
        val r2 = rec("r2", "+1", t0 + 1)
        val map = mapOf(5L to listOf(r1), 7L to listOf(r2))
        assertEquals(r2, RecordingMatch.latestFor(listOf(9L, 7L, 5L), map))
        assertNull(RecordingMatch.latestFor(listOf(1L), map))
    }

    @Test fun parsesLegacyFileNames() {
        val p = RecordingMatch.parseFileName("NeonDialer_Alex_Morgan_20251204_173000.m4a", utc)!!
        assertEquals("Alex_Morgan", p.first)
        assertEquals(1_764_869_400_000L, p.second)
        assertEquals("+1_555_0101", RecordingMatch.parseFileName("NeonDialer_+1_555_0101_20251204_173000 (2).m4a", utc)!!.first)
        assertNull(RecordingMatch.parseFileName("Call_20251204_173000.m4a", utc))
        assertNull(RecordingMatch.parseFileName("NeonDialer_x_2025_173000.m4a", utc))
        assertNull(RecordingMatch.parseFileName("NeonDialer_x_20251399_173000.m4a", utc)) // invalid date
        assertNull(RecordingMatch.parseFileName(null, utc))
    }

    @Test fun fileNameRoundTrip() {
        val name = RecordingLogic.fileName("Chris Walker", t0, utc)
        val p = RecordingMatch.parseFileName(name, utc)!!
        assertEquals("Chris_Walker", p.first)
        assertEquals(t0 / 1000 * 1000, p.second)
    }

    @Test fun dedupePrefersIndexedEntries() {
        val idx = rec("content://media/9", "+1 555 0101", t0 + 123, name = "NeonDialer_A_1.m4a")
        val legacySameUri = rec("content://media/9", null, t0, label = "A", name = "NeonDialer_A_1.m4a")
        val legacySameName = rec("/sdcard/x.m4a", null, t0, label = "A", name = "NeonDialer_A_1.m4a")
        val other = rec("content://media/10", null, t0 + 50_000, label = "B", name = "NeonDialer_B_2.m4a")
        assertEquals(listOf(idx, other), RecordingMatch.dedupe(listOf(legacySameUri, other, legacySameName, idx)))
    }

    @Test fun playerClock() {
        assertEquals("0:00", RecordingMatch.clock(0))
        assertEquals("0:59", RecordingMatch.clock(59_999))
        assertEquals("2:05", RecordingMatch.clock(125_000))
        assertEquals("1:00:01", RecordingMatch.clock(3_601_000))
        assertEquals("0:00", RecordingMatch.clock(-5))
    }
}
