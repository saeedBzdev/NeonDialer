package com.neondialer.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import com.neondialer.app.logic.AppCalls
import com.neondialer.app.logic.AppDataRow
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.logic.VideoCallOption

/**
 * 1.3.5: the call actions other apps attach to a contact (ContactsContract.Data rows written by
 * WhatsApp, Telegram, Signal, Google Meet, …) and the carrier video call. Only apps that are
 * installed and actually open the row are returned (resolved with PackageManager; visible thanks
 * to the <queries> entries in the manifest on Android 11+). Nothing here throws.
 */
object ContactApps {

    data class Result(val video: List<VideoCallOption>, val whatsAppVoice: VideoCallOption?)

    fun dataUri(id: Long): Uri = ContentUris.withAppendedId(ContactsContract.Data.CONTENT_URI, id)

    /** All non-standard Data rows of the contact (needs READ_CONTACTS). */
    fun rows(context: Context, contactId: Long): List<AppDataRow> {
        if (!context.hasPerm(Manifest.permission.READ_CONTACTS)) return emptyList()
        // The raw contact's account type (only a label fallback) comes from the Data view's implicit
        // join; if a provider rejects that column, read the rows without it.
        return query(context, contactId, withAccount = true) ?: query(context, contactId, withAccount = false).orEmpty()
    }

    private fun query(context: Context, contactId: Long, withAccount: Boolean): List<AppDataRow>? = runCatching {
        val out = ArrayList<AppDataRow>()
        val proj = arrayOf(
            ContactsContract.Data._ID, ContactsContract.Data.MIMETYPE, ContactsContract.Data.DATA1, ContactsContract.Data.DATA3,
            if (withAccount) ContactsContract.RawContacts.ACCOUNT_TYPE else ContactsContract.Data.MIMETYPE,
        )
        context.contentResolver.query(
            ContactsContract.Data.CONTENT_URI, proj, "${ContactsContract.Data.CONTACT_ID} = ?", arrayOf(contactId.toString()), null,
        )?.use { c ->
            while (c.moveToNext()) {
                val mime = c.getString(1) ?: continue
                if (AppCalls.isStandardKind(mime)) continue
                out += AppDataRow(c.getLong(0), mime, if (withAccount) c.getString(4) else null, c.getString(2), c.getString(3))
            }
        }
        out
    }.getOrNull()

    /** The VIEW intent for a Data row (the way Contacts apps start these actions). */
    fun viewIntent(row: AppDataRow): Intent =
        Intent(Intent.ACTION_VIEW).setDataAndType(dataUri(row.id), row.mimeType)

    private fun resolve(pm: PackageManager, intent: Intent): ResolveInfo? = runCatching {
        if (Build.VERSION.SDK_INT >= 33) pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        else @Suppress("DEPRECATION") pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
    }.getOrNull()?.takeIf { it.activityInfo != null && it.activityInfo.packageName != "android" }

    /** Meet's tel: call action (AOSP Contacts uses it for the tachyon row). */
    private fun meetIntent(row: AppDataRow): Intent? {
        val n = row.data1?.takeIf { PhoneFormat.digitsOnly(it).length >= 5 } ?: return null
        return Intent(AppCalls.ACTION_MEET_CALL).setData(Uri.fromParts("tel", n, null)).setPackage("com.google.android.apps.tachyon")
    }

    private fun appLabel(pm: PackageManager, pkg: String, fallback: String?): String = runCatching {
        val ai = if (Build.VERSION.SDK_INT >= 33) pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getApplicationInfo(pkg, 0)
        pm.getApplicationLabel(ai).toString()
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback ?: pkg

    private fun appOption(context: Context, row: AppDataRow, kind: VideoCallOption.Kind): VideoCallOption? {
        val pm = context.packageManager
        val ri = resolve(pm, viewIntent(row))
            ?: (if (row.mimeType == AppCalls.MIME_MEET) meetIntent(row)?.let { resolve(pm, it) } else null)
            ?: return null
        val pkg = ri.activityInfo.packageName
        return VideoCallOption(
            kind = kind, label = appLabel(pm, pkg, row.accountType), packageName = pkg, mimeType = row.mimeType,
            dataId = row.id, detail = AppCalls.detailOf(row), number = row.data1?.takeIf { PhoneFormat.digitsOnly(it).length >= 5 && !it.contains('@') },
        )
    }

    /**
     * Phone accounts (SIMs) that can place video calls (ViLTE / VoWiFi video), empty when none
     * can or READ_PHONE_STATE is missing.
     */
    @SuppressLint("MissingPermission") // READ_PHONE_STATE checked first; failures are caught
    fun videoAccounts(context: Context): List<PhoneAccountHandle> {
        if (!context.hasPerm(Manifest.permission.READ_PHONE_STATE)) return emptyList()
        return runCatching {
            val tm = context.getSystemService(TelecomManager::class.java) ?: return@runCatching emptyList()
            tm.callCapablePhoneAccounts.filter { h ->
                runCatching { tm.getPhoneAccount(h)?.hasCapabilities(PhoneAccount.CAPABILITY_VIDEO_CALLING) == true }.getOrDefault(false)
            }
        }.getOrDefault(emptyList())
    }

    /** Everything the profile sheet needs for this contact (IO thread). */
    fun load(context: Context, contact: Contact, carrierLabel: String): Result {
        val rows = rows(context, contact.id)
        val video = ArrayList<VideoCallOption>()
        AppCalls.videoRows(rows).forEach { r -> appOption(context, r, VideoCallOption.Kind.APP_VIDEO)?.let(video::add) }
        if (videoAccounts(context).isNotEmpty()) {
            contact.phones.forEach { p ->
                video += VideoCallOption(
                    kind = VideoCallOption.Kind.CARRIER_VIDEO, label = carrierLabel, packageName = null, mimeType = null,
                    dataId = 0L, detail = PhoneFormat.format(p.number), number = p.number,
                )
            }
        }
        val voice = AppCalls.whatsAppVoiceRow(rows)?.let { appOption(context, it, VideoCallOption.Kind.APP_VOICE) }
        return Result(AppCalls.dedupe(video), voice)
    }

    /** Starts an option. Returns false when nothing could be started (the caller shows a message). */
    @SuppressLint("MissingPermission") // CALL_PHONE is checked by the caller for the carrier call
    fun start(context: Context, option: VideoCallOption): Boolean = runCatching {
        when (option.kind) {
            VideoCallOption.Kind.CARRIER_VIDEO -> {
                val number = option.number ?: return@runCatching false
                val tm = context.getSystemService(TelecomManager::class.java) ?: return@runCatching false
                val extras = Bundle().apply {
                    putInt(TelecomManager.EXTRA_START_CALL_WITH_VIDEO_STATE, VideoProfile.STATE_BIDIRECTIONAL)
                    // One video-capable SIM: use it (otherwise Telecom / the SIM picker decides).
                    videoAccounts(context).singleOrNull()?.let { putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it) }
                }
                tm.placeCall(Uri.fromParts("tel", number, null), extras)
                true
            }
            else -> {
                val mime = option.mimeType ?: return@runCatching false
                val row = AppDataRow(option.dataId, mime, null, option.number, option.detail)
                val view = viewIntent(row).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK).apply { option.packageName?.let { setPackage(it) } }
                val pm = context.packageManager
                val intent = if (resolve(pm, view) != null) view
                else if (mime == AppCalls.MIME_MEET) meetIntent(row)?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                else null
                if (intent == null) return@runCatching false
                context.startActivity(intent)
                true
            }
        }
    }.getOrDefault(false)
}
