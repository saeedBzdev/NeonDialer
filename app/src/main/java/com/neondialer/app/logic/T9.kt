package com.neondialer.app.logic

/**
 * T9 (ITU E.161) matching for Latin, Turkish, Persian, Arabic-script and other names.
 *
 * Latin letters use the standard E.161 keypad. Turkish letters sit on the key of their base
 * letter (ç → 2, ğ/ı → 4, ö → 6, ş → 7, ü → 8) and every other accented Latin letter is
 * folded to its base letter first (é → e, ñ → n, ł → l, ß → s …), so "Çağrı", "Işık" and
 * "Gökçe" can be typed with plain digits. Persian follows the E.161 Arabic layout extended
 * with the Persian-only letters (پ چ ژ گ ک ی) on the key of their base letter; the same table
 * also covers Urdu/Arabic variants (ٹ ڈ ڑ ں ے ہ ھ) and Arabic-Indic digits.
 */
object T9 {

    private val keyLetters: Map<Char, String> = mapOf(
        '2' to "abcçب پ ت ث ة ٹ ۃ",
        '3' to "deféèêëا آ أ إ ء ئ ؤ",
        '4' to "ghiğışس ش ص ض",
        '5' to "jklد ذ ر ز ژ ڈ ڑ",
        '6' to "mnoöج چ ح خ",
        '7' to "pqrsşن ه و ی ي ى ہ ھ ے ں",
        '8' to "tuvüف ق ک ك گ ل م",
        '9' to "wxyzط ظ ع غ",
    )

    /** Latin letters that Unicode NFD does not decompose to a plain a-z letter. */
    private val foldedLatin: Map<Char, Char> = mapOf(
        'ı' to 'i', 'İ' to 'i', 'i' to 'i', 'ß' to 's', 'ẞ' to 's', 'æ' to 'a', 'Æ' to 'a',
        'ø' to 'o', 'Ø' to 'o', 'œ' to 'o', 'Œ' to 'o', 'ł' to 'l', 'Ł' to 'l', 'đ' to 'd',
        'Đ' to 'd', 'ð' to 'd', 'Ð' to 'd', 'þ' to 't', 'Þ' to 't', 'ħ' to 'h', 'ŋ' to 'n',
        'ſ' to 's',
    )

    private val charToDigit: Map<Char, Char> = buildMap {
        for ((digit, letters) in keyLetters) {
            for (c in letters) if (c != ' ') put(c, digit)
        }
    }

    /**
     * The plain letter an accented / variant character stands for: NFD removes the marks
     * (é → e, ñ → n, ā → a, Arabic harakat → dropped) and the remaining few special Latin
     * letters are mapped by hand. Returns the lower-cased character itself when nothing better exists.
     */
    private fun fold(c: Char): Char {
        val lower = c.lowercaseChar()
        foldedLatin[lower]?.let { return it }
        if (lower.code < 0x80) return lower
        val nfd = java.text.Normalizer.normalize(lower.toString(), java.text.Normalizer.Form.NFD)
        val base = nfd.firstOrNull { it.code < 0x80 && it in 'a'..'z' }
        return base ?: lower
    }

    /** Letters shown under each key, per language. */
    fun lettersFor(digit: Char, persian: Boolean, turkish: Boolean = false): String = when (digit) {
        '0' -> "+"
        '1' -> ""
        else -> when {
            persian -> persianLabel[digit].orEmpty()
            turkish -> turkishLabel[digit].orEmpty()
            else -> latinLabel[digit].orEmpty()
        }
    }

    /** Turkish Q-keyboard letters: the five extra letters follow the E.161 letters of their key. */
    private val turkishLabel = mapOf(
        '2' to "ABCÇ", '3' to "DEF", '4' to "GHIĞİ", '5' to "JKL",
        '6' to "MNOÖ", '7' to "PQRSŞ", '8' to "TUVÜ", '9' to "WXYZ",
    )

    private val latinLabel = mapOf(
        '2' to "ABC", '3' to "DEF", '4' to "GHI", '5' to "JKL",
        '6' to "MNO", '7' to "PQRS", '8' to "TUV", '9' to "WXYZ",
    )
    // Letters separated by thin spaces (U+2009) so long keys (8: six letters) fit the bubble.
    private val persianLabel = mapOf(
        '2' to "ب پ ت ث", '3' to "ا آ ء", '4' to "س ش ص ض", '5' to "د ذ ر ز ژ",
        '6' to "ج چ ح خ", '7' to "ن و ه ی", '8' to "ف ق ک گ ل م", '9' to "ط ظ ع غ",
    ).mapValues { it.value.replace(' ', '\u2009') }

    fun digitFor(c: Char): Char? {
        // Fast paths (no allocation): the hot loop of every keystroke in the keypad and contacts search.
        if (c in '0'..'9') return c
        charToDigit[c]?.let { return it }
        if (c in 'A'..'Z') charToDigit[c.lowercaseChar()]?.let { return it }
        val p = PhoneFormat.toLatinDigits(c.toString()).firstOrNull() ?: c
        if (p in '0'..'9') return p
        val lower = p.lowercaseChar()
        charToDigit[lower]?.let { return it }
        val base = fold(p)
        if (base != lower) charToDigit[base]?.let { return it }
        return null
    }

    /** Converts each word of a name to its key sequence. Unknown characters are dropped. */
    fun wordsToDigits(name: String): List<String> =
        name.split(' ', '-', '_', '.', '\u200c', ',')
            .filter { it.isNotBlank() }
            .map { w -> w.mapNotNull { digitFor(it) }.joinToString("") }
            .filter { it.isNotEmpty() }

    /**
     * Score of a T9 match of [query] (digits) against [name]; null when not matching.
     * Lower is better: 0 = prefix of the first word, 1 = prefix of another word,
     * 2 = matches initials, 3 = matches the name with word boundaries removed.
     */
    fun nameMatchScore(name: String, query: String): Int? {
        val q = PhoneFormat.digitsOnly(query)
        if (q.isEmpty()) return null
        val words = wordsToDigits(name)
        if (words.isEmpty()) return null
        if (words[0].startsWith(q)) return 0
        if (words.drop(1).any { it.startsWith(q) }) return 1
        val initials = words.joinToString("") { it.substring(0, 1) }
        if (q.length > 1 && initials.startsWith(q)) return 2
        val joined = words.joinToString("")
        if (q.length > 1 && joined.startsWith(q)) return 3
        return null
    }

    /**
     * Score for a contact: a number containing the typed digits wins (score 0 for prefix,
     * 4 for a substring), then name matches (score 10 + name score).
     */
    fun contactScore(name: String, numbers: List<String>, query: String): Int? {
        val q = PhoneFormat.digitsOnly(query)
        if (q.isEmpty()) return null
        var best: Int? = null
        for (n in numbers) {
            val d = PhoneFormat.digitsOnly(n)
            val local = if (d.startsWith("98") && d.length == 12) "0" + d.substring(2) else d
            val s = when {
                d.startsWith(q) || local.startsWith(q) -> 0
                d.contains(q) || local.contains(q) -> 4
                else -> null
            }
            if (s != null && (best == null || s < best)) best = s
        }
        val ns = nameMatchScore(name, q)?.let { it + 10 }
        return listOfNotNull(best, ns).minOrNull()
    }

    /** Ranks contacts for the keypad suggestion strip. */
    fun <T> rank(items: List<T>, query: String, limit: Int, name: (T) -> String, numbers: (T) -> List<String>): List<T> =
        items.asSequence()
            .mapNotNull { item -> contactScore(name(item), numbers(item), query)?.let { item to it } }
            .sortedWith(compareBy({ it.second }, { name(it.first) }))
            .take(limit)
            .map { it.first }
            .toList()
}
