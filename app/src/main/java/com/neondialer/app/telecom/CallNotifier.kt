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
    /** Ringing call while the full-screen incoming screen is (or is about to be) shown: no heads-up banner. */
    const val CH_INCOMING_QUIET = "incoming_calls_quiet"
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
        val quiet = NotificationChannel(CH_INCOMING_QUIET, s.incomingCall, NotificationManager.IMPORTANCE_LOW).apply {
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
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
     * low-importance channel without a full-screen intent while our incoming screen is visible, or
     * in "full screen" mode while the phone is in use (the screen is launched directly). Banner
     * mode in use, the lock screen and screen off keep the high-importance full-screen-intent one.
     */
    fun quietIncoming(context: Context): Boolean {
        if (AppVisibility.inCallVisible) return true
        if (headsUpFallback) return false
        val fullScreen = AppSettings.get(context).state.value.incomingStyle == com.neondialer.app.data.IncomingStyle.FULL_SCREEN
        return fullScreen && deviceInUse(context)
    }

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
            NotificationCompat.Builder(service, if (quiet) CH_INCOMING_QUIET else CH_INCOMING)
                .setSmallIcon(R.drawable.ic_stat_call)
                .setContentTitle(title)
                .setContentText(if (showInfo && main.name != null && main.number.isNotBlank()) PhoneFormat.format(main.number) else s.incomingCall)
                .setCategory(NotificationCompat.CATEGORY_CALL)
                .setPriority(if (quiet) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_MAX)
                .setOngoing(true)
                .setOnlyAlertOnce(quiet)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setContentIntent(inCallIntent(service))
                .apply { if (!quiet) setFullScreenIntent(inCallIntent(service, "fullscreen"), true) }
                .setStyle(
                    NotificationCompat.CallStyle.forIncomingCall(
                        person,
                        broadcast(service, ACTION_DECLINE, ringing.key),
                        inCallIntent(service, ACTION_ANSWER, ringing.key),
                    ),
                )
                .build()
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
            if (!ok) runCatching { nm.notify(ID, n) }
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
