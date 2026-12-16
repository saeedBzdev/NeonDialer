package com.neondialer.app.ui

import android.content.Intent
import android.os.Bundle
import android.telecom.PhoneAccountHandle
import android.telecom.TelecomManager
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.OnBackPressedCallback
import android.graphics.Color as AColor
import android.os.Build
import android.telecom.Call
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.neondialer.app.HomeActivity
import com.neondialer.app.data.AppSettings
import com.neondialer.app.telecom.AppVisibility
import com.neondialer.app.telecom.CallManager
import com.neondialer.app.telecom.CallNotifier
import com.neondialer.app.ui.incall.InCallActions
import com.neondialer.app.ui.incall.InCallScreen
import com.neondialer.app.ui.theme.NeonTheme
import kotlinx.coroutines.delay

/**
 * Full-screen in-call UI; shows over the lock screen and turns the screen on for incoming calls.
 * Runs in its own task (singleInstance, own taskAffinity, excluded from recents) with a dark,
 * preview-less window, so ending a call only removes this task: Android then shows whatever was
 * underneath (our dialer if the call was placed from it) without a white starting window.
 */
class InCallActivity : ComponentActivity() {

    private val actions = object : InCallActions {
        override fun answer(key: Int) = CallManager.answer(key)
        override fun decline(key: Int, sms: String?) = CallManager.decline(key, sms)
        override fun hangup(key: Int) = CallManager.hangup(key)
        override fun endAndAnswer(key: Int) = CallManager.endAndAnswer(key)
        override fun toggleHold(key: Int) = CallManager.toggleHold(key)
        override fun setMuted(m: Boolean) = CallManager.setMuted(m)
        override fun setRoute(route: Int) = CallManager.setRoute(route)
        override fun toggleSpeaker() = CallManager.toggleSpeaker()
        override fun merge() = CallManager.merge()
        override fun swap() = CallManager.swap()
        override fun dtmf(key: Int, c: Char) = CallManager.playDtmf(key, c)
        override fun selectAccount(key: Int, handle: PhoneAccountHandle) = CallManager.selectAccount(key, handle)
        override fun addCall() {
            startActivity(
                Intent(this@InCallActivity, HomeActivity::class.java)
                    .putExtra(HomeActivity.EXTRA_ADD_CALL, true)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            )
        }
        override fun message(number: String) {
            runCatching {
                startActivity(Intent(Intent.ACTION_SENDTO, android.net.Uri.fromParts("smsto", number, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
        override fun toggleRecording(call: com.neondialer.app.telecom.CallUi) {
            com.neondialer.app.recording.CallRecorder.toggle(this@InCallActivity, call)
        }
        override fun accountLabel(handle: PhoneAccountHandle): String = runCatching {
            getSystemService(TelecomManager::class.java).getPhoneAccount(handle)?.label?.toString()
        }.getOrNull() ?: handle.id
    }

    private var closing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(SystemBarStyle.dark(AColor.TRANSPARENT), SystemBarStyle.dark(AColor.TRANSPARENT))
        super.onCreate(savedInstanceState)
        // The service's launch check waits for a slow start instead of falling back to the banner.
        AppVisibility.inCallCreated = true
        window.setBackgroundDrawableResource(com.neondialer.app.R.color.incall_bg)
        // Back during a live call keeps the call screen (sends it behind) instead of destroying it.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (CallManager.calls.value.any { !it.isEnded }) moveTaskToBack(true) else closeCallScreen()
            }
        })
        showOverLockScreen()
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        CallManager.attach(this)
        handleIntent(intent)
        val settings = AppSettings.get(this)
        setContent {
            val st by settings.state.collectAsStateWithLifecycle()
            val calls by CallManager.calls.collectAsStateWithLifecycle()
            val audio by CallManager.audio.collectAsStateWithLifecycle()
            val ended by CallManager.lastEnded.collectAsStateWithLifecycle()
            val recording by com.neondialer.app.recording.CallRecorder.state.collectAsStateWithLifecycle()
            val fade = remember { Animatable(1f) }
            Box(Modifier.fillMaxSize().alpha(fade.value)) {
                NeonTheme(st) {
                    InCallScreen(calls, audio, ended, actions, recording = recording)
                }
            }
            // Close only once Telecom reports every call fully DISCONNECTED (or removed): finishing
            // while a call is still DISCONNECTING could let the OEM call UI take over the tail.
            val noLiveCalls = calls.none { !it.isEnded }
            val allGone = calls.all { it.state == Call.STATE_DISCONNECTED }
            LaunchedEffect(noLiveCalls, allGone, ended) {
                if (!noLiveCalls) { fade.snapTo(1f); return@LaunchedEffect }
                delay(if (ended != null) 900 else 250)
                var waited = 0
                while (CallManager.calls.value.any { it.state != Call.STATE_DISCONNECTED } && waited < 3_000) {
                    if (CallManager.calls.value.any { !it.isEnded }) return@LaunchedEffect
                    delay(100); waited += 100
                }
                if (CallManager.calls.value.any { !it.isEnded }) return@LaunchedEffect
                fade.animateTo(0f, tween(220))
                closeCallScreen()
            }
        }
    }

    /**
     * Over the lock screen + screen on for incoming calls: activity APIs on 8.1+ (plus the manifest
     * attributes), window flags on 7.0-8.0. The keyguard itself is never dismissed.
     */
    private fun showOverLockScreen() {
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON,
            )
        }
    }

    /** Short fade, then remove this task only (never launches another activity or the system dialer). */
    private fun closeCallScreen() {
        if (closing || isFinishing) return
        closing = true
        CallManager.clearEnded()
        finishAndRemoveTask()
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, android.R.anim.fade_in, android.R.anim.fade_out)
        } else {
            @Suppress("DEPRECATION") overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        closing = false
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == CallNotifier.ACTION_ANSWER) {
            val key = intent.getIntExtra(CallNotifier.EXTRA_KEY, 0).takeIf { it != 0 }
            CallManager.answer(key)
        }
    }

    override fun onStart() {
        super.onStart()
        // The incoming screen is on: swap a heads-up ringing notification for the quiet one.
        AppVisibility.inCallVisible = true
        CallManager.refreshNotification()
        // 1.3.4: auto-record starts while the call screen is visible (microphone FGS rule, Android 14+).
        runCatching { com.neondialer.app.recording.CallRecorder.maybeAutoStart(this, CallManager.calls.value) }
    }

    override fun onStop() {
        AppVisibility.inCallVisible = false
        CallManager.refreshNotification()
        super.onStop()
    }

    override fun onDestroy() {
        AppVisibility.inCallCreated = false
        super.onDestroy()
    }

    override fun onResume() {
        super.onResume()
        AppVisibility.inForeground = true
    }

    override fun onPause() {
        AppVisibility.inForeground = false
        super.onPause()
    }
}
