package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class T9Test {
    @Test fun latinDigits() {
        assertEquals('7', T9.digitFor('S'))
        assertEquals('2', T9.digitFor('a'))
        assertEquals('9', T9.digitFor('z'))
        assertEquals('5', T9.digitFor('5'))
        assertEquals('3', T9.digitFor('۳'))
        assertNull(T9.digitFor('!'))
    }

    @Test fun persianDigits() {
        // سعید -> س(4) ع(9) ی(7) د(5)
        assertEquals(listOf("4975"), T9.wordsToDigits("سعید"))
        assertEquals('8', T9.digitFor('گ'))
        assertEquals('6', T9.digitFor('چ'))
        assertEquals('5', T9.digitFor('ژ'))
        assertEquals('2', T9.digitFor('پ'))
    }

    @Test fun nameScores() {
        assertEquals(0, T9.nameMatchScore("Saeed Bz", "723"))      // s-a-e
        assertEquals(1, T9.nameMatchScore("Saeed Bz", "29"))       // b-z
        assertEquals(2, T9.nameMatchScore("Saeed Bahrami Zand", "729"))
        assertNull(T9.nameMatchScore("Saeed", "8"))
        assertNull(T9.nameMatchScore("Saeed", ""))
        assertEquals(0, T9.nameMatchScore("سعید رضایی", "49"))
        assertEquals(1, T9.nameMatchScore("سعید رضایی", "54"))
    }

    @Test fun contactScorePrefersNumberPrefix() {
        assertEquals(0, T9.contactScore("Ali", listOf("+989121112233"), "0912"))
        assertEquals(4, T9.contactScore("Ali", listOf("09121112233"), "1112"))
        assertEquals(10, T9.contactScore("Ali", listOf("0935"), "25"))
        assertNull(T9.contactScore("Ali", listOf("0935"), "8"))
    }

    @Test fun rankOrdersByScoreThenName() {
        data class C(val n: String, val p: List<String>)
        val items = listOf(C("Zahra", listOf("0912")), C("Bob", listOf("0912999")), C("Amir", listOf("111")))
        val r = T9.rank(items, "2", 10, { it.n }, { it.p })
        // Bob and Zahra: number contains 2 (4); Amir: name prefix (10)
        assertEquals(listOf("Bob", "Zahra", "Amir"), r.map { it.n })
    }

    @Test fun keyLabels() {
        assertEquals("ABC", T9.lettersFor('2', false))
        assertEquals("+", T9.lettersFor('0', true))
        assertEquals("ب\u2009پ\u2009ت\u2009ث", T9.lettersFor('2', true))
    }
}
