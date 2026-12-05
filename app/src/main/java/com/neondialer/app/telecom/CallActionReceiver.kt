package com.neondialer.app.telecom

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Decline / hang up from the call notification (answer goes through InCallActivity). */
class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val key = intent.getIntExtra(CallNotifier.EXTRA_KEY, 0).takeIf { it != 0 }
        when (intent.action) {
            CallNotifier.ACTION_DECLINE -> CallManager.decline(key)
            CallNotifier.ACTION_HANGUP -> CallManager.hangup(key)
        }
    }
}
