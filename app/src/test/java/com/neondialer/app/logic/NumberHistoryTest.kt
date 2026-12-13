package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 1.3.0: "Delete this number's history" / "View full history" pick every call of the number. */
class NumberHistoryTest {

    private fun e(id: Long, number: String, date: Long = id) = CallEntry(id, number, null, CallType.INCOMING, date, 0)
    private fun row(id: Long, number: String?, normalized: String? = null) = NumberHistory.Row(id, number, normalized)

    @Test fun internationalAndLocalFormsMatch() {
        val n = "+98 912 345 6789"
        assertTrue(NumberHistory.matches(n, row(1, "09123456789")))
        assertTrue(NumberHistory.matches(n, row(2, "+989123456789")))
        assertTrue(NumberHistory.matches(n, row(3, "0912-345-6789")))
        assertTrue(NumberHistory.matches(n, row(4, "۰۹۱۲۳۴۵۶۷۸۹")))
        assertTrue(NumberHistory.matches(n, row(5, "", normalized = "+989123456789")))
        assertFalse(NumberHistory.matches(n, row(6, "09123456780")))
        assertFalse(NumberHistory.matches(n, row(7, "")))
    }

    @Test fun shortNumbersMatchExactly() {
        assertTrue(NumberHistory.matches("112", row(1, "112")))
        assertFalse(NumberHistory.matches("112", row(2, "1120")))
        assertFalse(NumberHistory.matches("112", row(3, "09121234112")))
    }

    @Test fun privateNumbers() {
        assertTrue(NumberHistory.isPrivate(""))
        assertTrue(NumberHistory.isPrivate(null))
        assertTrue(NumberHistory.isPrivate("-1"))
        assertTrue(NumberHistory.isPrivate("-2"))
        assertFalse(NumberHistory.isPrivate("112"))
        assertFalse(NumberHistory.isPrivate("*123#"))
        assertFalse(NumberHistory.matches("", row(1, "")))
        assertFalse(NumberHistory.matches("-1", row(1, "-1")))
    }

    @Test fun deleteTakesWholeHistoryNotJustTheGroup() {
        val group = CallGroup(listOf(e(10, "09123456789"), e(9, "09123456789")))
        val all = listOf(
            row(10, "09123456789"), row(9, "09123456789"), row(5, "+989123456789"),
            row(3, "0912 345 6789"), row(4, "02188776655"), row(2, ""),
        )
        assertEquals(listOf(10L, 9L, 5L, 3L), NumberHistory.idsToDelete(group, all))
    }

    @Test fun privateDeletesOnlyItsGroup() {
        val group = CallGroup(listOf(e(8, ""), e(7, "")))
        val all = listOf(row(8, ""), row(7, ""), row(2, ""), row(1, "-1"))
        assertEquals(listOf(8L, 7L), NumberHistory.idsToDelete(group, all))
    }

    @Test fun fullHistoryNewestFirst() {
        val group = CallGroup(listOf(e(5, "09123456789", date = 500)))
        val all = listOf(e(1, "+989123456789", date = 100), e(5, "09123456789", date = 500), e(3, "0912 345 6789", date = 300), e(2, "0215555", date = 200))
        assertEquals(listOf(5L, 3L, 1L), NumberHistory.historyFor(group, all).map { it.id })
        val priv = CallGroup(listOf(e(9, "", date = 900), e(8, "", date = 800)))
        assertEquals(listOf(9L, 8L), NumberHistory.historyFor(priv, all + e(7, "", date = 700)).map { it.id })
    }
}
