package com.neondialer.app.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneFormatTest {
    @Test fun persianDigitsAreConverted() {
        assertEquals("09123456789", PhoneFormat.toLatinDigits("۰۹۱۲۳۴۵۶۷۸۹"))
        assertEquals("0912", PhoneFormat.toLatinDigits("٠٩١٢"))
        assertEquals("۱:۰۵", PhoneFormat.toPersianDigits("1:05"))
    }

    @Test fun normalizeKeepsDialableChars() {
        assertEquals("+989123456789", PhoneFormat.normalize(" +98 (912) 345-6789 "))
        assertEquals("*123#", PhoneFormat.normalize("*123#"))
        assertEquals("0912,1", PhoneFormat.normalize("0912,1"))
        assertEquals("98912", PhoneFormat.normalize("98+912"))
        assertEquals("09123456789", PhoneFormat.normalize("۰۹۱۲ ۳۴۵ ۶۷۸۹"))
    }

    @Test fun formatsIranianNumbers() {
        assertEquals("0912 345 6789", PhoneFormat.format("09123456789"))
        assertEquals("+98 912 345 6789", PhoneFormat.format("+989123456789"))
        assertEquals("+98 912 345 6789", PhoneFormat.format("00989123456789"))
        assertEquals("021 1234 5678", PhoneFormat.format("02112345678"))
        assertEquals("+98 21 1234 5678", PhoneFormat.format("+982112345678"))
    }

    @Test fun formatsNanpAndFallsBack() {
        assertEquals("+1 415 555 0100", PhoneFormat.format("+14155550100"))
        assertEquals("+4930123456", PhoneFormat.format("+49 30 123456"))
        assertEquals("*140#", PhoneFormat.format("*140#"))
        assertEquals("110", PhoneFormat.format("110"))
        assertEquals("", PhoneFormat.format(null))
        assertEquals("", PhoneFormat.format("  "))
    }

    @Test fun sameNumberAcrossFormats() {
        assertTrue(PhoneFormat.sameNumber("+989123456789", "09123456789"))
        assertTrue(PhoneFormat.sameNumber("00989123456789", "0912 345 6789"))
        assertTrue(PhoneFormat.sameNumber("110", "110"))
        assertFalse(PhoneFormat.sameNumber("110", "115"))
        assertFalse(PhoneFormat.sameNumber("09123456789", "09123456788"))
        assertFalse(PhoneFormat.sameNumber(null, "1"))
    }

    @Test fun durations() {
        assertEquals("0:00", PhoneFormat.formatDuration(0))
        assertEquals("0:07", PhoneFormat.formatDuration(7))
        assertEquals("12:34", PhoneFormat.formatDuration(754))
        assertEquals("1:02:03", PhoneFormat.formatDuration(3723))
        assertEquals("0:00", PhoneFormat.formatDuration(-5))
    }

    @Test fun durationsIgnoreDefaultLocale() {
        val old = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("fa-IR"))
            assertEquals("1:05", PhoneFormat.formatDuration(65))
        } finally {
            java.util.Locale.setDefault(old)
        }
    }

    @Test fun initials() {
        assertEquals("S", PhoneFormat.initial("saeed"))
        assertEquals("س", PhoneFormat.initial("سعید"))
        assertEquals("#", PhoneFormat.initial("0912"))
        assertEquals("آ", PhoneFormat.initial("آرش"))
        assertEquals("ا", PhoneFormat.indexLetter("آرش"))
        assertEquals("ک", PhoneFormat.indexLetter("كاظم"))
        assertEquals("#", PhoneFormat.initial(null))
    }

    @Test fun persianNameOrder() {
        val names = listOf("Zed", "پریسا", "ژاله", "بابک", "1Ali", "گلاره", "زهرا", "کاوه", "چکاوک", "جواد", "alex")
        val sorted = names.sortedWith(PhoneFormat.nameComparator())
        assertEquals(listOf("بابک", "پریسا", "جواد", "چکاوک", "زهرا", "ژاله", "کاوه", "گلاره", "alex", "Zed", "1Ali"), sorted)
    }

    @Test fun persianAlphabetIsExplicit() {
        // the whole alphabet in dictionary order, shuffled then sorted back
        val letters = PhoneFormat.PERSIAN_ALPHABET.map { it.toString() }
        assertEquals(letters, letters.shuffled(java.util.Random(7)).sortedWith(PhoneFormat.nameComparator()))
        assertEquals(32, letters.size)
    }

    @Test fun arabicVariantsFoldOntoPersianLetters() {
        val cmp = PhoneFormat.nameComparator()
        // Arabic kaf / yeh sort exactly like Persian ک / ی
        assertTrue(cmp.compare("كاظم", "کامران") < 0 && cmp.compare("کاظم", "کامران") < 0)
        assertTrue(cmp.compare("كاظم", "گلی") < 0) // ك (=ک) before گ
        assertTrue(cmp.compare("علي", "علیرضا") < 0)
        // آ / أ / إ sort with ا, before ب
        val sorted = listOf("بهار", "أحمد", "آرش", "اکبر", "إيمان").sortedWith(cmp)
        assertEquals("بهار", sorted.last())
        assertTrue(cmp.compare("ژیلا", "سارا") < 0) // ژ before س
        assertTrue(cmp.compare("یاسمن", "Adam") < 0) // Persian before Latin
        assertTrue(cmp.compare("Émile", "Fred") < 0) // accents folded
        assertTrue(cmp.compare("zoe", "#1") < 0) // symbols last
    }

    @Test fun indexLettersFollowTheComparator() {
        assertEquals("ا", PhoneFormat.indexLetter("أحمد"))
        assertEquals("ی", PhoneFormat.indexLetter("يوسف"))
        assertEquals("E", PhoneFormat.indexLetter("émile"))
        assertEquals("#", PhoneFormat.indexLetter("+98912"))
        val names = listOf("گلاره", "كاوه", "Zed", "بابک", "پریسا", "9Lives", "آرش")
        val cmp = PhoneFormat.nameComparator()
        val headers = names.sortedWith(cmp).map { PhoneFormat.indexLetter(it) }.distinct()
        assertEquals(listOf("ا", "ب", "پ", "ک", "گ", "Z", "#"), headers)
        assertEquals(headers, headers.sortedWith(cmp))
    }
}
