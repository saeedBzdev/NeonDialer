package com.neondialer.app.compat

import android.telecom.TelecomManager
import android.view.WindowManager
import com.neondialer.app.HomeActivity
import com.neondialer.app.ui.InCallActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 1.3.0: Android 7.0 (API 24) - the oldest supported version. The app class (NeonApp) starts here
 * too, so channels / settings / language bootstrap run on API 24 for every test in this class.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [24])
class Api24CompatTest {

    @Test
    fun defaultDialerRequestUsesTelecomDialog() {
        val ctx = RuntimeEnvironment.getApplication()
        val i = DefaultDialer.requestIntent(ctx)
        assertNotNull(i)
        assertEquals(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER, i!!.action)
        assertEquals(ctx.packageName, i.getStringExtra(TelecomManager.EXTRA_CHANGE_DEFAULT_DIALER_PACKAGE_NAME))
        assertFalse(DefaultDialer.isDefault(ctx))
    }

    @Test
    fun homeActivityStarts() {
        val a = Robolectric.buildActivity(HomeActivity::class.java).setup().get()
        assertFalse(a.isFinishing)
    }

    @Test
    fun inCallActivityUsesLockScreenWindowFlags() {
        val a = Robolectric.buildActivity(InCallActivity::class.java).setup().get()
        val flags = a.window.attributes.flags
        @Suppress("DEPRECATION")
        assertTrue(flags and WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED != 0)
        @Suppress("DEPRECATION")
        assertTrue(flags and WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON != 0)
    }

    @Test
    fun oemSettingsNeverThrow() {
        val ctx = RuntimeEnvironment.getApplication()
        // Robolectric resolves nothing for OEM components; these must just return, never crash.
        OemCompat.openBatterySettings(ctx)
        OemCompat.openAutostartSettings(ctx)
        DefaultDialer.openDefaultAppsSettings(ctx)
    }
}

/** 1.3.0: Android 9 (Huawei Y9 Prime 2019 / EMUI 9 class devices). */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [28])
class Api28CompatTest {

    @Test
    fun activitiesStart() {
        assertFalse(Robolectric.buildActivity(HomeActivity::class.java).setup().get().isFinishing)
        assertFalse(Robolectric.buildActivity(InCallActivity::class.java).setup().get().isFinishing)
    }

    @Test
    fun defaultDialerRequestUsesTelecomDialog() {
        val i = DefaultDialer.requestIntent(RuntimeEnvironment.getApplication())
        assertEquals(TelecomManager.ACTION_CHANGE_DEFAULT_DIALER, i?.action)
    }
}
