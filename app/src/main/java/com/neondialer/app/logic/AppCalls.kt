package com.neondialer.app.logic

import java.util.Locale

/**
 * 1.3.5: one action of the profile sheet: a video call in a messaging app (its
 * ContactsContract.Data row), the carrier video call (ViLTE, Telecom), or "WhatsApp" (opens the
 * person's chat: their WhatsApp profile Data row, else https://wa.me/<digits> in the WhatsApp app).
 * Pure data: the activity resolves the app label / icon and starts it.
 */
data class VideoCallOption(
    val kind: Kind,
    /** App name ("WhatsApp") or the carrier option's label. */
    val label: String,
    /** Package of the app that opens the Data row / the wa.me link (null for the carrier video call or when unknown). */
    val packageName: String?,
    /** MIME type of the Data row (null for the carrier video call and the wa.me fallback). */
    val mimeType: String?,
    /** ContactsContract.Data._ID (0 for the carrier video call and the wa.me fallback). */
    val dataId: Long,
    /** Second line: the row's own text ("Video call +1 555 0101") or the number to call. */
    val detail: String? = null,
    /** Number for the carrier video call (and Google Meet's tel: fallback); international digits for WhatsApp (wa.me). */
    val number: String? = null,
) {
    enum class Kind { APP_VIDEO, CARRIER_VIDEO, WHATSAPP }

    val key: String get() = "${kind.name}:${packageName.orEmpty()}:$dataId:${number.orEmpty()}"
}

/** One raw Data row of a contact, as read from ContactsContract.Data. */
data class AppDataRow(val id: Long, val mimeType: String, val accountType: String?, val data1: String?, val data3: String?)

/** 1.3.5: what the profile sheet offers for one contact / number: the video-call choices and the WhatsApp action. */
data class AppTargets(val video: List<VideoCallOption>, val whatsApp: VideoCallOption?)

/**
 * 1.3.5: which contact Data rows are app video calls / the WhatsApp voice call. The MIME types are
 * the ones the apps register in their contacts sync adapters (and in the VIEW intent filters of the
 * activity that places the call); unknown apps are recognised by a "video" call MIME type of their
 * own. A row is listed when it exists for the contact (the app wrote it, so it is installed); no
 * resolve check gates it, the launch itself falls back gracefully.
 */
object AppCalls {
    const val MIME_WHATSAPP_VIDEO = "vnd.android.cursor.item/vnd.com.whatsapp.video.call"
    const val MIME_WHATSAPP_VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"
    const val MIME_WHATSAPP_BUSINESS_VIDEO = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.video.call"
    const val MIME_WHATSAPP_BUSINESS_VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.voip.call"
    /** WhatsApp's "Message" row: VIEW on it opens the person's chat (what Google Contacts does). */
    const val MIME_WHATSAPP_PROFILE = "vnd.android.cursor.item/vnd.com.whatsapp.profile"
    const val MIME_WHATSAPP_BUSINESS_PROFILE = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.profile"
    const val PKG_WHATSAPP = "com.whatsapp"
    const val PKG_WHATSAPP_BUSINESS = "com.whatsapp.w4b"
    const val MIME_TELEGRAM_VIDEO = "vnd.android.cursor.item/vnd.org.telegram.messenger.android.call.video"
    const val MIME_SIGNAL_VIDEO = "vnd.android.cursor.item/vnd.org.thoughtcrime.securesms.videocall"
    /** Google Meet (formerly Duo, "tachyon"): its row is the reachable number; AOSP Contacts calls it as video. */
    const val MIME_MEET = "vnd.android.cursor.item/com.google.android.apps.tachyon.phone"
    /** Meet's own call action (AOSP QuickContact), used when VIEW on the row does not resolve. */
    const val ACTION_MEET_CALL = "com.google.android.apps.tachyon.action.CALL"

    /** Known app video-call MIME types, in the order they are listed. */
    val KNOWN_VIDEO = listOf(
        MIME_WHATSAPP_VIDEO, MIME_WHATSAPP_BUSINESS_VIDEO, MIME_TELEGRAM_VIDEO, MIME_SIGNAL_VIDEO, MIME_MEET,
    )

    /** Known packages (for the Android 11+ <queries> list and a stable order). */
    val KNOWN_PACKAGES = listOf(
        "com.whatsapp", "com.whatsapp.w4b", "org.telegram.messenger", "org.telegram.messenger.web", "org.thoughtcrime.securesms",
        "com.google.android.apps.tachyon", "com.viber.voip", "im.thebot.messenger", "com.imo.android.imoim", "com.skype.raider",
    )

    private const val ITEM_PREFIX = "vnd.android.cursor.item/"
    private val VIDEO_CALL_RE = Regex("""video[._-]?call|call[._-]?video""")

    /** Android's own data kinds (phone, email, name, …) are never app call actions. */
    fun isStandardKind(mime: String): Boolean =
        mime.startsWith("vnd.android.cursor.item/") && !mime.substringAfter(ITEM_PREFIX).contains('.')

    /** True for a MIME type that starts a video call in some app (known ones, or "video" in an app's own type). */
    fun isVideoMime(mime: String?): Boolean {
        val m = mime?.trim()?.lowercase(Locale.ROOT) ?: return false
        if (m in KNOWN_VIDEO) return true
        if (!m.startsWith(ITEM_PREFIX) || isStandardKind(m)) return false
        val tail = m.substringAfter(ITEM_PREFIX)
        // e.g. "….video.call", "….call.video", "….videocall", "…_video_call" (not "video_message")
        return VIDEO_CALL_RE.containsMatchIn(tail)
    }

    /** The app a known MIME type belongs to (for the label / icon when no activity could be listed). */
    fun packageForMime(mime: String?): String? = when (mime) {
        MIME_WHATSAPP_VIDEO, MIME_WHATSAPP_VOICE, MIME_WHATSAPP_PROFILE -> PKG_WHATSAPP
        MIME_WHATSAPP_BUSINESS_VIDEO, MIME_WHATSAPP_BUSINESS_VOICE, MIME_WHATSAPP_BUSINESS_PROFILE -> PKG_WHATSAPP_BUSINESS
        MIME_TELEGRAM_VIDEO -> "org.telegram.messenger"
        MIME_SIGNAL_VIDEO -> "org.thoughtcrime.securesms"
        MIME_MEET -> "com.google.android.apps.tachyon"
        else -> null
    }

    fun profileMimeFor(pkg: String): String =
        if (pkg == PKG_WHATSAPP_BUSINESS) MIME_WHATSAPP_BUSINESS_PROFILE else MIME_WHATSAPP_PROFILE

    /** Rows of one contact that are app video calls, one per (app, row), known apps first. */
    fun videoRows(rows: List<AppDataRow>): List<AppDataRow> =
        rows.filter { isVideoMime(it.mimeType) }
            .distinctBy { it.id }
            .sortedWith(compareBy({ KNOWN_VIDEO.indexOf(it.mimeType).let { i -> if (i < 0) Int.MAX_VALUE else i } }, { it.mimeType }, { it.id }))

    /**
     * The contact's WhatsApp "Message" (profile) row for the first installed WhatsApp app
     * ([installed], WhatsApp before Business). With [number] the row of that number wins (a contact
     * with two WhatsApp numbers); else the first one.
     */
    fun whatsAppProfileRow(rows: List<AppDataRow>, installed: List<String>, number: String? = null): Pair<String, AppDataRow>? {
        for (pkg in listOf(PKG_WHATSAPP, PKG_WHATSAPP_BUSINESS).filter { it in installed }) {
            val mine = rows.filter { it.mimeType == profileMimeFor(pkg) }
            if (mine.isEmpty()) continue
            val pick = number?.let { n -> mine.firstOrNull { r -> PhoneFormat.sameNumber(r.data1?.substringBefore('@'), n) || PhoneFormat.sameNumber(r.data3, n) } }
                ?: mine.first()
            return pkg to pick
        }
        return null
    }

    /** ISO 3166 country -> calling code, for turning a national number into wa.me digits. */
    private val CALLING_CODES = mapOf(
        "IR" to "98", "AF" to "93", "PK" to "92", "IN" to "91", "TR" to "90", "IQ" to "964", "AE" to "971", "SA" to "966",
        "QA" to "974", "KW" to "965", "BH" to "973", "OM" to "968", "JO" to "962", "LB" to "961", "SY" to "963", "EG" to "20",
        "AM" to "374", "AZ" to "994", "GE" to "995", "TJ" to "992", "TM" to "993", "UZ" to "998", "KZ" to "7", "RU" to "7",
        "UA" to "380", "US" to "1", "CA" to "1", "GB" to "44", "IE" to "353", "DE" to "49", "AT" to "43", "CH" to "41",
        "FR" to "33", "BE" to "32", "NL" to "31", "LU" to "352", "IT" to "39", "ES" to "34", "PT" to "351", "SE" to "46",
        "NO" to "47", "DK" to "45", "FI" to "358", "PL" to "48", "CZ" to "420", "GR" to "30", "CY" to "357", "RO" to "40",
        "HU" to "36", "BG" to "359", "RS" to "381", "HR" to "385", "AU" to "61", "NZ" to "64", "JP" to "81", "KR" to "82",
        "CN" to "86", "HK" to "852", "TW" to "886", "SG" to "65", "MY" to "60", "ID" to "62", "TH" to "66", "VN" to "84",
        "PH" to "63", "BD" to "880", "LK" to "94", "NP" to "977", "BR" to "55", "AR" to "54", "MX" to "52", "CO" to "57",
        "CL" to "56", "PE" to "51", "ZA" to "27", "NG" to "234", "KE" to "254", "MA" to "212", "DZ" to "213", "TN" to "216", "IL" to "972",
    )
    /** Countries whose national numbers keep their leading 0 after the country code. */
    private val KEEP_ZERO = setOf("IT", "SM", "VA")

    fun callingCode(countryIso: String?): String? = countryIso?.trim()?.uppercase(Locale.ROOT)?.let { CALLING_CODES[it] }

    /**
     * The number as international digits for https://wa.me/<digits> (no '+'), or null when it is
     * not a valid phone number. "+98 912…", "0098912…" and (country IR) "0912…" all give "98912…".
     * [countryIso]: the SIM / network country, used only for numbers written without a country code.
     */
    fun waDigits(raw: String?, countryIso: String?): String? {
        if (raw.isNullOrBlank()) return null
        val latin = PhoneFormat.toLatinDigits(raw.trim())
        if (latin.any { it == '*' || it == '#' }) return null
        val d = PhoneFormat.digitsOnly(latin)
        if (d.isEmpty()) return null
        val iso = countryIso?.trim()?.uppercase(Locale.ROOT)
        val cc = callingCode(iso)
        val out = when {
            latin.startsWith("+") -> d
            d.startsWith("00") -> d.drop(2)
            cc == null -> if (d.length >= 11 && !d.startsWith("0")) d else null
            cc == "1" -> when {
                d.length == 10 -> "1$d"
                d.length == 11 && d.startsWith("1") -> d
                else -> null
            }
            cc == "7" && d.length == 11 && d.startsWith("8") -> "7" + d.drop(1)
            iso in KEEP_ZERO -> cc + d
            d.startsWith("0") -> cc + d.drop(1)
            d.startsWith(cc) && d.length >= 11 -> d
            else -> cc + d
        } ?: return null
        return out.takeIf { it.length in 8..15 && !it.startsWith("0") }
    }

    /** The same app listed twice for one number (e.g. two raw contacts) is shown once. */
    fun dedupe(options: List<VideoCallOption>): List<VideoCallOption> =
        options.distinctBy { o -> Triple(o.kind, o.packageName, (o.detail ?: o.number ?: o.dataId.toString()).filter { !it.isWhitespace() }) }

    /** Cache key of a profile's targets: the contact (and, from Recents, the number it was opened for), or the bare number. */
    fun targetKey(contactId: Long?, number: String?): String =
        (if (contactId != null) "c:$contactId" else "n") + "|" + PhoneFormat.key(number)

    /** "Video call +1 555 0101" style text from the row: data3 when the app wrote it, else data1 when it is a number. */
    fun detailOf(row: AppDataRow): String? =
        row.data3?.takeIf { it.isNotBlank() }
            ?: row.data1?.takeIf { d -> d.isNotBlank() && PhoneFormat.digitsOnly(d).length >= 5 && !d.contains('@') }
}
