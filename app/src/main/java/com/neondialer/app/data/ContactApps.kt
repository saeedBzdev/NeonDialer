package com.neondialer.app.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.PhoneAccount
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import android.telephony.TelephonyManager
import android.util.Log
import com.neondialer.app.logic.AppCalls
import com.neondialer.app.logic.AppDataRow
import com.neondialer.app.logic.AppTargets
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.logic.VideoCallOption
import java.util.Locale

/**
 * 1.3.5: the call / chat actions other apps attach to a contact (ContactsContract.Data rows written
 * by WhatsApp, Telegram, Signal, Google Meet, …) and the carrier video call.
 *
 * Launching mirrors AOSP / Google Contacts and Fossify Contacts:
 * `Intent(ACTION_VIEW).setDataAndType(Uri.withAppendedPath(Data.CONTENT_URI, id), mimeType)`, started
 * directly. Nothing is hidden behind a PackageManager resolve check (resolveActivity returns the
 * system chooser, package "android", whenever more than one activity matches, and is subject to
 * package visibility), so a row that exists for the contact is listed and the launch handles
 * ActivityNotFoundException / SecurityException itself. Nothing here throws.
 */
object ContactApps {
    private const val TAG = "NeonDialer"

    /** content://com.android.contacts/data/<id> (Uri.withAppendedPath, as AOSP Contacts builds it). */
    fun dataUri(id: Long): Uri = Uri.withAppendedPath(ContactsContract.Data.CONTENT_URI, id.toString())

    /** The VIEW intent for a Data row: data URI + the row's MIME type (both are needed to match the app's filter). */
    fun viewIntent(dataId: Long, mimeType: String, pkg: String? = null): Intent =
        Intent(Intent.ACTION_VIEW).setDataAndType(dataUri(dataId), mimeType)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .apply { if (pkg != null) setPackage(pkg) }

    /** https://wa.me/<digits> opened in the WhatsApp app itself ([pkg]); needs no INTERNET permission here. */
    fun waMeIntent(digits: String, pkg: String): Intent =
        Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits")).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Meet's tel: call action (AOSP QuickContact uses it for the tachyon row). */
    fun meetIntent(number: String): Intent =
        Intent(AppCalls.ACTION_MEET_CALL).setData(Uri.fromParts("tel", number, null))
            .setPackage("com.google.android.apps.tachyon").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /**
     * The intents tried, in order, to start [option] (pure: unit-tested). A Data row is started as
     * AOSP Contacts does (no package: the system picks the app / shows its chooser), then pinned to
     * the app's package; WhatsApp falls back to wa.me in WhatsApp, then WhatsApp Business.
     */
    fun candidates(option: VideoCallOption, installedWhatsApp: List<String> = emptyList()): List<Intent> = buildList {
        val mime = option.mimeType
        if (mime != null && option.dataId > 0) {
            add(viewIntent(option.dataId, mime))
            option.packageName?.let { add(viewIntent(option.dataId, mime, it)) }
        }
        when (option.kind) {
            VideoCallOption.Kind.APP_VIDEO ->
                if (mime == AppCalls.MIME_MEET) option.number?.let { add(meetIntent(it)) }
            VideoCallOption.Kind.WHATSAPP -> {
                val digits = option.number
                if (digits != null) {
                    val pkgs = (listOfNotNull(option.packageName) + installedWhatsApp).distinct().ifEmpty { listOf(AppCalls.PKG_WHATSAPP) }
                    pkgs.forEach { add(waMeIntent(digits, it)) }
                }
            }
            VideoCallOption.Kind.CARRIER_VIDEO -> Unit
        }
    }

    enum class Launch { STARTED, NO_APP, DENIED }

    /** Tries each intent with startActivity (no resolve gate); logs why one failed. */
    fun launch(context: Context, intents: List<Intent>): Launch {
        var denied = false
        for (i in intents) {
            try {
                context.startActivity(i)
                return Launch.STARTED
            } catch (e: ActivityNotFoundException) {
                Log.i(TAG, "no activity for $i")
            } catch (e: SecurityException) {
                // e.g. WhatsApp's CallContactLandingActivity is protected by CALL_PHONE
                Log.w(TAG, "not allowed to start $i", e)
                denied = true
            } catch (e: RuntimeException) {
                Log.w(TAG, "start failed for $i", e)
            }
        }
        return if (denied) Launch.DENIED else Launch.NO_APP
    }

    /** All non-standard Data rows of the contact (needs READ_CONTACTS). IO thread. */
    fun rows(context: Context, contactId: Long): List<AppDataRow> {
        if (!context.hasPerm(Manifest.permission.READ_CONTACTS)) return emptyList()
        // The raw contact's account type (label / package fallback) comes from the Data view's
        // implicit join; if a provider rejects that column, read the rows without it.
        return query(context, contactId, withAccount = true) ?: query(context, contactId, withAccount = false).orEmpty()
    }

    private fun query(context: Context, contactId: Long, withAccount: Boolean): List<AppDataRow>? = runCatching {
        val out = ArrayList<AppDataRow>()
        val proj = arrayOf(
            ContactsContract.Data._ID, ContactsContract.Data.MIMETYPE, ContactsContract.Data.DATA1, ContactsContract.Data.DATA3,
            if (withAccount) ContactsContract.RawContacts.ACCOUNT_TYPE else ContactsContract.Data.MIMETYPE,
        )
        // By CONTACT_ID (the aggregate): rows of every raw contact / account are included.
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

    private fun installed(pm: PackageManager, pkg: String): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 33) pm.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getApplicationInfo(pkg, 0)
        true
    }.getOrDefault(false)

    /** WhatsApp, then WhatsApp Business, when installed (visible through the manifest's <queries> <package>). */
    fun installedWhatsApp(context: Context): List<String> =
        listOf(AppCalls.PKG_WHATSAPP, AppCalls.PKG_WHATSAPP_BUSINESS).filter { installed(context.packageManager, it) }

    /** The app that handles a row: listed handlers (with the MIME type), else the known app / account type. Label only. */
    private fun packageFor(pm: PackageManager, row: AppDataRow): String? {
        val known = AppCalls.packageForMime(row.mimeType)
        if (known != null && installed(pm, known)) return known
        val listed = runCatching {
            val i = viewIntent(row.id, row.mimeType)
            if (Build.VERSION.SDK_INT >= 33) pm.queryIntentActivities(i, PackageManager.ResolveInfoFlags.of(0L))
            else @Suppress("DEPRECATION") pm.queryIntentActivities(i, 0)
        }.getOrNull().orEmpty().mapNotNull { it.activityInfo?.packageName }.filter { it != "android" }
        return listed.firstOrNull { it == row.accountType } ?: listed.firstOrNull()
            ?: row.accountType?.takeIf { installed(pm, it) } ?: known
    }

    private fun appLabel(pm: PackageManager, pkg: String?, fallback: String?): String = runCatching {
        val ai = if (Build.VERSION.SDK_INT >= 33) pm.getApplicationInfo(pkg!!, PackageManager.ApplicationInfoFlags.of(0))
        else @Suppress("DEPRECATION") pm.getApplicationInfo(pkg!!, 0)
        pm.getApplicationLabel(ai).toString()
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: fallback ?: pkg ?: "?"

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

    /** SIM country, else network country, else the locale's (for national numbers -> wa.me). */
    fun countryIso(context: Context): String? = runCatching {
        val tm = context.getSystemService(TelephonyManager::class.java)
        listOf(tm?.simCountryIso, tm?.networkCountryIso, Locale.getDefault().country)
            .firstOrNull { !it.isNullOrBlank() }?.uppercase(Locale.ROOT)
    }.getOrNull()

    /**
     * Everything a profile sheet needs (IO thread): the video-call choices of [contact] (none for a
     * number that is not a contact) and the WhatsApp action for [contact] / [number].
     */
    fun load(context: Context, contact: Contact?, number: String?, carrierLabel: String): AppTargets {
        val pm = context.packageManager
        val rows = contact?.let { rows(context, it.id) }.orEmpty()
        val video = ArrayList<VideoCallOption>()
        if (contact != null) {
            AppCalls.videoRows(rows).forEach { r ->
                val pkg = packageFor(pm, r)
                video += VideoCallOption(
                    kind = VideoCallOption.Kind.APP_VIDEO, label = appLabel(pm, pkg, r.accountType), packageName = pkg,
                    mimeType = r.mimeType, dataId = r.id, detail = AppCalls.detailOf(r),
                    number = r.data1?.takeIf { PhoneFormat.digitsOnly(it).length >= 5 && !it.contains('@') },
                )
            }
            if (contact.phones.isNotEmpty() && videoAccounts(context).isNotEmpty()) {
                contact.phones.forEach { p ->
                    video += VideoCallOption(
                        kind = VideoCallOption.Kind.CARRIER_VIDEO, label = carrierLabel, packageName = null, mimeType = null,
                        dataId = 0L, detail = PhoneFormat.format(p.number), number = p.number,
                    )
                }
            }
        }
        return AppTargets(AppCalls.dedupe(video), whatsApp(context, rows, contact, number))
    }

    private fun whatsApp(context: Context, rows: List<AppDataRow>, contact: Contact?, number: String?): VideoCallOption? {
        val apps = installedWhatsApp(context)
        if (apps.isEmpty()) return null
        val target = number ?: contact?.primaryNumber
        val digits = AppCalls.waDigits(target, countryIso(context))
        val row = AppCalls.whatsAppProfileRow(rows, apps, number)
        if (row == null && digits == null) return null
        val (pkg, r) = row ?: (apps.first() to null)
        return VideoCallOption(
            kind = VideoCallOption.Kind.WHATSAPP, label = "WhatsApp", packageName = pkg,
            mimeType = r?.mimeType, dataId = r?.id ?: 0L, detail = r?.let(AppCalls::detailOf), number = digits,
        )
    }

    /** Starts an option. */
    @SuppressLint("MissingPermission") // CALL_PHONE is checked by the caller for the carrier call
    fun start(context: Context, option: VideoCallOption): Launch = when (option.kind) {
        VideoCallOption.Kind.CARRIER_VIDEO -> runCatching {
            val number = option.number ?: return@runCatching Launch.NO_APP
            val tm = context.getSystemService(TelecomManager::class.java) ?: return@runCatching Launch.NO_APP
            val extras = Bundle().apply {
                putInt(TelecomManager.EXTRA_START_CALL_WITH_VIDEO_STATE, VideoProfile.STATE_BIDIRECTIONAL)
                // One video-capable SIM: use it (otherwise Telecom / the SIM picker decides).
                videoAccounts(context).singleOrNull()?.let { putParcelable(TelecomManager.EXTRA_PHONE_ACCOUNT_HANDLE, it) }
            }
            tm.placeCall(Uri.fromParts("tel", number, null), extras)
            Launch.STARTED
        }.getOrElse { e -> Log.w(TAG, "carrier video call", e); if (e is SecurityException) Launch.DENIED else Launch.NO_APP }
        VideoCallOption.Kind.WHATSAPP -> launch(context, candidates(option, installedWhatsApp(context)))
        else -> launch(context, candidates(option))
    }
}
