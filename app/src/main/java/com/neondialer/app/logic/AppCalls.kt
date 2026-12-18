package com.neondialer.app.logic

import java.util.Locale

/**
 * 1.3.5: one way to call a contact from the profile sheet: a video call in a messaging app (its
 * ContactsContract.Data row), the carrier video call (ViLTE, Telecom), or the WhatsApp voice call.
 * Pure data: the activity resolves the app label / icon and starts it.
 */
data class VideoCallOption(
    val kind: Kind,
    /** App name ("WhatsApp") or the carrier option's label. */
    val label: String,
    /** Package of the app that opens the Data row (null for the carrier video call). */
    val packageName: String?,
    /** MIME type of the Data row (null for the carrier video call). */
    val mimeType: String?,
    /** ContactsContract.Data._ID (0 for the carrier video call). */
    val dataId: Long,
    /** Second line: the row's own text ("Video call +1 555 0101") or the number to call. */
    val detail: String? = null,
    /** Number for the carrier video call (and Google Meet's tel: fallback). */
    val number: String? = null,
) {
    enum class Kind { APP_VIDEO, CARRIER_VIDEO, APP_VOICE }

    val key: String get() = "${kind.name}:${packageName.orEmpty()}:$dataId:${number.orEmpty()}"
}

/** One raw Data row of a contact, as read from ContactsContract.Data. */
data class AppDataRow(val id: Long, val mimeType: String, val accountType: String?, val data1: String?, val data3: String?)

/**
 * 1.3.5: which contact Data rows are app video calls / the WhatsApp voice call. The MIME types are
 * the ones the apps register in their contacts sync adapters (and in the VIEW intent filters of the
 * activity that places the call); unknown apps are recognised by a "video" call MIME type of their
 * own, and an app only shows up when its activity resolves on the phone (checked by the caller).
 */
object AppCalls {
    const val MIME_WHATSAPP_VIDEO = "vnd.android.cursor.item/vnd.com.whatsapp.video.call"
    const val MIME_WHATSAPP_VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.voip.call"
    const val MIME_WHATSAPP_BUSINESS_VIDEO = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.video.call"
    const val MIME_WHATSAPP_BUSINESS_VOICE = "vnd.android.cursor.item/vnd.com.whatsapp.w4b.voip.call"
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

    fun isWhatsAppVoice(mime: String?): Boolean = mime == MIME_WHATSAPP_VOICE

    /** Rows of one contact that are app video calls, one per (app, row), known apps first. */
    fun videoRows(rows: List<AppDataRow>): List<AppDataRow> =
        rows.filter { isVideoMime(it.mimeType) }
            .distinctBy { it.id }
            .sortedWith(compareBy({ KNOWN_VIDEO.indexOf(it.mimeType).let { i -> if (i < 0) Int.MAX_VALUE else i } }, { it.mimeType }, { it.id }))

    /** The contact's WhatsApp voice-call row, if WhatsApp synced one. */
    fun whatsAppVoiceRow(rows: List<AppDataRow>): AppDataRow? = rows.firstOrNull { isWhatsAppVoice(it.mimeType) }

    /** The same app listed twice for one number (e.g. two raw contacts) is shown once. */
    fun dedupe(options: List<VideoCallOption>): List<VideoCallOption> =
        options.distinctBy { o -> Triple(o.kind, o.packageName, (o.detail ?: o.number ?: o.dataId.toString()).filter { !it.isWhitespace() }) }

    /** What tapping "Video call" does. */
    sealed interface Outcome {
        data object None : Outcome
        data class Direct(val option: VideoCallOption) : Outcome
        data class Choose(val options: List<VideoCallOption>) : Outcome
    }

    fun outcome(options: List<VideoCallOption>): Outcome = when (options.size) {
        0 -> Outcome.None
        1 -> Outcome.Direct(options.first())
        else -> Outcome.Choose(options)
    }

    /** "Video call +1 555 0101" style text from the row: data3 when the app wrote it, else data1 when it is a number. */
    fun detailOf(row: AppDataRow): String? =
        row.data3?.takeIf { it.isNotBlank() }
            ?: row.data1?.takeIf { d -> d.isNotBlank() && PhoneFormat.digitsOnly(d).length >= 5 && !d.contains('@') }
}
