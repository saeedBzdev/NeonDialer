package com.neondialer.app.telecom

import android.content.Intent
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
        val banner = AppSettings.get(this).state.value.incomingStyle == IncomingStyle.BANNER
        val inUse = CallNotifier.deviceInUse(this)
        if (shouldLaunchInCall(ringing, banner, inUse)) {
            val ok = runCatching {
                startActivity(
                    Intent(this, InCallActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
                )
            }.isSuccess
            if (ringing && inUse) {
                // The incoming screen must appear; if the OEM blocked the start, bring the banner back.
                val check = Runnable {
                    if (!AppVisibility.inCallVisible && CallManager.calls.value.any { it.isRinging }) {
                        CallNotifier.headsUpFallback = true
                        CallManager.refreshNotification()
                    }
                }
                if (!ok) check.run() else handler.postDelayed(check, 2500)
            }
        }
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
}

/**
 * Whether a new call opens the in-call screen: always for outgoing calls; for an incoming call in
 * "banner" mode only when the phone is locked / the screen is off (otherwise just the heads-up).
 */
fun shouldLaunchInCall(ringing: Boolean, banner: Boolean, inUse: Boolean): Boolean = !ringing || !banner || !inUse
