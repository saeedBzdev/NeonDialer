package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallSearchTest {
    private fun call(id: Long, number: String, name: String? = null) =
        CallEntry(id = id, number = number, name = name, type = CallType.INCOMING, date = id, durationSec = 0)

    private val calls = listOf(
        call(1, "09123456789", "علي رضايي"),
        call(2, "+98 935 111 2222"),
        call(3, "02188776655", "Sara Smith"),
        call(4, ""),
    )

    @Test fun emptyQueryKeepsAll() = assertEquals(calls, CallSearch.filter(calls, "  ") { null })

    @Test fun persianDigitsMatchLatinNumber() {
        assertEquals(listOf(1L), CallSearch.filter(calls, "۰۹۱۲") { null }.map { it.id })
        assertEquals(listOf(2L), CallSearch.filter(calls, "۹۳۵ ۱۱۱") { null }.map { it.id })
    }

    @Test fun latinDigitsMatch() = assertEquals(listOf(3L), CallSearch.filter(calls, "8877") { null }.map { it.id })

    @Test fun arabicLetterVariantsFolded() {
        // query typed with Persian ی / no ZWNJ finds the cached Arabic-ي name
        assertEquals(listOf(1L), CallSearch.filter(calls, "علی") { null }.map { it.id })
    }

    @Test fun caseInsensitiveName() = assertEquals(listOf(3L), CallSearch.filter(calls, "sara") { null }.map { it.id })

    @Test fun contactNameUsed() {
        val r = CallSearch.filter(calls, "mom") { n -> if (n.startsWith("+98 935")) "Mom" else null }
        assertEquals(listOf(2L), r.map { it.id })
    }

    @Test fun numericQueryDoesNotMatchNames() {
        assertFalse(CallSearch.matches(CallSearch.Query("12"), "555", "Room 12"))
        assertTrue(CallSearch.matches(CallSearch.Query("55"), "555", null))
    }
}
