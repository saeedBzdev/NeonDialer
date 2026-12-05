package com.neondialer.app.ui.main

import com.neondialer.app.i18n.Strings
import com.neondialer.app.logic.CallGrouping
import com.neondialer.app.logic.DayBucket
import com.neondialer.app.logic.Jalali
import com.neondialer.app.logic.PhoneFormat
import java.text.SimpleDateFormat
import java.time.ZoneId
import java.util.Date

/** Call-log dates in the UI language, in the Solar Hijri (Jalali) or Gregorian calendar. */
object DateText {

    private fun fmt(pattern: String, epochMs: Long, s: Strings): String =
        runCatching { SimpleDateFormat(pattern, s.lang.locale).format(Date(epochMs)) }.getOrDefault("")

    private fun time(epochMs: Long, s: Strings) = fmt("HH:mm", epochMs, s)

    /** Date only: "14 Azar 1405" / "۱۴ آذر ۱۴۰۵" (Jalali) or "5 Dec 2026" (Gregorian). */
    fun date(epochMs: Long, s: Strings, jalali: Boolean, zone: ZoneId = ZoneId.systemDefault()): String {
        val raw = if (jalali) Jalali.format(Jalali.of(epochMs, zone), s.lang.arabicScript) else fmt("d MMM yyyy", epochMs, s)
        return s.digits(PhoneFormat.toLatinDigits(raw))
    }

    /** Short label for list rows: time today / yesterday, weekday + time this week, else the date. */
    fun short(epochMs: Long, nowMs: Long, s: Strings, jalali: Boolean): String {
        val raw = when (CallGrouping.bucket(epochMs, nowMs)) {
            DayBucket.TODAY, DayBucket.YESTERDAY -> time(epochMs, s)
            DayBucket.THIS_WEEK -> fmt("EEEE", epochMs, s) + " " + time(epochMs, s)
            DayBucket.OLDER -> return date(epochMs, s, jalali)
        }
        return s.digits(PhoneFormat.toLatinDigits(raw))
    }

    /** Full label for the call details sheet: date + time. */
    fun full(epochMs: Long, s: Strings, jalali: Boolean): String =
        date(epochMs, s, jalali) + "  " + s.digits(PhoneFormat.toLatinDigits(time(epochMs, s)))
}
