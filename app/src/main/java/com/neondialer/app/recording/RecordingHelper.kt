package com.neondialer.app.recording

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent

/**
 * 1.3.4: optional "Neon Dialer recording helper" accessibility service (the approach ACR Phone /
 * Cube ACR use). It does nothing by itself: it listens only to window-state changes, cannot read
 * window content and performs no actions. While it is enabled, Android 10+ treats the app as an
 * accessibility service for audio capture, so on many phones the recorder is not silenced during a
 * call and picks up both sides more clearly. Whether it helps is up to the phone's firmware.
 */
class RecordingHelperService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        RecordingHelper.connected = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        RecordingHelper.connected = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        RecordingHelper.connected = false
        super.onDestroy()
    }
}

object RecordingHelper {
    @Volatile internal var connected = false

    /** True when the user turned the helper on in Accessibility settings (or it is bound right now). */
    fun isEnabled(context: Context): Boolean = connected || runCatching {
        val setting = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        RecordingLogic.accessibilityEnabled(setting, context.packageName, RecordingHelperService::class.java.name)
    }.getOrDefault(false)

    fun settingsIntent(): Intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}
