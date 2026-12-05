package com.neondialer.app

import android.app.Application
import android.app.UiModeManager
import android.content.Context
import android.os.Build
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.ThemeMode
import com.neondialer.app.i18n.I18n
import com.neondialer.app.telecom.CallManager
import com.neondialer.app.telecom.CallNotifier

class NeonApp : Application() {
    override fun onCreate() {
        super.onCreate()
        CrashLog.install(this)
        I18n.init(this)
        val settings = AppSettings.get(this)
        // Keep the in-app language and Android's per-app language (Settings > Apps > Language) in sync.
        runCatching {
            val system = I18n.systemAppLang()
            val mine = settings.state.value.lang
            if (system != null && system != mine) settings.setLang(system) else I18n.applyAppLocale(mine)
        }
        syncSystemNightMode(this, settings.state.value.theme)
        CallManager.attach(this)
        CallNotifier.createChannels(this)
    }

    companion object {
        /**
         * Tells Android (12+) whether this app is light or dark, so the system-drawn starting window /
         * splash (drawn before any of our code runs) uses values-night colours when the in-app theme
         * is black: no white flash on cold start or when returning from a call.
         */
        fun syncSystemNightMode(context: Context, theme: ThemeMode) {
            if (Build.VERSION.SDK_INT < 31) return
            runCatching {
                val mode = when (theme) {
                    ThemeMode.LIGHT -> UiModeManager.MODE_NIGHT_NO
                    ThemeMode.DARK -> UiModeManager.MODE_NIGHT_YES
                    ThemeMode.SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
                }
                context.getSystemService(UiModeManager::class.java)?.setApplicationNightMode(mode)
            }
        }
    }
}
