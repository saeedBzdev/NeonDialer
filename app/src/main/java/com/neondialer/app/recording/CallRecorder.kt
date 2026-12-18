package com.neondialer.app.recording

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.neondialer.app.CrashLog
import com.neondialer.app.data.AppSettings
import com.neondialer.app.logic.PhoneFormat
import com.neondialer.app.telecom.AppVisibility
import com.neondialer.app.telecom.CallUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** What the call screen shows about the recording. Times are SystemClock.elapsedRealtime(). */
data class RecordingUi(
    val active: Boolean = false,
    val startedAt: Long = 0L,
    val pausedTotal: Long = 0L,
    val pausedAt: Long? = null,
    val source: Int = 0,
) {
    val paused: Boolean get() = pausedAt != null
    fun elapsedMs(now: Long): Long = RecordingLogic.elapsedMs(startedAt, pausedTotal, pausedAt, now)
}

/**
 * 1.3.4: process-wide entry point for call recording (main thread). The recorder itself runs in
 * [RecordingService], a foreground service of type "microphone" started while the call screen is
 * visible (required for microphone access in the background on Android 11+ / 14+).
 * [onCalls] is fed by CallManager on every call change: it pauses on hold, resumes, and stops when
 * the last call ends; it also starts the optional auto-recording.
 */
object CallRecorder {
    private val main = Handler(Looper.getMainLooper())
    private val _state = MutableStateFlow(RecordingUi())
    val state: StateFlow<RecordingUi> = _state.asStateFlow()

    /** Auto-record already ran (or the user stopped it) for the current set of calls. */
    private var autoHandled = false
    /** The "picked folder is gone" message is shown once per process. */
    @Volatile internal var folderLostShown = false
    @Volatile private var lastDecision: RecordingLogic.Decision? = null

    fun hasMicPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun labelOf(call: CallUi?): String? = call?.let { c -> c.name ?: c.number.takeIf { it.isNotBlank() }?.let { PhoneFormat.format(it).ifBlank { it } } }

    /** Starts (or stops) recording from the Record button. */
    fun toggle(context: Context, call: CallUi?) {
        if (_state.value.active) stop(context) else start(context, call)
    }

    fun start(context: Context, call: CallUi?) {
        if (_state.value.active) return
        val app = context.applicationContext
        val settings = AppSettings.get(app).current()
        if (!settings.recordCalls) return
        if (!hasMicPermission(app)) { toast(app, settings.strings.recordingNoMic); return }
        val ok = runCatching {
            // Started from the visible call screen (or its context): allowed to become a microphone FGS.
            ContextCompat.startForegroundService(
                context,
                Intent(app, RecordingService::class.java).setAction(RecordingService.ACTION_START)
                    .putExtra(RecordingService.EXTRA_LABEL, labelOf(call))
                    .putExtra(RecordingService.EXTRA_NUMBER, call?.number.orEmpty()),
            )
        }.onFailure { CrashLog.nonFatal(app, "recording: could not start the recording service", it) }.isSuccess
        if (ok) {
            val now = SystemClock.elapsedRealtime()
            _state.value = RecordingUi(active = true, startedAt = now)
            lastDecision = null
        } else toast(app, settings.strings.recordingFailed)
    }

    fun stop(context: Context) {
        if (!_state.value.active) return
        autoHandled = true // a manual stop is not overridden by auto-record
        val svc = RecordingService.instance
        if (svc != null) svc.requestStop()
        else {
            // No service (it was never started or already died): just reset the UI.
            _state.value = RecordingUi()
        }
        if (svc == null) runCatching { context.applicationContext.stopService(Intent(context.applicationContext, RecordingService::class.java)) }
    }

    /** Call list changed (main thread, from CallManager.publish). */
    fun onCalls(context: Context, calls: List<CallUi>) {
        val live = calls.filter { !it.isEnded && !it.isRinging && !it.needsAccount }
        val anyLive = calls.any { !it.isEnded }
        if (!anyLive) autoHandled = false
        val st = _state.value
        if (st.active) {
            val d = RecordingLogic.decide(live.size, live.any { it.isActive })
            if (d == lastDecision) return
            lastDecision = d
            val svc = RecordingService.instance
            when (d) {
                RecordingLogic.Decision.STOP -> { if (svc != null) svc.requestStop() else publishStopped() }
                RecordingLogic.Decision.PAUSE -> svc?.setPaused(true)
                RecordingLogic.Decision.CONTINUE -> svc?.setPaused(false)
            }
            return
        }
        maybeAutoStart(context, calls)
    }

    /** Re-applies the current call state to a recording that just started. */
    internal fun reevaluate(context: Context, calls: List<CallUi>) {
        lastDecision = null
        onCalls(context, calls)
    }

    /** Auto-record: once per call session, when a call is connected and the call screen is visible. */
    fun maybeAutoStart(context: Context, calls: List<CallUi>) {
        if (autoHandled || _state.value.active) return
        val settings = runCatching { AppSettings.get(context).state.value }.getOrNull() ?: return
        if (!settings.recordCalls || !settings.autoRecord) return
        val active = calls.firstOrNull { it.isActive } ?: return
        if (!AppVisibility.inCallVisible) return // try again when the call screen shows (InCallActivity.onStart)
        autoHandled = true
        start(context, active)
    }

    // ---- from the service / engine (any thread) ----

    internal fun publishStarted(source: Int) {
        _state.value = RecordingUi(active = true, startedAt = SystemClock.elapsedRealtime(), source = source)
    }

    internal fun publishPaused(paused: Boolean) {
        val st = _state.value
        if (!st.active || paused == st.paused) return
        val now = SystemClock.elapsedRealtime()
        _state.value = if (paused) st.copy(pausedAt = now) else st.copy(pausedTotal = st.pausedTotal + (now - (st.pausedAt ?: now)), pausedAt = null)
    }

    internal fun publishStopped() {
        _state.value = RecordingUi()
        lastDecision = null
    }

    fun toast(context: Context, msg: String, long: Boolean = false) {
        val app = context.applicationContext
        main.post { runCatching { Toast.makeText(app, msg, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show() } }
    }
}
