package com.neondialer.app.recording

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.net.toUri
import com.neondialer.app.CrashLog
import com.neondialer.app.R
import com.neondialer.app.data.AppSettings
import com.neondialer.app.telecom.CallManager
import com.neondialer.app.ui.InCallActivity

/**
 * 1.3.4: foreground service (type "microphone") that hosts the [RecorderEngine] for one call.
 * Android 11+ only lets an app use the microphone from the background inside such a service, and
 * Android 14+ only lets it start while the app is visible: [CallRecorder.start] starts it from the
 * call screen. Any failure is reported with a short toast and the service stops; it never crashes.
 */
class RecordingService : Service(), RecorderEngine.Listener {

    companion object {
        const val ACTION_START = "com.neondialer.app.recording.START"
        const val ACTION_STOP = "com.neondialer.app.recording.STOP"
        const val EXTRA_LABEL = "label"
        /** 1.3.5: the call's number, kept with the saved file for the call history. */
        const val EXTRA_NUMBER = "number"
        private const val CHANNEL = "call_recording"
        private const val NOTIF_ID = 4711

        @Volatile var instance: RecordingService? = null
            private set
    }

    private var engine: RecorderEngine? = null
    private var started = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> { requestStop(); return START_NOT_STICKY }
            ACTION_START -> Unit
            else -> { // restarted without a request (never asked for, START_NOT_STICKY): nothing to do
                if (!started) { CallRecorder.publishStopped(); stopSelfSafely() }
                return START_NOT_STICKY
            }
        }
        // startForeground must come first (within 5 s of startForegroundService), even if we then stop.
        val fg = runCatching {
            ServiceCompat.startForeground(
                this, NOTIF_ID, buildNotification(),
                if (Build.VERSION.SDK_INT >= 30) ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE else 0,
            )
        }.onFailure { CrashLog.nonFatal(this, "recording: startForeground(microphone) refused", it) }.isSuccess
        if (!fg) {
            CallRecorder.publishStopped()
            CallRecorder.toast(this, strings().recordingFailed)
            stopSelfSafely()
            return START_NOT_STICKY
        }
        if (started) return START_NOT_STICKY
        started = true
        val e = engine ?: RecorderEngine(applicationContext, this).also { engine = it }
        e.start(intent.getStringExtra(EXTRA_LABEL), intent.getStringExtra(EXTRA_NUMBER))
        // Apply the current call state (e.g. already on hold) to the new recording.
        CallRecorder.reevaluate(this, CallManager.calls.value)
        return START_NOT_STICKY
    }

    fun requestStop() {
        val e = engine
        if (e != null && started) e.stop() else { CallRecorder.publishStopped(); stopSelfSafely() }
    }

    fun setPaused(p: Boolean) { if (started) engine?.setPaused(p) }

    // ---- engine callbacks (engine thread) ----

    override fun onFinished(outcome: RecorderEngine.Outcome) {
        val s = strings()
        when (outcome) {
            is RecorderEngine.Outcome.Saved -> {
                if (outcome.folderLost) onFolderLost()
                CallRecorder.toast(this, s.recordingSaved + " · " + outcome.label, long = true)
            }
            RecorderEngine.Outcome.Failed, RecorderEngine.Outcome.Empty -> CallRecorder.toast(this, s.recordingFailed)
        }
        CallRecorder.publishStopped()
        started = false
        android.os.Handler(mainLooper).post { if (!started) stopSelfSafely() }
    }

    override fun onHint(hint: RecorderEngine.Hint) {
        val s = strings()
        when (hint) {
            RecorderEngine.Hint.MIC_ONLY -> if (!CallManager.audio.value.speakerOn) CallRecorder.toast(this, s.recordingMicHint, long = true)
            RecorderEngine.Hint.SILENT -> CallRecorder.toast(this, s.recordingSilent, long = true)
        }
    }

    /** The picked folder lost its permission: go back to the default folder and say so once. */
    private fun onFolderLost() {
        val settings = AppSettings.get(this)
        val tree = settings.current().recordingTreeUri
        val gone = tree == null || runCatching { !RecordingStorage.hasTreePermission(this, tree.toUri()) }.getOrDefault(true)
        if (gone && tree != null) settings.setRecordingTreeUri(null)
        if (!CallRecorder.folderLostShown) {
            CallRecorder.folderLostShown = true
            CallRecorder.toast(this, strings().recordingFolderLost, long = true)
        }
    }

    private fun strings() = AppSettings.get(this).current().strings

    private fun buildNotification(): Notification {
        val s = strings()
        if (Build.VERSION.SDK_INT >= 26) {
            runCatching {
                val nm = getSystemService(NotificationManager::class.java)
                nm?.createNotificationChannel(
                    NotificationChannel(CHANNEL, s.recordingChannel, NotificationManager.IMPORTANCE_LOW).apply { setShowBadge(false) },
                )
            }
        }
        val piFlags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val open = PendingIntent.getActivity(this, 1, Intent(this, InCallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), piFlags)
        val stop = PendingIntent.getService(this, 2, Intent(this, RecordingService::class.java).setAction(ACTION_STOP), piFlags)
        return NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_call)
            .setContentTitle(s.recordingNow)
            .setContentText(s.callRecording)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setUsesChronometer(true)
            .setWhen(System.currentTimeMillis())
            .setShowWhen(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .addAction(0, s.stopRecording, stop)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    private fun stopSelfSafely() {
        runCatching { ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE) }
        runCatching { stopSelf() }
    }

    override fun onDestroy() {
        // Process stays, service goes (e.g. the system stopped it): finish and save what we have.
        engine?.quit()
        engine = null
        if (started) CallRecorder.publishStopped()
        if (instance === this) instance = null
        super.onDestroy()
    }
}
