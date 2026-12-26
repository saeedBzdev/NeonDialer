package com.neondialer.app.logic

import com.neondialer.app.data.Contact

/**
 * 1.5.0: local, display-only spam & unknown heuristics for the Recents list.
 * Nothing here ever blocks or rejects a call — it only drives labels and the list filter.
 */
object SpamFilter {

    /** Missed-call window and threshold for the "Spam?" badge. */
    const val WINDOW_MS = 24 * 60 * 60 * 1000L
    const val SPAM_THRESHOLD = 3

    /**
     * Unknown caller: no matching contact and no cached name from the call log — blank, private,
     * withheld or a number that is not in the contacts.
     */
    fun isUnknown(number: String, contact: Contact?, logName: String? = null): Boolean =
        contact == null && logName.isNullOrBlank()

    /** Missed calls of [number] inside the last [WINDOW_MS] (derived from the call log itself). */
    fun missedCallsIn24h(calls: List<CallEntry>, number: String, nowMs: Long): Int {
        if (NumberHistory.isPrivate(number)) return 0
        val n = number.trim()
        return calls.count {
            it.type == CallType.MISSED && nowMs - it.date <= WINDOW_MS &&
                (it.number.trim() == n || PhoneFormat.sameNumber(it.number, n))
        }
    }

    /** The "Spam?" badge: [SPAM_THRESHOLD] or more missed calls within 24 h. */
    fun isSpam(calls: List<CallEntry>, number: String, nowMs: Long): Boolean =
        missedCallsIn24h(calls, number, nowMs) >= SPAM_THRESHOLD
}
