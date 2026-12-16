package com.neondialer.app.compat

import android.content.Context
import android.os.Build
import android.os.Looper
import android.telecom.TelecomManager
import androidx.test.core.app.ApplicationProvider
import com.neondialer.app.HomeActivity
import com.neondialer.app.data.AppSettings
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowBuild

/**
 * Huawei Y9 Prime 2019 report (1.3.0): once Neon Dialer is the default phone app, every launch
 * shows a black screen and the app closes. Reproduces "default dialer + Huawei + no runtime
 * permissions yet + onboarded" on Android 9 and 10.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class HuaweiDefaultLaunchBase {
    private val ctx: Context get() = ApplicationProvider.getApplicationContext()

    @Before fun huawei() {
        ShadowBuild.setManufacturer("HUAWEI")
        ShadowBuild.setBrand("HUAWEI")
        ShadowBuild.setModel("JKM-LX1")
        val tm = ctx.getSystemService(TelecomManager::class.java)
        shadowOf(tm).setDefaultDialerPackage(ctx.packageName)
        if (Build.VERSION.SDK_INT >= 29) {
            val rm = ctx.getSystemService(android.app.role.RoleManager::class.java)
            shadowOf(rm).addHeldRole(android.app.role.RoleManager.ROLE_DIALER)
        }
    }

    private fun launch() {
        val c = Robolectric.buildActivity(HomeActivity::class.java).setup()
        repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)) }
        assertFalse(c.get().isFinishing)
        c.pause().stop().destroy()
    }

    @Test fun firstLaunchNotOnboarded() = launch()

    /** Android 9 grants Phone / Contacts / Call log to the default dialer automatically. */
    @Test fun launchAsDefaultWithPermissionsGranted() {
        shadowOf(ctx as android.app.Application).grantPermissions(
            android.Manifest.permission.CALL_PHONE, android.Manifest.permission.READ_CALL_LOG,
            android.Manifest.permission.WRITE_CALL_LOG, android.Manifest.permission.READ_CONTACTS,
            android.Manifest.permission.WRITE_CONTACTS, android.Manifest.permission.READ_PHONE_STATE,
            android.Manifest.permission.READ_PHONE_NUMBERS,
        )
        AppSettings.get(ctx).setOnboarded()
        shadowOf(Looper.getMainLooper()).idle()
        launch()
        launch()
    }

    /** After a crash the next launch opens the safe crash screen once, then the app again. */
    @Test fun crashOpensSafeScreenOnce() {
        val f = java.io.File(ctx.filesDir, "crash_pending")
        f.writeText(System.currentTimeMillis().toString())
        java.io.File(ctx.filesDir, "last_crash.txt").writeText("Neon Dialer crash report\ntest")
        val home = Robolectric.buildActivity(HomeActivity::class.java).setup().get()
        org.junit.Assert.assertTrue(home.isFinishing)
        val next = shadowOf(home).nextStartedActivity
        org.junit.Assert.assertEquals(com.neondialer.app.CrashReportActivity::class.java.name, next.component?.className)
        val safe = Robolectric.buildActivity(com.neondialer.app.CrashReportActivity::class.java, next).setup().get()
        assertFalse(safe.isFinishing)
        assertFalse(f.exists())
        launch()
    }

    @Test fun launchOnboardedAsDefault() {
        AppSettings.get(ctx).setOnboarded()
        shadowOf(Looper.getMainLooper()).idle()
        launch()
        launch()
    }
}

@Config(sdk = [28])
class HuaweiDefaultLaunch28Test : HuaweiDefaultLaunchBase()

@Config(sdk = [29])
class HuaweiDefaultLaunch29Test : HuaweiDefaultLaunchBase()
