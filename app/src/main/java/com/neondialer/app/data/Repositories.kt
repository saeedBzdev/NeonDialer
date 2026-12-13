package com.neondialer.app.data

import android.Manifest
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.BlockedNumberContract
import android.provider.CallLog
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.neondialer.app.logic.CallEntry
import com.neondialer.app.logic.CallGroup
import com.neondialer.app.logic.NumberHistory
import com.neondialer.app.logic.PhoneFormat

data class PhoneItem(val number: String, val type: Int, val label: String?)

data class Contact(
    val id: Long,
    val lookupKey: String?,
    val name: String,
    val starred: Boolean,
    val photoUri: String?,
    val phones: List<PhoneItem>,
) {
    val primaryNumber: String? get() = phones.firstOrNull()?.number
}

fun Context.hasPerm(p: String) = ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED

object ContactsRepository {

    fun load(context: Context): List<Contact> {
        if (!context.hasPerm(Manifest.permission.READ_CONTACTS)) return emptyList()
        val cr = context.contentResolver
        val byId = LinkedHashMap<Long, Contact>()
        val proj = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.LOOKUP_KEY,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.STARRED,
            ContactsContract.CommonDataKinds.Phone.PHOTO_THUMBNAIL_URI,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
            ContactsContract.CommonDataKinds.Phone.TYPE,
            ContactsContract.CommonDataKinds.Phone.LABEL,
        )
        runCatching {
            cr.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI, proj, null, null,
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY + " COLLATE LOCALIZED ASC",
            )?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getLong(0)
                    val number = c.getString(5) ?: continue
                    val phone = PhoneItem(number, c.getInt(6), c.getString(7))
                    val existing = byId[id]
                    if (existing == null) {
                        byId[id] = Contact(
                            id = id,
                            lookupKey = c.getString(1),
                            name = c.getString(2) ?: number,
                            starred = c.getInt(3) == 1,
                            photoUri = c.getString(4),
                            phones = listOf(phone),
                        )
                    } else if (existing.phones.none { PhoneFormat.sameNumber(it.number, number) }) {
                        byId[id] = existing.copy(phones = existing.phones + phone)
                    }
                }
            }
        }
        val cmp = PhoneFormat.nameComparator()
        return byId.values.sortedWith { a, b -> cmp.compare(a.name, b.name) }
    }

    fun setStarred(context: Context, contactId: Long, starred: Boolean): Boolean = runCatching {
        val v = ContentValues().apply { put(ContactsContract.Contacts.STARRED, if (starred) 1 else 0) }
        context.contentResolver.update(
            ContactsContract.Contacts.CONTENT_URI, v, ContactsContract.Contacts._ID + "=?", arrayOf(contactId.toString()),
        ) > 0
    }.getOrDefault(false)

    /**
     * Deletes the contact (all its raw contacts) from the device. Uses the lookup URI first (stable
     * even if the aggregate id changed since the list was loaded), then RawContacts by contact id.
     * Needs WRITE_CONTACTS; returns false instead of throwing.
     */
    fun delete(context: Context, contact: Contact): Boolean {
        if (!context.hasPerm(Manifest.permission.WRITE_CONTACTS)) return false
        val cr = context.contentResolver
        val byLookup = runCatching {
            if (contact.lookupKey != null) {
                val uri = ContactsContract.Contacts.getLookupUri(contact.id, contact.lookupKey)
                val resolved = ContactsContract.Contacts.lookupContact(cr, uri)
                if (resolved != null) cr.delete(resolved, null, null) else 0
            } else 0
        }.getOrDefault(0)
        if (byLookup > 0) return true
        return runCatching {
            cr.delete(
                ContactsContract.RawContacts.CONTENT_URI,
                ContactsContract.RawContacts.CONTACT_ID + "=?", arrayOf(contact.id.toString()),
            ) > 0
        }.getOrDefault(false)
    }

    data class Lookup(val name: String?, val photoUri: String?)

    /** Caller-ID lookup used by the in-call screen and notifications. */
    fun lookup(context: Context, number: String?): Lookup? {
        if (number.isNullOrBlank() || !context.hasPerm(Manifest.permission.READ_CONTACTS)) return null
        return runCatching {
            val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(
                uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME, ContactsContract.PhoneLookup.PHOTO_URI), null, null, null,
            )?.use { c -> if (c.moveToFirst()) Lookup(c.getString(0), c.getString(1)) else null }
        }.getOrNull()
    }

    fun contactUri(c: Contact): Uri =
        if (c.lookupKey != null) ContactsContract.Contacts.getLookupUri(c.id, c.lookupKey)
        else Uri.withAppendedPath(ContactsContract.Contacts.CONTENT_URI, c.id.toString())
}

object CallLogRepository {

    fun load(context: Context, limit: Int = 500): List<CallEntry> {
        if (!context.hasPerm(Manifest.permission.READ_CALL_LOG)) return emptyList()
        val out = ArrayList<CallEntry>()
        val proj = arrayOf(
            CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE,
            CallLog.Calls.DATE, CallLog.Calls.DURATION, CallLog.Calls.CACHED_PHOTO_URI,
            CallLog.Calls.PHONE_ACCOUNT_ID, CallLog.Calls.NEW,
        )
        runCatching {
            val uri = CallLog.Calls.CONTENT_URI.buildUpon()
                .appendQueryParameter(CallLog.Calls.LIMIT_PARAM_KEY, limit.toString()).build()
            context.contentResolver.query(uri, proj, null, null, CallLog.Calls.DATE + " DESC")?.use { c ->
                while (c.moveToNext()) {
                    out += CallEntry(
                        id = c.getLong(0),
                        number = c.getString(1).orEmpty(),
                        name = c.getString(2),
                        type = c.getInt(3),
                        date = c.getLong(4),
                        durationSec = c.getLong(5),
                        photoUri = c.getString(6),
                        accountId = c.getString(7),
                        isNew = c.getInt(8) == 1,
                    )
                }
            }
        }
        return out
    }

    fun delete(context: Context, ids: List<Long>): Int {
        if (ids.isEmpty() || !context.hasPerm(Manifest.permission.WRITE_CALL_LOG)) return 0
        return runCatching {
            context.contentResolver.delete(
                CallLog.Calls.CONTENT_URI, CallLog.Calls._ID + " IN (" + ids.joinToString(",") + ")", null,
            )
        }.getOrDefault(0)
    }

    /**
     * 1.3.0: deletes the whole history of [group]'s number (every row of the call log, not only the
     * loaded / grouped ones; "+98 912…" and "0912…" match). A private number deletes only the
     * group's rows. Returns the number of deleted rows; 0 on a missing permission or a
     * SecurityException (never throws).
     */
    fun deleteNumberHistory(context: Context, group: CallGroup): Int {
        if (!context.hasPerm(Manifest.permission.WRITE_CALL_LOG)) return 0
        val rows = if (NumberHistory.isPrivate(group.number)) emptyList() else allRows(context)
        val ids = NumberHistory.idsToDelete(group, rows)
        var deleted = 0
        for (chunk in ids.chunked(400)) {
            deleted += try {
                context.contentResolver.delete(
                    CallLog.Calls.CONTENT_URI, CallLog.Calls._ID + " IN (" + chunk.joinToString(",") + ")", null,
                )
            } catch (_: SecurityException) {
                return deleted
            } catch (_: RuntimeException) {
                0
            }
        }
        return deleted
    }

    /**
     * 1.3.0: every call-log entry of [group]'s number (whole log, no limit), newest first; a private
     * number gives only the group's own entries. Never throws.
     */
    fun numberHistory(context: Context, group: CallGroup): List<CallEntry> {
        if (NumberHistory.isPrivate(group.number)) return NumberHistory.historyFor(group, emptyList())
        val all = ArrayList<CallEntry>()
        if (context.hasPerm(Manifest.permission.READ_CALL_LOG)) {
            val proj = arrayOf(
                CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NAME, CallLog.Calls.TYPE,
                CallLog.Calls.DATE, CallLog.Calls.DURATION, CallLog.Calls.CACHED_PHOTO_URI,
                CallLog.Calls.PHONE_ACCOUNT_ID, CallLog.Calls.CACHED_NORMALIZED_NUMBER,
            )
            try {
                context.contentResolver.query(CallLog.Calls.CONTENT_URI, proj, null, null, CallLog.Calls.DATE + " DESC")?.use { c ->
                    while (c.moveToNext()) {
                        val row = NumberHistory.Row(c.getLong(0), c.getString(1), c.getString(8))
                        if (!NumberHistory.matches(group.number, row)) continue
                        all += CallEntry(
                            id = row.id, number = row.number.orEmpty(), name = c.getString(2), type = c.getInt(3),
                            date = c.getLong(4), durationSec = c.getLong(5), photoUri = c.getString(6), accountId = c.getString(7),
                        )
                    }
                }
            } catch (_: SecurityException) {
            } catch (_: RuntimeException) {
            }
        }
        return NumberHistory.historyFor(group, all)
    }

    /** Id, number and normalized number of every call-log row (no limit). */
    private fun allRows(context: Context): List<NumberHistory.Row> {
        if (!context.hasPerm(Manifest.permission.READ_CALL_LOG)) return emptyList()
        val out = ArrayList<NumberHistory.Row>()
        try {
            context.contentResolver.query(
                CallLog.Calls.CONTENT_URI,
                arrayOf(CallLog.Calls._ID, CallLog.Calls.NUMBER, CallLog.Calls.CACHED_NORMALIZED_NUMBER), null, null, null,
            )?.use { c ->
                while (c.moveToNext()) out += NumberHistory.Row(c.getLong(0), c.getString(1), c.getString(2))
            }
        } catch (_: SecurityException) {
        } catch (_: RuntimeException) {
        }
        return out
    }

    fun clearAll(context: Context): Int {
        if (!context.hasPerm(Manifest.permission.WRITE_CALL_LOG)) return 0
        return runCatching { context.contentResolver.delete(CallLog.Calls.CONTENT_URI, null, null) }.getOrDefault(0)
    }

    /** Marks missed calls as seen (clears the "new" flag), as the stock dialer does. */
    fun markMissedRead(context: Context) {
        if (!context.hasPerm(Manifest.permission.WRITE_CALL_LOG)) return
        runCatching {
            val v = ContentValues().apply {
                put(CallLog.Calls.NEW, 0)
                put(CallLog.Calls.IS_READ, 1)
            }
            context.contentResolver.update(
                CallLog.Calls.CONTENT_URI, v,
                CallLog.Calls.TYPE + "=" + CallLog.Calls.MISSED_TYPE + " AND " + CallLog.Calls.NEW + "=1", null,
            )
        }
    }
}

object BlockedRepository {

    fun canBlock(context: Context): Boolean =
        runCatching { BlockedNumberContract.canCurrentUserBlockNumbers(context) }.getOrDefault(false)

    fun isBlocked(context: Context, number: String): Boolean =
        runCatching { BlockedNumberContract.isBlocked(context, number) }.getOrDefault(false)

    fun block(context: Context, number: String): Boolean = runCatching {
        val v = ContentValues().apply { put(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number) }
        context.contentResolver.insert(BlockedNumberContract.BlockedNumbers.CONTENT_URI, v) != null
    }.getOrDefault(false)

    fun unblock(context: Context, number: String): Boolean =
        runCatching { BlockedNumberContract.unblock(context, number) > 0 }.getOrDefault(false)

    fun list(context: Context): List<String> {
        val out = ArrayList<String>()
        runCatching {
            context.contentResolver.query(
                BlockedNumberContract.BlockedNumbers.CONTENT_URI,
                arrayOf(BlockedNumberContract.BlockedNumbers.COLUMN_ORIGINAL_NUMBER), null, null, null,
            )?.use { c -> while (c.moveToNext()) c.getString(0)?.let(out::add) }
        }
        return out
    }
}
