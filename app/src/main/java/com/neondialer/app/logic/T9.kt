package com.neondialer.app.logic

/**
 * T9 (ITU E.161) matching for Latin and Persian names.
 * Persian follows the E.161 Arabic layout extended with the Persian-only letters
 * (پ چ ژ گ ک ی) on the key of their base letter.
 */
object T9 {

    private val keyLetters: Map<Char, String> = mapOf(
        '2' to "abcب پ ت ث ة",
        '3' to "defا آ أ إ ء ئ ؤ",
        '4' to "ghiس ش ص ض",
        '5' to "jklد ذ ر ز ژ",
        '6' to "mnoج چ ح خ",
        '7' to "pqrsن ه و ی ي",
        '8' to "tuvف ق ک ك گ ل م",
        '9' to "wxyzط ظ ع غ",
    )

    private val charToDigit: Map<Char, Char> = buildMap {
        for ((digit, letters) in keyLetters) {
            for (c in letters) if (c != ' ') put(c, digit)
        }
    }

    /** Letters shown under each key, per language. */
    fun lettersFor(digit: Char, persian: Boolean): String = when (digit) {
        '0' -> "+"
        '1' -> ""
        else -> if (persian) persianLabel[digit].orEmpty() else latinLabel[digit].orEmpty()
    }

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
        if (c in '0'..'9') return c
        val p = PhoneFormat.toLatinDigits(c.toString()).firstOrNull() ?: c
        if (p in '0'..'9') return p
        return charToDigit[c.lowercaseChar()]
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
