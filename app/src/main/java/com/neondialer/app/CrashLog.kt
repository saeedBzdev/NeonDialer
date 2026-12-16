package com.neondialer.app

import android.content.Context
import android.os.Build
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Global uncaught-exception logger: writes the last crash (time, version, device, thread, full
 * stack trace) to `filesDir/last_crash.txt`, then hands the exception on to the previous handler,
 * so crashes are NOT suppressed — Android still shows "keeps stopping" — but can be reported later
 * from Settings > About > Copy last crash log. Nothing is sent anywhere (no INTERNET permission).
 */
object CrashLog {
    const val FILE = "last_crash.txt"
    /** Marker written with each crash; the next launch shows [CrashReportActivity] once instead of crashing again. */
    private const val PENDING = "crash_pending"

    fun install(context: Context) {
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        if (previous is Handler) return
        Thread.setDefaultUncaughtExceptionHandler(Handler(app, previous))
    }

    private class Handler(val app: Context, val previous: Thread.UncaughtExceptionHandler?) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(t: Thread, e: Throwable) {
            runCatching { File(app.filesDir, FILE).writeText(format(app, t, e)) }
            runCatching { File(app.filesDir, PENDING).writeText(System.currentTimeMillis().toString()) }
            if (previous != null) previous.uncaughtException(t, e)
            else { android.os.Process.killProcess(android.os.Process.myPid()); kotlin.system.exitProcess(10) }
        }
    }

    fun format(context: Context, t: Thread, e: Throwable): String {
        val sw = StringWriter()
        e.printStackTrace(PrintWriter(sw))
        val v = runCatching {
            val pi = context.packageManager.getPackageInfo(context.packageName, 0)
            "${pi.versionName} (${androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(pi)})"
        }.getOrDefault("?")
        return buildString {
            appendLine("Neon Dialer crash report")
            appendLine("time: " + SimpleDateFormat("yyyy-MM-dd HH:mm:ss Z", Locale.US).format(Date()))
            appendLine("app: $v")
            appendLine("device: ${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE}), Android ${Build.VERSION.RELEASE} / API ${Build.VERSION.SDK_INT}")
            appendLine("build: ${Build.DISPLAY}")
            appendLine("thread: ${t.name}")
            appendLine()
            append(sw.toString())
        }
    }

    fun read(context: Context): String? =
        runCatching { File(context.filesDir, FILE).takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() } }.getOrNull()

    /**
     * True once after a crash in the last 10 minutes (the marker is removed), so a launch that keeps
     * crashing alternates with the safe crash screen and the user is never locked out.
     */
    fun takePending(context: Context): Boolean = runCatching {
        val f = File(context.filesDir, PENDING)
        if (!f.isFile) return@runCatching false
        val at = f.readText().trim().toLongOrNull() ?: 0L
        f.delete()
        System.currentTimeMillis() - at in 0..10 * 60_000L
    }.getOrDefault(false)

    fun clear(context: Context) {
        runCatching { File(context.filesDir, FILE).delete() }
        runCatching { File(context.filesDir, NONFATAL).delete() }
    }

    /** 1.3.4: handled errors (e.g. call recording) that must not crash; kept small, newest last. */
    const val NONFATAL = "nonfatal_log.txt"
    private const val NONFATAL_MAX = 24 * 1024

    /**
     * Records a handled error without crashing and without triggering the safe crash screen: logcat
     * plus a short entry in `filesDir/nonfatal_log.txt`, included by Settings > About > Copy last crash log.
     */
    fun nonFatal(context: Context?, where: String, e: Throwable?) {
        runCatching { android.util.Log.w("NeonDialer", where, e) }
        val app = context?.applicationContext ?: return
        runCatching {
            synchronized(this) {
                val f = File(app.filesDir, NONFATAL)
                val time = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
                val trace = e?.let { t ->
                    val sw = StringWriter(); t.printStackTrace(PrintWriter(sw)); sw.toString().lineSequence().take(12).joinToString("\n")
                }.orEmpty()
                val entry = "[$time] v${BuildConfig.VERSION_NAME} ${Build.MANUFACTURER} ${Build.MODEL} API ${Build.VERSION.SDK_INT}: $where\n$trace\n"
                var text = (if (f.isFile) f.readText() else "") + entry
                if (text.length > NONFATAL_MAX) text = text.takeLast(NONFATAL_MAX)
                f.writeText(text)
            }
        }
    }

    /** Last crash and the handled-error log together (for copying); null when both are empty. */
    fun readAll(context: Context): String? {
        val crash = read(context)
        val nf = runCatching { File(context.filesDir, NONFATAL).takeIf { it.isFile }?.readText()?.takeIf { it.isNotBlank() } }.getOrNull()
        return when {
            crash != null && nf != null -> crash + "\n\n--- handled errors ---\n" + nf
            else -> crash ?: nf?.let { "--- handled errors ---\n$it" }
        }
    }
}
