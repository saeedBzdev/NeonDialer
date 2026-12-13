package com.neondialer.app.compat

import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.Person
import com.neondialer.app.data.AppSettings
import com.neondialer.app.data.IncomingStyle
import com.neondialer.app.telecom.CallNotifier
import com.neondialer.app.telecom.LaunchCheck
import com.neondialer.app.telecom.launchCheck
import com.neondialer.app.telecom.launchCheckDelayMs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** 1.3.0: quiet ringing notification vs heads-up (with full-screen intent), as plain decisions. */
class IncomingDecisionTest {

    @Test fun incomingScreenVisibleIsAlwaysQuiet() {
        for (fb in listOf(true, false)) for (fs in listOf(true, false)) for (use in listOf(true, false)) {
            assertTrue(CallNotifier.quietIncoming(inCallVisible = true, headsUpFallback = fb, fullScreenStyle = fs, inUse = use))
        }
    }

    @Test fun fullScreenInUseIsQuiet() =
        assertTrue(CallNotifier.quietIncoming(inCallVisible = false, headsUpFallback = false, fullScreenStyle = true, inUse = true))

    @Test fun blockedStartFallsBackToHeadsUp() =
        assertFalse(CallNotifier.quietIncoming(inCallVisible = false, headsUpFallback = true, fullScreenStyle = true, inUse = true))

    @Test fun bannerInUseIsHeadsUp() =
        assertFalse(CallNotifier.quietIncoming(inCallVisible = false, headsUpFallback = false, fullScreenStyle = false, inUse = true))

    @Test fun lockedUsesFullScreenIntentInBothModes() {
        assertFalse(CallNotifier.quietIncoming(inCallVisible = false, headsUpFallback = false, fullScreenStyle = true, inUse = false))
        assertFalse(CallNotifier.quietIncoming(inCallVisible = false, headsUpFallback = false, fullScreenStyle = false, inUse = false))
    }

    @Test fun launchCheckWaitsForSlowStartThenFallsBack() {
        assertEquals(LaunchCheck.DONE, launchCheck(visible = true, created = true, ringing = true, attempt = 0))
        assertEquals(LaunchCheck.DONE, launchCheck(visible = false, created = false, ringing = false, attempt = 0))
        assertEquals(LaunchCheck.WAIT, launchCheck(visible = false, created = true, ringing = true, attempt = 0))
        assertEquals(LaunchCheck.WAIT, launchCheck(visible = false, created = true, ringing = true, attempt = 1))
        assertEquals(LaunchCheck.FALLBACK, launchCheck(visible = false, created = true, ringing = true, attempt = 2))
        assertEquals(LaunchCheck.FALLBACK, launchCheck(visible = false, created = false, ringing = true, attempt = 0))
    }

    @Test fun launchCheckDelays() {
        assertEquals(2_500L, launchCheckDelayMs(likelyBlocked = false, attempt = 0))
        assertEquals(1_200L, launchCheckDelayMs(likelyBlocked = true, attempt = 0))
        assertEquals(1_000L, launchCheckDelayMs(likelyBlocked = false, attempt = 1))
    }

    @Test fun permissionHintOnlyForFullScreen() {
        val m = IncomingPermissions.Missing.NONE
        assertEquals(m, IncomingPermissions.missing(fullScreenStyle = false, fsiAllowed = false, blockingOem = true, overlayGranted = false))
        assertEquals(m, IncomingPermissions.missing(fullScreenStyle = true, fsiAllowed = true, blockingOem = false, overlayGranted = false))
        assertEquals(m, IncomingPermissions.missing(fullScreenStyle = true, fsiAllowed = true, blockingOem = true, overlayGranted = true))
        assertEquals(
            IncomingPermissions.Missing.FULL_SCREEN_INTENT,
            IncomingPermissions.missing(fullScreenStyle = true, fsiAllowed = false, blockingOem = true, overlayGranted = false),
        )
        assertEquals(
            IncomingPermissions.Missing.OVERLAY,
            IncomingPermissions.missing(fullScreenStyle = true, fsiAllowed = true, blockingOem = true, overlayGranted = false),
        )
    }
}

/** Shared checks of the ringing notification on each API level. */
private object Ringing {
    fun ctx(): Context = RuntimeEnvironment.getApplication()

    fun build(quiet: Boolean, callStyle: Boolean = true): Notification = CallNotifier.buildRinging(
        ctx(), Person.Builder().setName("Love").build(), "Love", "+1 555 0100", key = 7, quiet = quiet, callStyle = callStyle,
    )

    /** Decline + Answer: real actions below Android 12 (NotificationCompat), CallStyle extras on 12+. */
    fun assertAnswerDecline(n: Notification) {
        if (Build.VERSION.SDK_INT >= 31) {
            assertNotNull(n.extras.getParcelable<android.os.Parcelable>(Notification.EXTRA_ANSWER_INTENT))
            assertNotNull(n.extras.getParcelable<android.os.Parcelable>(Notification.EXTRA_DECLINE_INTENT))
        } else {
            assertEquals(2, n.actions?.size ?: 0)
        }
    }

    fun assertQuietAndLoud() {
        val quiet = build(quiet = true)
        val loud = build(quiet = false)
        assertAnswerDecline(quiet)
        assertAnswerDecline(loud)
        assertNull(quiet.fullScreenIntent)
        assertNotNull(loud.fullScreenIntent)
        assertEquals(Notification.CATEGORY_CALL, loud.category)
        if (Build.VERSION.SDK_INT >= 26) {
            assertEquals(CallNotifier.CH_INCOMING_QUIET, quiet.channelId)
            assertEquals(CallNotifier.CH_INCOMING, loud.channelId)
        }
        // Plain-action variant (no foreground service on 12+): still two buttons.
        assertEquals(2, build(quiet = true, callStyle = false).actions?.size ?: 0)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [24])
class RingingNotificationApi24Test {
    @Test fun answerAndDecline() = Ringing.assertQuietAndLoud()

    @Test fun quietUsesDefaultPriorityNotLow() {
        @Suppress("DEPRECATION")
        assertEquals(Notification.PRIORITY_DEFAULT, Ringing.build(quiet = true).priority)
        @Suppress("DEPRECATION")
        assertEquals(Notification.PRIORITY_MAX, Ringing.build(quiet = false).priority)
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [28])
class RingingNotificationApi28Test {
    @Test fun answerAndDecline() = Ringing.assertQuietAndLoud()

    @Test fun quietChannelIsDefaultImportanceAndOldOneDeleted() {
        val ctx = Ringing.ctx()
        val nm = ctx.getSystemService(NotificationManager::class.java)
        CallNotifier.createChannels(ctx)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, nm.getNotificationChannel(CallNotifier.CH_INCOMING_QUIET).importance)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, nm.getNotificationChannel(CallNotifier.CH_INCOMING).importance)
        assertNull(nm.getNotificationChannel("incoming_calls_quiet"))
        assertNull(nm.getNotificationChannel(CallNotifier.CH_INCOMING_QUIET).sound)
    }

    @Test fun settingDecidesQuietWhileInUse() {
        val ctx = Ringing.ctx()
        shadowOf(ctx.getSystemService(android.os.PowerManager::class.java)).setIsInteractive(true)
        shadowOf(ctx.getSystemService(android.app.KeyguardManager::class.java)).setKeyguardLocked(false)
        CallNotifier.headsUpFallback = false
        // Other tests in this sandbox may have left an InCallActivity "started".
        com.neondialer.app.telecom.AppVisibility.inCallVisible = false
        val settings = AppSettings.get(ctx)
        settings.setIncomingStyle(IncomingStyle.FULL_SCREEN)
        assertTrue(CallNotifier.quietIncoming(ctx))
        settings.setIncomingStyle(IncomingStyle.BANNER)
        assertFalse(CallNotifier.quietIncoming(ctx))
        // Locked: full-screen intent (not quiet) in both modes.
        shadowOf(ctx.getSystemService(android.app.KeyguardManager::class.java)).setKeyguardLocked(true)
        assertFalse(CallNotifier.quietIncoming(ctx))
        settings.setIncomingStyle(IncomingStyle.FULL_SCREEN)
        assertFalse(CallNotifier.quietIncoming(ctx))
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.LEGACY)
@Config(sdk = [34])
class RingingNotificationApi34Test {
    @Test fun answerAndDecline() = Ringing.assertQuietAndLoud()

    @Test fun permissionChecksNeverThrow() {
        val ctx = Ringing.ctx()
        IncomingPermissions.canUseFullScreenIntent(ctx)
        IncomingPermissions.missing(ctx, fullScreenStyle = true)
        IncomingPermissions.open(ctx, IncomingPermissions.Missing.FULL_SCREEN_INTENT)
        IncomingPermissions.open(ctx, IncomingPermissions.Missing.OVERLAY)
    }
}
