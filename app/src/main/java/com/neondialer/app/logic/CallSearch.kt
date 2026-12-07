package com.neondialer.app.logic

/**
 * Recents search (1.1.0): matches a call by the contact / cached name or by its number.
 * Persian / Arabic-Indic digits are read as ASCII digits, Arabic letter variants are folded onto
 * the Persian ones (ك→ک, ي→ی …) and case is ignored, so "۰۹۱۲" finds "0912…" and "علي" finds "علی".
 */
object CallSearch {

    /** Lower-cased, digit-normalised, Persian-folded form of [s] used for name matching. */
    fun fold(s: String): String {
        val latin = PhoneFormat.toLatinDigits(s)
        val sb = StringBuilder(latin.length)
        for (c in latin) {
            val n = PhoneFormat.normalizePersianChar(c) ?: continue
            sb.append(n.lowercaseChar())
        }
        return sb.toString().trim()
    }

    /** Pre-folded query: name part + the digits it contains (null = empty query). */
    class Query(raw: String) {
        val text: String = fold(raw)
        val digits: String = PhoneFormat.digitsOnly(raw)
        /** Only digits / phone punctuation: match by number only (not "1" inside a name). */
        val numeric: Boolean = text.isNotEmpty() && text.all { it.isDigit() || it in "+-() " }
        val isEmpty: Boolean get() = text.isEmpty()
    }

    /** True when [number] or any of [names] matches [q]. */
    fun matches(q: Query, number: String, vararg names: String?): Boolean {
        if (q.isEmpty) return true
        if (q.digits.isNotEmpty() && PhoneFormat.digitsOnly(number).contains(q.digits)) return true
        if (q.numeric) return false
        return names.any { it != null && fold(it).contains(q.text) }
    }

    /** Filters [calls]; [nameOf] resolves the contact name of a number (null = not a contact). */
    fun filter(calls: List<CallEntry>, query: String, nameOf: (String) -> String?): List<CallEntry> {
        val q = Query(query)
        if (q.isEmpty) return calls
        // one contact lookup per distinct number, not per call
        val cache = HashMap<String, String?>()
        return calls.filter { c ->
            val contact = if (c.number.isBlank()) null else cache.getOrPut(c.number) { nameOf(c.number) }
            matches(q, c.number, contact, c.name)
        }
    }
}
