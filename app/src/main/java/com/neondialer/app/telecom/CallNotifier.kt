package com.neondialer.app.telecom

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import androidx.core.graphics.scale
import androidx.core.app.Person
import androidx.core.app.ServiceCompat
import androidx.core.graphics.drawable.IconCompat
import com.neondialer.app.R
import com.neondialer.app.data.AppSettings
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.ui.InCallActivity

/**
 * Incoming (full-screen CallStyle) and ongoing call notifications. The ongoing one keeps
 * the InCallService in the foreground (type phoneCall) while a call exists.
 */
object CallNotifier {
    const val CH_INCOMING = "incoming_calls"
    const val CH_ONGOING = "ongoing_calls"
    /**
     * Ringing call while the full-screen incoming screen is (or is about to be) shown: no heads-up
     * banner. 1.3.0: a new id at IMPORTANCE_DEFAULT (silent). The old "incoming_calls_quiet" channel
     * was IMPORTANCE_LOW, which ColorOS / EMUI / MIUI file under "silent" notifications, collapsed,
     * with the Answer / Decline buttons hidden. A channel's importance cannot change after creation,
     * hence the new id; the old channel is deleted.
     */
    const val CH_INCOMING_QUIET = "incoming_calls_quiet_v2"
    private const val CH_INCOMING_QUIET_OLD = "incoming_calls_quiet"
    private const val ID = 4201

    const val ACTION_ANSWER = "com.neondialer.app.ANSWER"
    const val ACTION_DECLINE = "com.neondialer.app.DECLINE"
    const val ACTION_HANGUP = "com.neondialer.app.HANGUP"
    const val EXTRA_KEY = "call_key"

    private var foreground = false
    private var lastSignature: String? = null

    fun createChannels(context: Context) {
        // Channels exist from Android 8.0; on 7.x the priority set on each notification is used.
        if (Build.VERSION.SDK_INT < 26) return
        runCatching { createChannels26(context) }
    }

    @androidx.annotation.RequiresApi(26)
    private fun createChannels26(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val s = AppSettings.get(context).state.value.strings
        val incoming = NotificationChannel(CH_INCOMING, s.incomingCall, NotificationManager.IMPORTANCE_HIGH).apply {
            // Telecom itself plays the ringtone; the channel must stay silent to avoid a double ring.
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val ongoing = NotificationChannel(CH_ONGOING, s.ongoingCall, NotificationManager.IMPORTANCE_DEFAULT).apply {
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val quiet = NotificationChannel(CH_INCOMING_QUIET, s.incomingCall, NotificationManager.IMPORTANCE_DEFAULT).apply {
            // DEFAULT importance never peeks as a heads-up, but stays expanded in the shade with its buttons.
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        runCatching { nm.deleteNotificationChannel(CH_INCOMING_QUIET_OLD) }
        nm.createNotificationChannels(listOf(incoming, ongoing, quiet))
    }

    private fun flags() = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun inCallIntent(context: Context, action: String? = null, key: Int? = null): PendingIntent {
        val i = Intent(context, InCallActivity::class.java).apply {
            this.action = action ?: Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION
            key?.let { putExtra(EXTRA_KEY, it) }
        }
        return PendingIntent.getActivity(context, (action ?: "main").hashCode(), i, flags())
    }

    private fun broadcast(context: Context, action: String, key: Int): PendingIntent {
        val i = Intent(context, CallActionReceiver::class.java).setAction(action).putExtra(EXTRA_KEY, key)
        return PendingIntent.getBroadcast(context, action.hashCode(), i, flags())
    }

    private fun loadIcon(context: Context, uri: String?): IconCompat? {
        if (uri == null) return null
        return runCatching {
            val bmp = if (Build.VERSION.SDK_INT >= 28) {
                val src = ImageDecoder.createSource(context.contentResolver, uri.toUri())
                ImageDecoder.decodeBitmap(src) { d, _, _ -> d.setTargetSize(192, 192); d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE }
            } else {
                // Android 7-8.1 (no ImageDecoder): sampled decode, then the same 192 px square.
                val raw = com.neondialer.app.ui.theme.decodeSampled(context, uri, 192) ?: return@runCatching null
                raw.scale(192, 192)
            }
            IconCompat.createWithAdaptiveBitmap(bmp.copy(Bitmap.Config.ARGB_8888, false))
        }.getOrNull()
    }

    /**
     * True when the phone is awake and unlocked (the user is using it). Then Android shows a
     * full-screen-intent notification as a heads-up banner instead of launching the activity.
     */
    fun deviceInUse(context: Context): Boolean =
        context.getSystemService(android.os.PowerManager::class.java)?.isInteractive == true &&
            context.getSystemService(android.app.KeyguardManager::class.java)?.isKeyguardLocked != true

    /**
     * Set when the full-screen incoming screen was launched but did not become visible in time
     * (e.g. the OEM blocks background activity starts): fall back to the heads-up banner so the
     * call can still be answered. Cleared when no call is ringing.
     */
    @Volatile var headsUpFallback = false

    /**
     * 1.1.0 fix (banner + full screen shown together): the ringing notification uses the quiet,
     * silent default-importance channel (no heads-up) without a full-screen intent while our incoming screen is visible, or
     * in "full screen" mode while the phone is in use (the screen is launched directly). Banner
     * mode in use, the lock screen and screen off keep the high-importance full-screen-intent one.
     */
    fun quietIncoming(context: Context): Boolean {
        val fullScreen = AppSettings.get(context).current().incomingStyle == com.neondialer.app.data.IncomingStyle.FULL_SCREEN
        return quietIncoming(AppVisibility.inCallVisible, headsUpFallback, fullScreen, deviceInUse(context))
    }

    /**
     * The decision behind [quietIncoming], from plain inputs (unit tested). Quiet = silent channel,
     * no full-screen intent, no heads-up; still with Answer / Decline. Never quiet when the incoming
     * screen failed to open (fallback) unless it is visible after all.
     */
    fun quietIncoming(inCallVisible: Boolean, headsUpFallback: Boolean, fullScreenStyle: Boolean, inUse: Boolean): Boolean {
        if (inCallVisible) return true
        if (headsUpFallback) return false
        return fullScreenStyle && inUse
    }

    /**
     * The ringing CallStyle notification. Always carries exactly two actions, Decline and Answer
     * (on Android 12+ the platform CallStyle adds them; below that NotificationCompat adds them as
     * plain actions). The loud version has the full-screen intent; the quiet one does not.
     */
    fun buildRinging(
        context: Context,
        person: Person,
        title: String,
        text: String,
        key: Int,
        quiet: Boolean,
        callStyle: Boolean = true,
    ): Notification =
        NotificationCompat.Builder(context, if (quiet) CH_INCOMING_QUIET else CH_INCOMING)
            .setSmallIcon(R.drawable.ic_stat_call)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            // Android 7.x has no channels: DEFAULT keeps it out of the heads-up yet expanded in the shade.
            .setPriority(if (quiet) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setOnlyAlertOnce(quiet)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(inCallIntent(context))
            .apply { if (!quiet) setFullScreenIntent(inCallIntent(context, "fullscreen"), true) }
            .apply {
                val decline = broadcast(context, ACTION_DECLINE, key)
                val answer = inCallIntent(context, ACTION_ANSWER, key)
                if (callStyle) {
                    setStyle(NotificationCompat.CallStyle.forIncomingCall(person, decline, answer))
                } else {
                    // Android 12+ rejects a CallStyle that is neither a foreground-service nor a
                    // full-screen-intent notification: plain actions keep the buttons in that case.
                    val s = AppSettings.get(context).state.value.strings
                    addPerson(person)
                    addAction(NotificationCompat.Action.Builder(R.drawable.ic_stat_call, s.decline, decline).build())
                    addAction(NotificationCompat.Action.Builder(R.drawable.ic_stat_call, s.answer, answer).build())
                }
            }
            .build()

    fun update(service: Service, calls: List<CallUi>) {
        val nm = service.getSystemService(NotificationManager::class.java)
        val live = calls.filter { !it.isEnded }
        // Stay in the foreground (process protected from OEM task killers) until Telecom has
        // fully DISCONNECTED every call, not just while it is DISCONNECTING.
        if (live.isEmpty() && calls.any { it.state != android.telecom.Call.STATE_DISCONNECTED }) return
        if (live.isEmpty()) {
            lastSignature = null
            if (foreground) {
                ServiceCompat.stopForeground(service, ServiceCompat.STOP_FOREGROUND_REMOVE)
                foreground = false
            }
            nm.cancel(ID)
            return
        }
        val s = AppSettings.get(service).state.value.strings
        val ringing = live.firstOrNull { it.isRinging }
        val main = ringing ?: live.firstOrNull() ?: return
        val title = main.name ?: if (main.isConference) s.conference else PhoneFormat.format(main.number).ifEmpty { s.privateNumber }
        val showInfo = AppSettings.get(service).state.value.showCallerInfo
        if (ringing == null) headsUpFallback = false
        val quiet = ringing != null && quietIncoming(service)
        val sig = listOf(ringing?.key, main.key, main.state, title, main.photoUri, main.connectTimeMs, s.lang, showInfo, quiet).joinToString("|")
        if (sig == lastSignature && foreground) return
        lastSignature = sig

        val person = Person.Builder().setName(title).setImportant(true).apply {
            loadIcon(service, main.photoUri)?.let { setIcon(it) }
        }.build()

        val n: Notification = if (ringing != null) {
            val text = if (showInfo && main.name != null && main.number.isNotBlank()) PhoneFormat.format(main.number) else s.incomingCall
            buildRinging(service, person, title, text, ringing.key, quiet)
        } else {
            val text = when {
                main.isHeld -> s.onHold
                main.isDialing -> s.dialing
                else -> s.active
            }
            NotificationCompat.Builder(service, CH_ONGOING)
                .setSmallIcon(R.drawable.ic_stat_call)
                .setContentTitle(title)
                .setContentText(text)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(inCallIntent(service))
                .apply {
                    if (main.connectTimeMs > 0 && main.isActive) {
                        setUsesChronometer(true)
                        setWhen(main.connectTimeMs)
                        setShowWhen(true)
                    }
                }
                .setStyle(NotificationCompat.CallStyle.forOngoingCall(person, broadcast(service, ACTION_HANGUP, main.key)))
                .build()
        }

        if (!foreground) {
            val ok = runCatching {
                ServiceCompat.startForeground(
                    service, ID, n,
                    if (Build.VERSION.SDK_INT >= 30) ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL else 0,
                )
            }.isSuccess
            foreground = ok
            if (!ok) {
                // Not a foreground service: a quiet (no full-screen intent) CallStyle would be dropped on 12+.
                val plain = if (ringing != null && quiet && Build.VERSION.SDK_INT >= 31) {
                    val text = if (showInfo && main.name != null && main.number.isNotBlank()) PhoneFormat.format(main.number) else s.incomingCall
                    buildRinging(service, person, title, text, ringing.key, quiet = true, callStyle = false)
                } else n
                runCatching { nm.notify(ID, plain) }
            }
        } else {
            runCatching { nm.notify(ID, n) }
        }
    }

    fun reset() {
        headsUpFallback = false
        foreground = false
        lastSignature = null
    }
}
