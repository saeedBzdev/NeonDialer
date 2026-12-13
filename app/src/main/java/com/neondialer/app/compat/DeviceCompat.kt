package com.neondialer.app.compat

import android.annotation.SuppressLint
import android.app.Activity
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.telecom.TelecomManager
import androidx.annotation.RequiresApi

/**
 * 1.3.0: Android 7.0+ (API 24) support and OEM quirks (Huawei EMUI, Realme / OPPO ColorOS).
 * Everything here is defensive: OEM settings screens differ per firmware, so every launch is a
 * try/catch with fallbacks and returns whether something was opened. Nothing here needs Google
 * Play services.
 */
object DefaultDialer {

    /** True when Neon Dialer is the default phone app (ROLE_DIALER on 10+, TelecomManager on 7-9). */
    fun isDefault(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 29) roleHeld(context)
        else context.getSystemService(TelecomManager::class.java)?.defaultDialerPackage == context.packageName
    }.getOrDefault(false)

    @RequiresApi(29)
    private fun roleHeld(context: Context): Boolean {
        val rm = context.getSystemService(RoleManager::class.java) ?: return false
        return rm.isRoleHeld(RoleManager.ROLE_DIALER)
    }

    /**
     * The system "change default phone app" request: RoleManager on Android 10+, the Telecom
     * ACTION_CHANGE_DEFAULT_DIALER dialog on 7-9. Null when the role is unavailable (some OEM
     * builds) - then [openDefaultAppsSettings] is the way.
     */
    fun requestIntent(context: Context): Intent? = runCatching {
        if (Build.VERSION.SDK_INT >= 29) roleIntent(context)
        else Intent(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER)
            .putExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME, context.packageName)
    }.getOrNull()

    @RequiresApi(29)
    private fun roleIntent(context: Context): Intent? {
        val rm = context.getSystemService(RoleManager::class.java) ?: return null
        if (!rm.isRoleAvailable(RoleManager.ROLE_DIALER)) return null
        return rm.createRequestRoleIntent(RoleManager.ROLE_DIALER)
    }

    /**
     * Opens the system "Default apps" page (EMUI and ColorOS sometimes ignore the request dialog).
     * Falls back to the Settings home. Returns false when nothing could be opened.
     */
    fun openDefaultAppsSettings(context: Context): Boolean = OemCompat.startFirst(
        context,
        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
    )
}

object OemCompat {
    private val manufacturer: String get() = (Build.MANUFACTURER ?: "").lowercase()
    private val brand: String get() = (Build.BRAND ?: "").lowercase()

    private fun isAny(vararg names: String) = names.any { manufacturer.contains(it) || brand.contains(it) }

    val isHuawei: Boolean get() = isAny("huawei", "honor")
    val isColorOs: Boolean get() = isAny("oppo", "realme", "oneplus")
    val isXiaomi: Boolean get() = isAny("xiaomi", "redmi", "poco")
    val isVivo: Boolean get() = isAny("vivo", "iqoo")

    /**
     * OEMs whose firmware silently drops activity starts from the background unless the app has the
     * "display pop-up windows while running in background" / "display over other apps" permission
     * (ColorOS, MIUI, EMUI, Funtouch). Then the full-screen incoming screen cannot open while the
     * phone is in use.
     */
    val blocksBackgroundStarts: Boolean get() = isHuawei || isColorOs || isXiaomi || isVivo

    /** OEMs known to stop background apps (calls may not show): the one-time background tip is offered there. */
    val killsBackgroundApps: Boolean get() = isHuawei || isColorOs || isXiaomi || isVivo || isAny("meizu", "asus", "tecno", "infinix", "itel")

    fun isIgnoringBatteryOptimizations(context: Context): Boolean = runCatching {
        context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true
    }.getOrDefault(false)

    /** Asks to ignore battery optimization; falls back to the battery-optimization list, then App info. */
    @SuppressLint("BatteryLife") // a phone app must receive calls while idle
    fun openBatterySettings(context: Context): Boolean {
        val pkg = Uri.fromParts("package", context.packageName, null)
        val list = mutableListOf<Intent>()
        if (!isIgnoringBatteryOptimizations(context)) {
            list += Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pkg)
        }
        list += Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        list += Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
        return startFirst(context, *list.toTypedArray())
    }

    /** Huawei "App launch" / "Protected apps", Realme / OPPO "Auto-launch"; falls back to App info. */
    fun openAutostartSettings(context: Context): Boolean {
        val pkg = Uri.fromParts("package", context.packageName, null)
        val list = mutableListOf<Intent>()
        fun c(p: String, cls: String) { list += Intent().setComponent(ComponentName(p, cls)) }
        if (isHuawei) {
            c("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")
            c("com.huawei.systemmanager", "com.huawei.systemmanager.appcontrol.activity.StartupAppControlActivity")
            c("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")
        }
        if (isColorOs) {
            c("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")
            c("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")
            c("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")
        }
        if (isXiaomi) c("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")
        if (isVivo) {
            c("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")
            c("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.BgStartUpManager")
        }
        list += Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
        return startFirst(context, *list.toTypedArray())
    }

    /** Starts the first intent that launches; never throws (missing / non-exported OEM screens). */
    fun startFirst(context: Context, vararg intents: Intent): Boolean {
        for (i in intents) {
            if (context !is Activity) i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(i)
                return true
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            } catch (_: RuntimeException) {
            }
        }
        return false
    }
}

/**
 * 1.3.0 (full-screen incoming fix): what the "Full screen" incoming style needs from the system.
 * On Android 14+ USE_FULL_SCREEN_INTENT can be revoked (then the lock-screen call screen does not
 * open); on ColorOS / MIUI / EMUI / Funtouch the "pop-up windows / display over other apps"
 * permission is needed to open it while the phone is in use.
 */
object IncomingPermissions {

    enum class Missing { NONE, FULL_SCREEN_INTENT, OVERLAY }

    /** False only on Android 14+ when the user / OEM revoked USE_FULL_SCREEN_INTENT. */
    fun canUseFullScreenIntent(context: Context): Boolean = runCatching {
        if (Build.VERSION.SDK_INT >= 34) fsiAllowed34(context) else true
    }.getOrDefault(true)

    @RequiresApi(34)
    private fun fsiAllowed34(context: Context): Boolean =
        context.getSystemService(android.app.NotificationManager::class.java)?.canUseFullScreenIntent() != false

    fun canDrawOverlays(context: Context): Boolean = runCatching { Settings.canDrawOverlays(context) }.getOrDefault(false)

    /**
     * True when an activity start from the InCallService (phone in use) is likely to be dropped by
     * the firmware: a known blocking OEM without the overlay permission.
     */
    fun backgroundStartLikelyBlocked(context: Context): Boolean =
        OemCompat.blocksBackgroundStarts && !canDrawOverlays(context)

    /** The first missing permission for the "Full screen" style, decided from plain inputs (tested). */
    fun missing(fullScreenStyle: Boolean, fsiAllowed: Boolean, blockingOem: Boolean, overlayGranted: Boolean): Missing = when {
        !fullScreenStyle -> Missing.NONE
        !fsiAllowed -> Missing.FULL_SCREEN_INTENT
        blockingOem && !overlayGranted -> Missing.OVERLAY
        else -> Missing.NONE
    }

    fun missing(context: Context, fullScreenStyle: Boolean): Missing =
        missing(fullScreenStyle, canUseFullScreenIntent(context), OemCompat.blocksBackgroundStarts, canDrawOverlays(context))

    /** Opens the screen that grants [what]; falls back to App info. Never throws. */
    fun open(context: Context, what: Missing): Boolean {
        val pkg = Uri.fromParts("package", context.packageName, null)
        val list = mutableListOf<Intent>()
        when (what) {
            Missing.FULL_SCREEN_INTENT -> if (Build.VERSION.SDK_INT >= 34) list += fsiSettingsIntent(pkg)
            Missing.OVERLAY -> list += Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, pkg)
            Missing.NONE -> {}
        }
        list += Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkg)
        return OemCompat.startFirst(context, *list.toTypedArray())
    }

    @RequiresApi(34)
    private fun fsiSettingsIntent(pkg: Uri): Intent = Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, pkg)
}
