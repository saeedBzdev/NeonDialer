package com.neondialer.app.logic

/**
 * Pure (Android-free) phone number helpers so they can be unit-tested on the JVM.
 */
object PhoneFormat {

    private const val PERSIAN_DIGITS = "۰۱۲۳۴۵۶۷۸۹"
    private const val ARABIC_DIGITS = "٠١٢٣٤٥٦٧٨٩"

    /** Converts Persian (U+06F0..) and Arabic-Indic (U+0660..) digits to ASCII digits. */
    fun toLatinDigits(s: String): String {
        val sb = StringBuilder(s.length)
        for (c in s) {
            val p = PERSIAN_DIGITS.indexOf(c)
            val a = ARABIC_DIGITS.indexOf(c)
            sb.append(
                when {
                    p >= 0 -> '0' + p
                    a >= 0 -> '0' + a
                    else -> c
                }
            )
        }
        return sb.toString()
    }

    /** Converts ASCII digits to Persian digits (used for durations / dates in the fa UI). */
    fun toPersianDigits(s: String): String {
        val sb = StringBuilder(s.length)
        for (c in s) sb.append(if (c in '0'..'9') PERSIAN_DIGITS[c - '0'] else c)
        return sb.toString()
    }

    /**
     * Keeps only dialable characters: digits, '*', '#', ',' ';' (pause / wait) and a single
     * leading '+'. Persian/Arabic digits are converted. A leading "00" is kept as typed.
     */
    fun normalize(raw: String): String {
        val latin = toLatinDigits(raw.trim())
        val sb = StringBuilder()
        for (c in latin) {
            when {
                c in '0'..'9' || c == '*' || c == '#' || c == ',' || c == ';' -> sb.append(c)
                c == '+' && sb.isEmpty() -> sb.append(c)
            }
        }
        return sb.toString()
    }

    /** Digits only (no '+', '*', '#'). */
    fun digitsOnly(raw: String): String = toLatinDigits(raw).filter { it in '0'..'9' }

    /**
     * True when two numbers very likely refer to the same line, e.g. "+98 912 345 6789",
     * "00989123456789" and "09123456789". Compares the trailing 10 digits when both are long
     * enough, otherwise requires an exact digit match.
     */
    fun sameNumber(a: String?, b: String?): Boolean {
        if (a == null || b == null) return false
        val da = digitsOnly(a)
        val db = digitsOnly(b)
        if (da.isEmpty() || db.isEmpty()) return normalize(a) == normalize(b) && normalize(a).isNotEmpty()
        if (da.length >= 10 && db.length >= 10) return da.takeLast(10) == db.takeLast(10)
        return da == db
    }

    /** A stable key for grouping / de-duplicating numbers. */
    fun key(raw: String?): String {
        if (raw == null) return ""
        val d = digitsOnly(raw)
        return if (d.length >= 10) d.takeLast(10) else normalize(raw)
    }

    /**
     * Human friendly formatting. Handles Iranian mobile/landline numbers and NANP (+1)
     * numbers; anything else is returned normalized (never loses characters the user typed
     * except separators).
     */
    fun format(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        val n = normalize(raw)
        if (n.isEmpty()) return raw.trim()
        if (n.any { it == '*' || it == '#' || it == ',' || it == ';' }) return n
        val intl = when {
            n.startsWith("+") -> n.substring(1)
            n.startsWith("00") -> n.substring(2)
            else -> null
        }
        if (intl != null) {
            if (intl.startsWith("98") && intl.length == 12) {
                val r = intl.substring(2)
                return if (r.startsWith("9")) "+98 ${r.substring(0, 3)} ${r.substring(3, 6)} ${r.substring(6)}"
                else "+98 ${r.substring(0, 2)} ${r.substring(2, 6)} ${r.substring(6)}"
            }
            if (intl.startsWith("1") && intl.length == 11) {
                val r = intl.substring(1)
                return "+1 ${r.substring(0, 3)} ${r.substring(3, 6)} ${r.substring(6)}"
            }
            return n
        }
        if (n.length == 11 && n.startsWith("09")) {
            return "${n.substring(0, 4)} ${n.substring(4, 7)} ${n.substring(7)}"
        }
        if (n.length == 11 && n.startsWith("0")) {
            return "${n.substring(0, 3)} ${n.substring(3, 7)} ${n.substring(7)}"
        }
        return n
    }

    /** "0:07", "12:34", "1:02:03" */
    fun formatDuration(totalSeconds: Long): String {
        val s = if (totalSeconds < 0) 0 else totalSeconds
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) String.format(java.util.Locale.ROOT, "%d:%02d:%02d", h, m, sec) else String.format(java.util.Locale.ROOT, "%d:%02d", m, sec)
    }

    /** First "letter" for an avatar / alphabet index. Digits and symbols map to '#'. */
    fun initial(name: String?): String {
        val t = name?.trim().orEmpty()
        if (t.isEmpty()) return "#"
        val c = t.first()
        return if (c.isLetter()) c.uppercaseChar().toString() else "#"
    }

    /** Persian alphabet in dictionary order (the 32 letters). */
    const val PERSIAN_ALPHABET = "ابپتثجچحخدذرزژسشصضطظعغفقکگلمنوهی"

    /**
     * Folds Arabic-script variants onto the Persian letter they are filed under:
     * ك→ک, ي/ى/ئ→ی, آ/أ/إ/ٱ→ا, ة/ۀ→ه, ؤ→و. Diacritics, tatweel and ZWNJ are dropped.
     */
    fun normalizePersianChar(c: Char): Char? = when (c) {
        '\u0643' -> 'ک' // Arabic kaf
        '\u064A', '\u0649', '\u0626', '\u06CC' -> 'ی'
        '\u0622', '\u0623', '\u0625', '\u0671' -> 'ا'
        '\u0629', '\u06C0' -> 'ه'
        '\u0624' -> 'و'
        '\u0640', '\u200C', '\u200D' -> null // tatweel, ZWNJ, ZWJ
        in '\u064B'..'\u065F', '\u0670' -> null // harakat
        else -> c
    }

    private fun foldLatin(c: Char): Char {
        val base = java.text.Normalizer.normalize(c.toString(), java.text.Normalizer.Form.NFD)
            .firstOrNull { Character.getType(it) != Character.NON_SPACING_MARK.toInt() } ?: c
        return base.lowercaseChar()
    }

    /** Sort key of one character: group (space, Persian, other Arabic script, Latin, digit, symbol) then rank. */
    private fun charKey(c: Char): Long {
        if (c == ' ') return 0L
        val p = PERSIAN_ALPHABET.indexOf(c)
        if (p >= 0) return (1L shl 32) + p
        if (c in '\u0600'..'\u06FF' || c in '\u0750'..'\u077F' || c in '\uFB50'..'\uFDFF' || c in '\uFE70'..'\uFEFF') {
            return (2L shl 32) + c.code
        }
        if (c.isLetter()) {
            val f = foldLatin(c)
            return if (f in 'a'..'z') (3L shl 32) + (f - 'a') else (4L shl 32) + f.code
        }
        val d = toLatinDigits(c.toString()).firstOrNull() ?: c
        if (d in '0'..'9') return (5L shl 32) + (d - '0')
        return (6L shl 32) + c.code
    }

    private fun sortKey(s: String): LongArray {
        val out = ArrayList<Long>(s.length)
        for (raw in s.trim()) {
            val c = normalizePersianChar(raw) ?: continue
            out += charKey(c)
        }
        return out.toLongArray()
    }

    /**
     * Name ordering for contact lists with an explicit Persian alphabet ranking
     * (ا ب پ ت ث ج چ ح خ د ذ ر ز ژ س ش ص ض ط ظ ع غ ف ق ک گ ل م ن و ه ی), Arabic variants folded
     * (ك ي ى آ أ إ), other Arabic-script letters (Urdu/Pashto) after ی, then Latin (case- and
     * accent-insensitive), then names starting with digits or symbols. Ties fall back to the raw text.
     */
    fun nameComparator(): Comparator<String> = Comparator { a, b ->
        val ka = sortKey(a)
        val kb = sortKey(b)
        val n = minOf(ka.size, kb.size)
        for (i in 0 until n) {
            if (ka[i] != kb[i]) return@Comparator ka[i].compareTo(kb[i])
        }
        if (ka.size != kb.size) ka.size.compareTo(kb.size) else a.compareTo(b)
    }

    /**
     * Section letter for the contacts alphabet index, consistent with [nameComparator]:
     * Arabic variants fold onto their Persian letter, Latin is upper-cased without accents,
     * digits and symbols map to '#'.
     */
    fun indexLetter(name: String?): String {
        val t = name?.trim().orEmpty()
        val c = t.firstNotNullOfOrNull { normalizePersianChar(it) } ?: return "#"
        if (!c.isLetter()) return "#"
        if (c in '\u0600'..'\u06FF' || c in '\u0750'..'\u077F') return c.toString()
        return foldLatin(c).uppercaseChar().toString()
    }
}
