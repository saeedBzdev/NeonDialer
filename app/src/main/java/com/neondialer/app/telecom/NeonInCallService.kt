package com.neondialer.app.telecom

import android.content.Intent
import com.neondialer.app.compat.IncomingPermissions
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.IncomingStyle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.neondialer.app.ui.InCallActivity

/** Bound by Telecom when Neon Dialer holds ROLE_DIALER; hands every call to [CallManager]. */
class NeonInCallService : InCallService() {

    private val handler = android.os.Handler(android.os.Looper.getMainLooper())

    override fun onCreate() {
        super.onCreate()
        CallManager.attach(this)
        CallManager.service = this
        CallNotifier.createChannels(this)
    }

    override fun onCallAdded(call: Call) {
        super.onCallAdded(call)
        CallManager.service = this
        CallManager.onCallAdded(call)
        val st = CallManager.stateOf(call)
        val ringing = st == Call.STATE_RINGING
        // Outgoing calls open the in-call screen directly. Incoming calls follow the setting:
        // "full screen" opens only the incoming screen (the notification is posted quietly, without
        // a heads-up banner, see CallNotifier.quietIncoming); "banner" shows only the heads-up
        // CallStyle notification while the phone is unlocked and in use. On the lock screen / with
        // the screen off the full-screen intent (and the activity) take over in both modes.
        // current(): the stored value even when Telecom cold-started the process and the first
        // settings read had not finished (the defaults must not decide the style).
        val banner = AppSettings.get(this).current().incomingStyle == IncomingStyle.BANNER
        val inUse = CallNotifier.deviceInUse(this)
        if (shouldLaunchInCall(ringing, banner, inUse)) {
            val ok = runCatching {
                startActivity(
                    Intent(this, InCallActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
                )
            }.isSuccess
            if (ringing && inUse) {
                // The incoming screen must appear; if the OEM blocked the start (ColorOS / MIUI / EMUI
                // without the pop-up permission: startActivity returns normally and nothing opens),
                // bring the heads-up banner with Answer / Decline back.
                handler.removeCallbacksAndMessages(LAUNCH_CHECK)
                if (!ok) fallBackToBanner() else scheduleLaunchCheck(IncomingPermissions.backgroundStartLikelyBlocked(this), 0)
            }
        }
    }

    private fun scheduleLaunchCheck(likelyBlocked: Boolean, attempt: Int) {
        val delay = launchCheckDelayMs(likelyBlocked, attempt)
        handler.postAtTime({
            val ringingNow = CallManager.calls.value.any { it.isRinging }
            when (launchCheck(AppVisibility.inCallVisible, AppVisibility.inCallCreated, ringingNow, attempt)) {
                LaunchCheck.DONE -> Unit
                LaunchCheck.WAIT -> scheduleLaunchCheck(likelyBlocked, attempt + 1)
                LaunchCheck.FALLBACK -> fallBackToBanner()
            }
        }, LAUNCH_CHECK, android.os.SystemClock.uptimeMillis() + delay)
    }

    private fun fallBackToBanner() {
        if (AppVisibility.inCallVisible || CallManager.calls.value.none { it.isRinging }) return
        CallNotifier.headsUpFallback = true
        CallManager.refreshNotification()
    }

    override fun onCallRemoved(call: Call) {
        super.onCallRemoved(call)
        CallManager.onCallRemoved(call)
    }

    @Deprecated("Deprecated in Java")
    override fun onCallAudioStateChanged(audioState: CallAudioState?) {
        @Suppress("DEPRECATION")
        super.onCallAudioStateChanged(audioState)
        CallManager.onAudioStateChanged(audioState)
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        FlashAlert.stop()
        if (CallManager.service === this) CallManager.service = null
        CallNotifier.reset()
        super.onDestroy()
    }
}

/** Set by activities so the service knows whether our UI is visible. */
object AppVisibility {
    @Volatile var inForeground: Boolean = false
    /** InCallActivity is started (visible): the ringing notification must not peek as a banner. */
    @Volatile var inCallVisible: Boolean = false
    /** InCallActivity exists (onCreate ran): a start that is merely slow, not blocked. */
    @Volatile var inCallCreated: Boolean = false
}

private val LAUNCH_CHECK = Any()

enum class LaunchCheck { DONE, WAIT, FALLBACK }

/**
 * After starting the incoming screen while the phone is in use: [LaunchCheck.DONE] when it is
 * visible or nothing rings any more; [LaunchCheck.WAIT] when the activity was created but is still
 * starting (a cold start can take over 2.5 s; falling back then showed the banner AND the full
 * screen together), at most twice; otherwise [LaunchCheck.FALLBACK] to the heads-up with buttons.
 */
fun launchCheck(visible: Boolean, created: Boolean, ringing: Boolean, attempt: Int): LaunchCheck = when {
    visible || !ringing -> LaunchCheck.DONE
    created && attempt < 2 -> LaunchCheck.WAIT
    else -> LaunchCheck.FALLBACK
}

/** First check after 2.5 s (1.2 s when the firmware is known to block the start), then every second. */
fun launchCheckDelayMs(likelyBlocked: Boolean, attempt: Int): Long = when {
    attempt > 0 -> 1_000L
    likelyBlocked -> 1_200L
    else -> 2_500L
}

/**
 * Whether a new call opens the in-call screen: always for outgoing calls; for an incoming call in
 * "banner" mode only when the phone is locked / the screen is off (otherwise just the heads-up).
 */
fun shouldLaunchInCall(ringing: Boolean, banner: Boolean, inUse: Boolean): Boolean = !ringing || !banner || !inUse
