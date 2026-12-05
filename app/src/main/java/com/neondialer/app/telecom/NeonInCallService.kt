package com.neondialer.app.telecom

import android.app.KeyguardManager
import android.content.Intent
import android.os.PowerManager
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.IncomingStyle
import android.telecom.Call
import android.telecom.CallAudioState
import android.telecom.InCallService
import com.neondialer.app.ui.InCallActivity

/** Bound by Telecom when Neon Dialer holds ROLE_DIALER; hands every call to [CallManager]. */
class NeonInCallService : InCallService() {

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
        // Outgoing calls open the in-call screen directly. Incoming calls: "full screen" always
        // opens it (InCallService may start activities from the background); "banner" leaves a
        // heads-up CallStyle notification while the phone is unlocked and in use, and the
        // full-screen intent takes over on the lock screen / with the screen off.
        val banner = AppSettings.get(this).state.value.incomingStyle == IncomingStyle.BANNER
        val inUse = getSystemService(PowerManager::class.java)?.isInteractive == true &&
            getSystemService(KeyguardManager::class.java)?.isKeyguardLocked != true
        if (!ringing || AppVisibility.inForeground || !banner || !inUse) {
            runCatching {
                startActivity(
                    Intent(this, InCallActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION),
                )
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
        FlashAlert.stop()
        if (CallManager.service === this) CallManager.service = null
        CallNotifier.reset()
        super.onDestroy()
    }
}

/** Set by activities so the service knows whether our UI is visible. */
object AppVisibility {
    @Volatile var inForeground: Boolean = false
}
